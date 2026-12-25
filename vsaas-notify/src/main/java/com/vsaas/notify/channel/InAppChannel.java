package com.vsaas.notify.channel;

import com.vsaas.notify.service.NotifyDispatchService.DispatchRequest;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(10)
public class InAppChannel implements NotifyChannel {
    @Override public String channel() { return "IN_APP"; }
    @Override public boolean send(DispatchRequest request) { return request.messageId() != null; }
}
