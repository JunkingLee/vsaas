package com.vsaas.notify.service;

import com.vsaas.notify.channel.NotifyChannel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotifyDispatchService {

    private final JdbcTemplate jdbc;
    private final List<NotifyChannel> channels;

    public record DispatchRequest(
            Long messageId, Long tenantId, Long userId,
            String title, String body, String level,
            String bizType, String bizId, String channel, String target) {}

    @Transactional
    public long send(Long tenantId, Long userId, String templateCode,
                     String title, String body, String level,
                     String bizType, String bizId, String channelsCsv,
                     Map<String, String> vars) {
        Map<String, String> v = vars != null ? vars : Map.of();
        String resolvedTitle = render(title, v);
        String resolvedBody = render(body != null ? body : "", v);
        if (templateCode != null && (title == null || body == null)) {
            List<Map<String, Object>> tpls = jdbc.queryForList(
                    "SELECT channel, title_tpl, body_tpl FROM notify_template WHERE status = 1 AND code = ? AND (tenant_id IS NULL OR tenant_id = ?) ORDER BY tenant_id NULLS LAST",
                    templateCode, tenantId);
            if (resolvedTitle == null || resolvedTitle.isBlank()) {
                for (Map<String, Object> t : tpls) {
                    if (t.get("title_tpl") != null) {
                        resolvedTitle = render(String.valueOf(t.get("title_tpl")), v);
                        break;
                    }
                }
            }
            if (body == null || body.isBlank()) {
                for (Map<String, Object> t : tpls) {
                    if ("IN_APP".equals(t.get("channel")) || "WS".equals(t.get("channel"))) {
                        resolvedBody = render(String.valueOf(t.get("body_tpl")), v);
                        break;
                    }
                }
                if ((body == null || body.isBlank()) && !tpls.isEmpty()) {
                    resolvedBody = render(String.valueOf(tpls.get(0).get("body_tpl")), v);
                }
            }
        }
        if (resolvedTitle == null || resolvedTitle.isBlank()) {
            resolvedTitle = templateCode != null ? templateCode : "通知";
        }
        jdbc.update(
                "INSERT INTO notify_message(tenant_id, user_id, template_code, title, body, level, biz_type, biz_id, read_flag, created_at) VALUES (?,?,?,?,?,?,?,?,0,?)",
                tenantId, userId, templateCode, resolvedTitle, resolvedBody,
                level != null ? level : "INFO", bizType, bizId, LocalDateTime.now());
        Long messageId = jdbc.queryForObject(
                "SELECT id FROM notify_message WHERE tenant_id = ? ORDER BY id DESC LIMIT 1", Long.class, tenantId);
        Set<String> channelSet = parseChannels(channelsCsv, templateCode, tenantId);
        for (String ch : channelSet) {
            if (!preferenceAllows(tenantId, userId, ch)) {
                writeDelivery(messageId, tenantId, userId, ch, null, "SKIPPED", 0, "preference or quiet hours");
                continue;
            }
            NotifyChannel adapter = channels.stream().filter(c -> ch.equals(c.channel())).findFirst().orElse(null);
            if (adapter == null) {
                writeDelivery(messageId, tenantId, userId, ch, null, "SKIPPED", 0, "channel not registered");
                continue;
            }
            DispatchRequest req = new DispatchRequest(messageId, tenantId, userId, resolvedTitle, resolvedBody,
                    level != null ? level : "INFO", bizType, bizId, ch, null);
            try {
                boolean ok = adapter.send(req);
                writeDelivery(messageId, tenantId, userId, ch, null, ok ? "SENT" : "SKIPPED", 1, ok ? null : "channel returned false");
            } catch (Exception e) {
                log.warn("notify channel {} fail: {}", ch, e.getMessage());
                writeDelivery(messageId, tenantId, userId, ch, null, "FAILED", 1, truncate(e.getMessage()));
            }
        }
        return messageId != null ? messageId : 0L;
    }

    private Set<String> parseChannels(String channelsCsv, String templateCode, Long tenantId) {
        if (channelsCsv != null && !channelsCsv.isBlank()) {
            return Arrays.stream(channelsCsv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).map(String::toUpperCase).collect(Collectors.toCollection(LinkedHashSet::new));
        }
        if (templateCode != null) {
            List<String> fromTpl = jdbc.queryForList(
                    "SELECT channel FROM notify_template WHERE status = 1 AND code = ? AND (tenant_id IS NULL OR tenant_id = ?)", String.class, templateCode, tenantId);
            if (!fromTpl.isEmpty()) return new LinkedHashSet<>(fromTpl);
        }
        return new LinkedHashSet<>(List.of("IN_APP", "WS"));
    }

    private boolean preferenceAllows(Long tenantId, Long userId, String channel) {
        if (userId == null) return true;
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT enabled, quiet_start, quiet_end FROM notify_preference WHERE tenant_id = ? AND user_id = ? AND channel = ?",
                tenantId, userId, channel);
        if (rows.isEmpty()) return true;
        Map<String, Object> r = rows.get(0);
        if (r.get("enabled") != null && ((Number) r.get("enabled")).intValue() == 0) return false;
        String qs = r.get("quiet_start") != null ? r.get("quiet_start").toString() : null;
        String qe = r.get("quiet_end") != null ? r.get("quiet_end").toString() : null;
        if (qs != null && qe != null && !qs.isBlank() && !qe.isBlank()) {
            try {
                LocalTime now = LocalTime.now();
                LocalTime start = LocalTime.parse(qs);
                LocalTime end = LocalTime.parse(qe);
                if (start.isBefore(end)) {
                    if (!now.isBefore(start) && now.isBefore(end)) return false;
                } else {
                    if (!now.isBefore(start) || now.isBefore(end)) return false;
                }
            } catch (Exception ignored) {}
        }
        return true;
    }

    private void writeDelivery(Long messageId, Long tenantId, Long userId, String channel,
                               String target, String status, int tryCount, String error) {
        jdbc.update(
                "INSERT INTO notify_delivery(message_id, tenant_id, user_id, channel, target, status, try_count, error_msg, sent_at, created_at) VALUES (?,?,?,?,?,?,?,?,?,?)",
                messageId, tenantId, userId, channel, target, status, tryCount, error,
                "SENT".equals(status) ? LocalDateTime.now() : null, LocalDateTime.now());
    }

    static String render(String tpl, Map<String, String> vars) {
        if (tpl == null) return null;
        String out = tpl;
        for (Map.Entry<String, String> e : vars.entrySet()) {
            out = out.replace("${" + e.getKey() + "}", e.getValue() != null ? e.getValue() : "");
        }
        return out;
    }

    private static String truncate(String s) {
        if (s == null) return null;
        return s.length() > 500 ? s.substring(0, 500) : s;
    }
}
