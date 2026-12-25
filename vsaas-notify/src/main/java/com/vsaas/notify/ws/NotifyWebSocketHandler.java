package com.vsaas.notify.ws;

import com.vsaas.common.security.SignedTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotifyWebSocketHandler extends TextWebSocketHandler {

    public static final String PURPOSE = "notify-ws";

    private final NotifyWsHub hub;
    private final SignedTokenService tokens;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long tenantId = resolveTenant(session);
        Long userId = resolveUser(session);
        if (tenantId == null) {
            try { session.close(CloseStatus.NOT_ACCEPTABLE); } catch (Exception ignored) {}
            return;
        }
        session.getAttributes().put("tenantId", tenantId);
        session.getAttributes().put("userId", userId);
        hub.register(tenantId, userId, session);
        log.info("notify ws connected tenant={} user={}", tenantId, userId);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long tenantId = (Long) session.getAttributes().get("tenantId");
        Long userId = (Long) session.getAttributes().get("userId");
        if (tenantId != null) hub.unregister(tenantId, userId, session);
    }

    private Long resolveTenant(WebSocketSession session) {
        String ticket = query(session, "ticket");
        if (ticket != null) {
            return tokens.verify(PURPOSE, ticket).map(Long::valueOf).orElseGet(() -> {
                log.warn("invalid notify ws ticket");
                return null;
            });
        }
        String t = query(session, "tenantId");
        return t != null ? Long.valueOf(t) : null;
    }

    private Long resolveUser(WebSocketSession session) {
        String u = query(session, "userId");
        return u != null ? Long.valueOf(u) : null;
    }

    private String query(WebSocketSession session, String name) {
        URI uri = session.getUri();
        if (uri == null) return null;
        Map<String, List<String>> params = UriComponentsBuilder.fromUri(uri).build().getQueryParams();
        List<String> v = params.get(name);
        return v == null || v.isEmpty() ? null : v.get(0);
    }
}
