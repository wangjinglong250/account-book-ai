package account.ai.service;

import account.ai.common.ai.LlmProviderRegistry;
import account.ai.constant.PromptSecurityConstants;
import account.ai.dao.AmsBillCategoryMapper;
import account.ai.dao.AmsBillRecordMapper;
import account.ai.dao.UserMapper;
import account.ai.log.ErrorLogSanitizer;
import account.ai.model.AmsBillCategory;
import account.ai.model.AmsBillRecord;
import account.ai.model.BillType;
import account.ai.model.User;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * AI 助手问答服务。
 * 基于系统/用户提示词模板调用大模型，支持多轮上下文与流式输出。
 * 提示词所需的用户身份、时间、账本与账单数据全部由服务端注入，不依赖前端传参。
 */
@Slf4j
@Service
public class AmsBaseQueryService {

    private static final String ERROR_RESPONSE = "【错误】AI服务暂时不可用，请稍后重试。";
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter NOW_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    /** 当前为单用户单账本模型，账本相关变量先用固定值，接入账本表后替换为真实账本列表 */
    private static final String DEFAULT_LEDGER = "个人账本";

    private final LlmProviderRegistry llmProviderRegistry;
    private final PromptTemplate systemPromptTemplate;
    private final PromptTemplate userPromptTemplate;
    private final UserMapper userMapper;
    private final AmsBillRecordMapper billRecordMapper;
    private final AmsBillCategoryMapper billCategoryMapper;

    public AmsBaseQueryService(
            LlmProviderRegistry llmProviderRegistry,
            AmsChatBaseQueryProperties queryProperties,
            ResourceLoader resourceLoader,
            UserMapper userMapper,
            AmsBillRecordMapper billRecordMapper,
            AmsBillCategoryMapper billCategoryMapper) throws IOException {
        this.llmProviderRegistry = llmProviderRegistry;
        this.systemPromptTemplate = new PromptTemplate(
            resourceLoader.getResource(queryProperties.getSystemPromptPath())
                .getContentAsString(StandardCharsets.UTF_8)
        );
        this.userPromptTemplate = new PromptTemplate(
            resourceLoader.getResource(queryProperties.getUserPromptPath())
                .getContentAsString(StandardCharsets.UTF_8)
        );
        this.userMapper = userMapper;
        this.billRecordMapper = billRecordMapper;
        this.billCategoryMapper = billCategoryMapper;
    }

    private ChatClient getChatClient() {
        return llmProviderRegistry.getPlainChatClient();
    }

    /**
     * 系统/用户模板共享的变量：当前用户、当前时间、可访问账本与默认账本。
     */
    private Map<String, Object> buildCommonVariables(String userId) {
        Map<String, Object> variables = new HashMap<>();
        variables.put("userName", resolveUserName(userId));
        variables.put("now", OffsetDateTime.now(ZONE).format(NOW_FORMATTER));
        variables.put("ledgerScope", DEFAULT_LEDGER + "（当前登录用户的全部收支数据）");
        variables.put("defaultLedger", DEFAULT_LEDGER);
        return variables;
    }

    /** 构建系统提示词，并追加防注入约束 */
    private String buildSystemPrompt(String userId) {
        return systemPromptTemplate.render(buildCommonVariables(userId))
            + PromptSecurityConstants.ANTI_INJECTION_INSTRUCTION;
    }

    /** 构建用户提示词，补齐数据快照与待确认操作等变量 */
    private String buildUserPrompt(String userId, String question) {
        Map<String, Object> variables = buildCommonVariables(userId);
        // 待确认写操作由后续的预览/提交工具流程维护，目前没有待确认操作
        variables.put("pendingAction", "无");
        variables.put("dataSnapshot", buildDataSnapshot(userId));
        variables.put("question", question);
        return userPromptTemplate.render(variables);
    }

    private String resolveUserName(String userId) {
        User user = userMapper.selectById(Long.valueOf(userId));
        return user != null && user.getUserName() != null && !user.getUserName().isBlank()
                ? user.getUserName()
                : "用户";
    }

    /**
     * 数据快照：本月收支概览 + 可用分类候选，减少模型无谓的工具调用与幻觉。
     */
    private String buildDataSnapshot(String userId) {
        Long uid = Long.valueOf(userId);
        LocalDate today = LocalDate.now(ZONE);
        LocalDate monthStart = today.withDayOfMonth(1);

        List<Map<String, Object>> rows = billRecordMapper.selectMaps(new QueryWrapper<AmsBillRecord>()
                .select("type", "COALESCE(SUM(amount), 0) AS total", "COUNT(*) AS record_count")
                .eq("user_id", uid)
                .eq("is_deleted", false)
                .between("bill_date", monthStart, today)
                .groupBy("type"));

        StringBuilder snapshot = new StringBuilder();
        snapshot.append("本月（").append(monthStart).append(" 至 ").append(today).append("）收支概览：");
        if (rows.isEmpty()) {
            snapshot.append("暂无流水记录。");
        } else {
            for (Map<String, Object> row : rows) {
                String label = "EXPENSE".equals(String.valueOf(row.get("type"))) ? "支出" : "收入";
                snapshot.append("\n- ").append(label)
                        .append("：合计 ¥").append(row.get("total"))
                        .append("，共 ").append(row.get("record_count")).append(" 笔");
            }
        }
        snapshot.append("\n\n可用分类（系统预置 + 用户自定义，仅叶子分类可记账）：\n");
        snapshot.append(buildCategorySummary(uid));
        return snapshot.toString();
    }

    /** 分类候选按"方向 + 一级 > 二级列表"输出，控制长度，便于模型选择 */
    private String buildCategorySummary(Long userId) {
        List<AmsBillCategory> categories = billCategoryMapper.selectList(
                Wrappers.<AmsBillCategory>lambdaQuery()
                        .in(AmsBillCategory::getUserId, 0L, userId)
                        .eq(AmsBillCategory::getIsEnabled, true)
                        .orderByAsc(AmsBillCategory::getSortOrder));

        Map<Long, List<AmsBillCategory>> childrenByParent = categories.stream()
                .filter(category -> category.getLevel() == 2)
                .collect(Collectors.groupingBy(AmsBillCategory::getParentId,
                        LinkedHashMap::new, Collectors.toList()));

        StringBuilder summary = new StringBuilder();
        for (AmsBillCategory top : categories) {
            if (top.getLevel() != 1) {
                continue;
            }
            String direction = top.getType() == BillType.EXPENSE ? "支出" : "收入";
            summary.append("- [").append(direction).append("] ").append(top.getName());
            List<AmsBillCategory> children = childrenByParent.get(top.getId());
            if (children != null && !children.isEmpty()) {
                summary.append(" > ").append(children.stream()
                        .map(AmsBillCategory::getName)
                        .collect(Collectors.joining("、")));
            }
            summary.append("\n");
        }
        return summary.toString();
    }

    /**
     * 流式回答（SSE，支持多轮上下文）。
     * 历史消息作为 messages 传入，当前问题填入用户提示词模板。
     */
    public Flux<String> answerQuestionStream(String userId, String question, List<Message> history) {
        String normalized = normalizeQuestion(question);
        log.info("收到助手流式提问: userId={}, questionLength={}, historySize={}", userId,
                normalized.length(), history != null ? history.size() : 0);
        try {
            // 先渲染提示词：模板变量缺失或数据查询异常会在这里暴露，而不是拖到模型调用阶段
            String systemPrompt = buildSystemPrompt(userId);
            String userPrompt = buildUserPrompt(userId, normalized);
            var promptSpec = getChatClient().prompt().system(systemPrompt);
            if (history != null && !history.isEmpty()) {
                promptSpec = promptSpec.messages(history);
            }
            return promptSpec
                    .user(userPrompt)
                    .stream()
                    .content()
                    .doOnComplete(() -> log.info("流式输出完成: userId={}", userId))
                    .onErrorResume(e -> {
                        log.error("流式输出失败: userId={}, error={}", userId,
                            ErrorLogSanitizer.summarize(e), ErrorLogSanitizer.forLogging(e));
                        return Flux.just(ERROR_RESPONSE);
                    })
                    .doOnCancel(() -> log.info("流式输出被取消: userId={}", userId));
        } catch (Exception e) {
            log.error("问答失败: {}", ErrorLogSanitizer.summarize(e), ErrorLogSanitizer.forLogging(e));
            return Flux.just(ERROR_RESPONSE);
        }
    }

    private String normalizeQuestion(String question) {
        return question == null ? "" : question.trim();
    }
}
