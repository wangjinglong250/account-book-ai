package account.ai.service;

import account.ai.dao.AmsChatMessageMapper;
import account.ai.dao.AmsChatSessionMapper;
import account.ai.model.AmsChatSession;
import account.ai.model.UserPrincipal;
import account.ai.model.dto.AmsChatDTO;
import jodd.bean.BeanUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

import java.util.HashSet;
import java.util.List;

/**
 * RAG 聊天会话服务
 * 提供RAG聊天会话的创建、获取、更新、删除等操作
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AmsChatSessionService {

    private final AmsChatSessionMapper amsChatSessionMapper;

    private final AmsChatMessageMapper amsChatMessageMapper;

    /**
     * 创建新会话
     */
    @Transactional
    public AmsChatDTO.SessionDTO createSession(AmsChatDTO.CreateSessionRequest request, Authentication authentication) {
        // 创建会话
        AmsChatSession session = new AmsChatSession();
        session.setTitle(request.title() != null && !request.title().isBlank()
            ? request.title()
            : generateTitle());
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        session.setUserId(Long.valueOf(principal.id()));
        amsChatSessionMapper.insert(session);
        log.info("创建聊天会话: id={}, title={}", session.getId(), session.getTitle());
        return new AmsChatDTO.SessionDTO(String.valueOf(session.getId()),session.getTitle());
    }


    private String generateTitle() {
        return "新对话";
    }
}
