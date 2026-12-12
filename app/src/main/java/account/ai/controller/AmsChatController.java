package account.ai.controller;

import account.ai.model.UserPrincipal;
import account.ai.model.dto.AmsChatDTO;
import account.ai.result.Result;
import account.ai.service.AmsChatSessionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "对账本问答", description = "基于账本的智能问答会话")
public class AmsChatController {
    private final AmsChatSessionService amsChatSessionService;

    /**
     * 获取或创建当前用户的唯一会话，并返回最近 50 轮对话
     */
    @PostMapping("/api/ams-chat/sessions")
    public Result<AmsChatDTO.SessionHistoryDTO> getOrCreateSession(Authentication authentication) {
        return Result.success(amsChatSessionService.getOrCreateSession(authentication));
    }

    /**
     * 发送消息（流式SSE）
     * 流式响应设计：
     * 1. 先同步保存用户消息和创建 AI 消息占位
     * 2. 返回流式响应
     * 3. 流式完成后通过回调更新消息
     */
    @PostMapping(value = "/api/ams-chat/sessions/messages/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> sendMessageStream(
            @Valid @RequestBody AmsChatDTO.SendMessageRequest request, Authentication authentication) {

        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        assert principal != null;
        String userId = principal.id();
        // 1. 按当前登录用户定位唯一会话（不存在则创建），保存用户消息并创建 AI 消息占位
        // sessionId 不再由前端传入，统一由后端按用户解析，避免越权访问他人会话
        AmsChatSessionService.PreparedStreamMessage prepared =
                amsChatSessionService.prepareStreamMessage(authentication, request.question());
        Long sessionId = prepared.sessionId();
        Long messageId = prepared.messageId();
        log.info("收到聊天流式请求: sessionId={}, questionLength={}, 线程: {} (虚拟线程: {})",
                sessionId, request.question().length(), Thread.currentThread(), Thread.currentThread().isVirtual());
        // 2. 获取流式响应
        StringBuilder fullContent = new StringBuilder();
        return amsChatSessionService.getStreamAnswer(userId, sessionId, request.question())
                .doOnNext(fullContent::append)
                // 使用 ServerSentEvent 包装，转义换行符避免破坏 SSE 格式
                .map(chunk -> ServerSentEvent.<String>builder()
                        .data(chunk.replace("\n", "\\n").replace("\r", "\\r"))
                        .build())
                .doOnComplete(() -> {
                    // 3. 流式完成后更新消息内容
                    amsChatSessionService.completeStreamMessage(messageId, fullContent.toString());
                    log.info("聊天流式完成: sessionId={}, messageId={}", sessionId, messageId);
                })
                .doOnCancel(() -> {
                    // 客户端中断时保存已生成的部分内容，并结束 AI 消息占位
                    String content = !fullContent.isEmpty()
                            ? fullContent.toString()
                            : "【已中断】回答生成已取消";
                    amsChatSessionService.completeStreamMessage(messageId, content);
                    log.info("聊天流式取消: sessionId={}, messageId={}", sessionId, messageId);
                })
                .doOnError(e -> {
                    // 错误时也保存已接收的内容
                    String content = !fullContent.isEmpty()
                            ? fullContent.toString()
                            : "【错误】回答生成失败：" + e.getMessage();
                    amsChatSessionService.completeStreamMessage(messageId, content);
                    log.error("聊天流式错误: sessionId={}", sessionId, e);
                });
    }
}
