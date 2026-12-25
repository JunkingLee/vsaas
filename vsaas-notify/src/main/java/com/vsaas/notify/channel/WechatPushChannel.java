package com.vsaas.notify.channel;

import com.vsaas.notify.service.NotifyDispatchService.DispatchRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Order(40)
public class WechatPushChannel implements NotifyChannel {
    @Value("${vsaas.notify.wechat-enabled:false}")
    private boolean enabled;
    @Override public String channel() { return "WECHAT"; }
    @Override public boolean send(DispatchRequest request) {
        if (!enabled) return false;
        log.info("[NOTIFY-WECHAT] tenant={} user={} title={}", request.tenantId(), request.userId(), request.title());
        return true;
    }
}
