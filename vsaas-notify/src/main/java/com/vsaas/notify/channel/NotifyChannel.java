package com.vsaas.notify.channel;

import com.vsaas.notify.service.NotifyDispatchService.DispatchRequest;

public interface NotifyChannel {
    String channel();
    boolean send(DispatchRequest request) throws Exception;
}
