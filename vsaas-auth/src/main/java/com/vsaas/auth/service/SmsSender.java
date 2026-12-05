package com.vsaas.auth.service;

/**
 * 短信下发接口。当前只有 LogSmsSender（降级模式）。
 * 对接真实网关时新增实现类并按 vsaas.sms.mode 条件装配，业务代码无需改动。
 */
public interface SmsSender {

    /**
     * @param phone   接收手机号
     * @param code    验证码明文（仅在本次调用内存在，不得落库或写日志以外的地方）
     * @param purpose 用途：register / reset
     */
    void send(String phone, String code, String purpose);

    /** 实现标识，用于启动日志与健康检查 */
    String mode();
}
