package account.ai.service;

import account.ai.dao.AmsChatMessageMapper;
import account.ai.dao.AmsChatSessionMapper;
import account.ai.exception.BizException;
import account.ai.exception.ErrorCode;
import account.ai.model.AmsChatMessage;
import account.ai.model.AmsChatSession;
import account.ai.model.UserPrincipal;
import account.ai.model.dto.AmsChatDTO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * RAG 聊天会话服务。
 * 每个用户只保留一个会话，进入聊天页时获取或创建，并加载最近 50 轮对话。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AmsChatSessionService {

    /** 一轮包含一条用户消息和一条 AI 消息，最多返回 50 轮 */
    private static final int MAX_HISTORY_MESSAGES = 50 * 2;

    private final AmsChatSessionMapper amsChatSessionMapper;

    private final AmsChatMessageMapper amsChatMessageMapper;

    private final AmsChatBaseQueryProperties queryProperties;

    private final AmsBaseQueryService queryService;

    /**
     * 获取当前用户的唯一会话；不存在时创建，并返回最近 50 轮消息（按时间正序）。
     */
    public AmsChatDTO.SessionHistoryDTO getOrCreateSession(Authentication authentication) {
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        assert principal != null;
        Long userId = Long.valueOf(principal.id());

        AmsChatSession session = getOrCreateSession(principal, userId);

        List<AmsChatMessage> history = new ArrayList<>(amsChatMessageMapper.selectList(
                Wrappers.<AmsChatMessage>lambdaQuery()
                        .eq(AmsChatMessage::getSessionId, session.getId())
                        .eq(AmsChatMessage::getUserId, userId)
                        .orderByDesc(AmsChatMessage::getMessageOrder)
                        .orderByDesc(AmsChatMessage::getId)
                        .last("LIMIT " + MAX_HISTORY_MESSAGES)));
        // 数据库按倒序截取最近消息，返回前恢复为聊天展示所需的正序
        Collections.reverse(history);

        List<AmsChatDTO.MessageDTO> messages = history.stream()
                .map(AmsChatDTO.MessageDTO::from)
                .toList();
        return new AmsChatDTO.SessionHistoryDTO(AmsChatDTO.SessionDTO.from(session), messages);
    }

    /** 按用户定位唯一会话，不存在时创建 */
    private AmsChatSession getOrCreateSession(UserPrincipal principal, Long userId) {
        AmsChatSession session = findSession(userId);
        if (session == null) {
            session = createSession(principal, userId);
        }
        return session;
    }

    private AmsChatSession findSession(Long userId) {
        return amsChatSessionMapper.selectOne(
                Wrappers.<AmsChatSession>lambdaQuery().eq(AmsChatSession::getUserId, userId));
    }

    private AmsChatSession createSession(UserPrincipal principal, Long userId) {
        AmsChatSession session = new AmsChatSession();
        session.setUserId(userId);
        session.setTitle(generateTitle(principal));
        try {
            amsChatSessionMapper.insert(session);
            log.info("创建聊天会话: id={}, userId={}, title={}", session.getId(), userId, session.getTitle());
            return session;
        } catch (DuplicateKeyException e) {
            // 并发请求由 user_id 唯一约束兜底，冲突后读取另一个请求已创建的会话
            AmsChatSession existing = findSession(userId);
            if (existing == null) {
                throw e;
            }
            return existing;
        }
    }

    /** 流式消息的准备结果：后端解析出的会话 ID 与 AI 占位消息 ID */
    public record PreparedStreamMessage(Long sessionId, Long messageId) {
    }

    /**
     * 准备流式消息（保存用户消息，创建 AI 消息占位）。
     * 会话按当前登录用户定位（一个用户只有一个会话），不再接收前端传入的 sessionId。
     *
     * @return 会话 ID 与 AI 占位消息 ID
     */
    @Transactional
    public PreparedStreamMessage prepareStreamMessage(Authentication authentication, String question) {
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        Long userId = Long.valueOf(principal.id());
        AmsChatSession session = getOrCreateSession(principal, userId);
        // 获取当前消息数量作为起始顺序
        int nextOrder = session.getMessageCount();
        // 保存用户消息
        AmsChatMessage userMessage = new AmsChatMessage();
        userMessage.setUserId(userId);
        userMessage.setSessionId(session.getId());
        userMessage.setType(AmsChatMessage.MessageType.USER);
        userMessage.setContent(question);
        userMessage.setMessageOrder(nextOrder);
        userMessage.setCompleted(true);
        amsChatMessageMapper.insert(userMessage);
        // 创建 AI 消息占位（未完成）
        AmsChatMessage assistantMessage = new AmsChatMessage();
        assistantMessage.setUserId(userId);
        assistantMessage.setSessionId(session.getId());
        assistantMessage.setType(AmsChatMessage.MessageType.ASSISTANT);
        assistantMessage.setContent("");
        assistantMessage.setMessageOrder(nextOrder + 1);
        assistantMessage.setCompleted(false);
        amsChatMessageMapper.insert(assistantMessage);
        // 更新会话消息数量
        session.setMessageCount(nextOrder + 2);
        amsChatSessionMapper.updateById(session);
        return new PreparedStreamMessage(session.getId(), assistantMessage.getId());
    }

    /**
     * 流式响应完成后更新消息
     */
    @Transactional
    public void completeStreamMessage(Long messageId, String content) {
        //根据消息ID查询消息是否存在,使用Optional避免空指针异常
        AmsChatMessage message = Optional.ofNullable(amsChatMessageMapper.selectById(messageId))
                .orElseThrow(() -> new BizException(ErrorCode.NOT_FOUND, "消息不存在"));
        message.setContent(content);
        message.setCompleted(true);
        amsChatMessageMapper.updateById(message);
        log.info("完成流式消息: messageId={}, contentLength={}", messageId, content.length());
    }

    /**
     * 获取流式回答（带多轮上下文）
     */
    public Flux<String> getStreamAnswer(String userId,Long sessionId, String question) {
        List<Message> history = queryProperties.getHistory().isEnabled()
                ? loadHistoryMessages(sessionId) : List.of();
        log.info("加载历史上下文: sessionId={}, historySize={}", sessionId, history.size());
        return queryService.answerQuestionStream(userId, question, history);
    }

    /**
     * 加载会话中最近的历史消息作为多轮上下文。
     * 排除当前轮的 user 消息（prepareStreamMessage 中 completed=true 但尚未回答）。
     */
    private List<Message> loadHistoryMessages(Long sessionId) {
        int limit = queryProperties.getHistory().getMaxMessages() + 1;
        //查询最近的已完成消息，按 messageOrder DESC 排序，返回前 limit 条
        List<AmsChatMessage> recent = amsChatMessageMapper.selectList(
                Wrappers.<AmsChatMessage>lambdaQuery()
                        .eq(AmsChatMessage::getSessionId, sessionId)
                        .eq(AmsChatMessage::getCompleted, true)
                        .orderByDesc(AmsChatMessage::getMessageOrder)
                        .last("LIMIT " + limit));

        if (recent.isEmpty()) {
            return List.of();
        }

        // 查询结果按 messageOrder DESC 排列，最后一条（DESC 首条）是当前轮的 user 消息，排除
        List<AmsChatMessage> historyMessages = recent.size() <= 1
                ? List.of()
                : recent.subList(1, recent.size());
        // 反转为正序（时间从早到晚）
        return historyMessages.reversed().stream()
                .map(m -> m.getType() == AmsChatMessage.MessageType.USER
                        ? (Message) new UserMessage(m.getContent())
                        : (Message) new AssistantMessage(m.getContent()))
                .toList();
    }

    private String generateTitle(UserPrincipal principal) {
        String userName = principal.userName();
        return userName == null || userName.isBlank() ? "新对话" : userName + "的新对话";
    }
}
