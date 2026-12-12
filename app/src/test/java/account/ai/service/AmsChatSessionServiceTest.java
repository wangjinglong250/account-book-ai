package account.ai.service;

import account.ai.dao.AmsChatMessageMapper;
import account.ai.dao.AmsChatSessionMapper;
import account.ai.model.AmsChatMessage;
import account.ai.model.AmsChatSession;
import account.ai.model.UserPrincipal;
import account.ai.model.dto.AmsChatDTO;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AmsChatSessionServiceTest {

    private AmsChatSessionMapper sessionMapper;
    private AmsChatMessageMapper messageMapper;
    private AmsChatSessionService sessionService;
    private Authentication authentication;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, AmsChatMessage.class);
    }

    @BeforeEach
    void setUp() {
        sessionMapper = mock(AmsChatSessionMapper.class);
        messageMapper = mock(AmsChatMessageMapper.class);
        sessionService = new AmsChatSessionService(sessionMapper, messageMapper);
        UserPrincipal principal = new UserPrincipal("1", "tester", "13800138000");
        authentication = UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of());
    }

    @Test
    void 没有会话时应创建唯一会话并返回空历史() {
        when(sessionMapper.selectOne(any())).thenReturn(null);
        when(sessionMapper.insert(any(AmsChatSession.class))).thenAnswer(invocation -> {
            AmsChatSession session = invocation.getArgument(0);
            session.setId(100L);
            return 1;
        });
        when(messageMapper.selectList(any())).thenReturn(new ArrayList<>());

        AmsChatDTO.SessionHistoryDTO result = sessionService.getOrCreateSession(authentication);

        assertEquals("100", result.session().id());
        assertEquals("tester的新对话", result.session().title());
        assertTrue(result.messages().isEmpty());
        verify(sessionMapper).insert(any(AmsChatSession.class));
    }

    @Test
    void 已有会话时不重复创建并返回最近五十轮正序消息() {
        AmsChatSession session = session(100L, 1L);
        when(sessionMapper.selectOne(any())).thenReturn(session);

        List<AmsChatMessage> descending = new ArrayList<>();
        for (int order = 120; order >= 21; order--) {
            descending.add(message(order));
        }
        when(messageMapper.selectList(any())).thenReturn(descending);

        AmsChatDTO.SessionHistoryDTO result = sessionService.getOrCreateSession(authentication);

        verify(sessionMapper, never()).insert(any(AmsChatSession.class));
        assertEquals(100, result.messages().size());
        assertEquals(21, result.messages().getFirst().messageOrder());
        assertEquals(120, result.messages().getLast().messageOrder());
        assertEquals("user", result.messages().getFirst().role());
        assertEquals("assistant", result.messages().get(1).role());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Wrapper<AmsChatMessage>> queryCaptor = ArgumentCaptor.forClass(Wrapper.class);
        verify(messageMapper).selectList(queryCaptor.capture());
        assertTrue(queryCaptor.getValue().getSqlSegment().contains("LIMIT 100"));
    }

    @Test
    void 并发创建发生唯一键冲突时返回已存在会话() {
        AmsChatSession existing = session(200L, 1L);
        when(sessionMapper.selectOne(any())).thenReturn(null, existing);
        when(sessionMapper.insert(any(AmsChatSession.class)))
                .thenThrow(new DuplicateKeyException("duplicate user_id"));
        when(messageMapper.selectList(any())).thenReturn(new ArrayList<>());

        AmsChatDTO.SessionHistoryDTO result = sessionService.getOrCreateSession(authentication);

        assertEquals("200", result.session().id());
        verify(sessionMapper, times(2)).selectOne(any());
        verify(sessionMapper).insert(any(AmsChatSession.class));
    }

    private static AmsChatSession session(Long id, Long userId) {
        AmsChatSession session = new AmsChatSession();
        session.setId(id);
        session.setUserId(userId);
        session.setTitle("tester的新对话");
        return session;
    }

    private static AmsChatMessage message(int order) {
        AmsChatMessage message = new AmsChatMessage();
        message.setId((long) order);
        message.setUserId(1L);
        message.setSessionId(100L);
        message.setMessageOrder(order);
        message.setType(order % 2 == 0
                ? AmsChatMessage.MessageType.ASSISTANT
                : AmsChatMessage.MessageType.USER);
        message.setContent("message-" + order);
        message.setCreatedAt(OffsetDateTime.parse("2026-12-12T08:00:00+08:00"));
        return message;
    }
}
