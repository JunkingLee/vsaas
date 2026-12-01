package com.vsaas.alarm.ws;

import com.vsaas.common.security.SignedTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/**
 * 告警推送。租户身份只来自服务端签发的 ticket（见 GET /api/alarm/ws-ticket），
 * 不再信任 URL 里的 tenantId 参数。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AlarmWebSocketHandler extends TextWebSocketHandler {

    public static final String PURPOSE = "alarm-ws";

    private final AlarmWsHub hub;
    private final SignedTokenService tokens;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Long tenantId = resolveTenantId(session);
        if (tenantId == null) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("invalid ticket"));
            return;
        }
        hub.register(tenantId, session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        hub.unregister(session);
    }

    private Long resolveTenantId(WebSocketSession session) {
        try {
            URI uri = session.getUri();
            if (uri == null) return null;
            String ticket = UriComponentsBuilder.fromUri(uri).build().getQueryParams().getFirst("ticket");
            return tokens.verify(PURPOSE, ticket).map(Long::parseLong).orElse(null);
        } catch (Exception e) {
            log.debug("ws ticket 解析失败: {}", e.getMessage());
            return null;
        }
    }
}
