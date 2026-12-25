package com.vsaas.notify.channel;

import com.vsaas.notify.service.NotifyDispatchService.DispatchRequest;
import com.vsaas.notify.ws.NotifyWsHub;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(20)
@RequiredArgsConstructor
public class WebSocketPushChannel implements NotifyChannel {

    private final NotifyWsHub hub;

    @Override
    public String channel() {
        return "WS";
    }

    @Override
    public boolean send(DispatchRequest request) {
        return hub.push(request.tenantId(), request.userId(), request.title(), request.body(),
                request.level(), request.bizType(), request.bizId());
    }
}
