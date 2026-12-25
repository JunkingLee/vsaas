package com.vsaas.notify.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class NotifyWsHub {

    private final Map<Long, Set<WebSocketSession>> byTenant = new ConcurrentHashMap<>();
    private final Map<Long, Set<WebSocketSession>> byUser = new ConcurrentHashMap<>();
    private final ObjectMapper om = new ObjectMapper();

    public void register(Long tenantId, Long userId, WebSocketSession session) {
        WebSocketSession safe = new ConcurrentWebSocketSessionDecorator(session, 5000, 256 * 1024);
        byTenant.computeIfAbsent(tenantId, k -> ConcurrentHashMap.newKeySet()).add(safe);
        if (userId != null) {
            byUser.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(safe);
        }
    }

    public void unregister(Long tenantId, Long userId, WebSocketSession session) {
        Set<WebSocketSession> ts = byTenant.get(tenantId);
        if (ts != null) ts.removeIf(s -> s.getId().equals(session.getId()));
        if (userId != null) {
            Set<WebSocketSession> us = byUser.get(userId);
            if (us != null) us.removeIf(s -> s.getId().equals(session.getId()));
        }
    }

    public boolean push(Long tenantId, Long userId, String title, String body,
                        String level, String bizType, String bizId) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", "notify");
        payload.put("title", title);
        payload.put("body", body);
        payload.put("level", level);
        payload.put("bizType", bizType);
        payload.put("bizId", bizId);
        payload.put("ts", System.currentTimeMillis());
        String json;
        try {
            json = om.writeValueAsString(payload);
        } catch (Exception e) {
            return false;
        }
        int n = 0;
        if (userId != null) {
            n += fanout(byUser.get(userId), json);
        } else if (tenantId != null) {
            n += fanout(byTenant.get(tenantId), json);
        }
        return n > 0;
    }

    private int fanout(Set<WebSocketSession> set, String json) {
        if (set == null || set.isEmpty()) return 0;
        int n = 0;
        for (WebSocketSession s : set) {
            try {
                if (s.isOpen()) {
                    s.sendMessage(new TextMessage(json));
                    n++;
                }
            } catch (Exception e) {
                log.debug("ws push fail session={}", s.getId());
            }
        }
        return n;
    }
}
