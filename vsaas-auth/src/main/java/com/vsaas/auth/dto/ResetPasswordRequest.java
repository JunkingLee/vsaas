package com.vsaas.auth.dto;

import lombok.Data;

@Data
public class ResetPasswordRequest {
    /** 租户编码；手机号在多个租户下重复时必填 */
    private String tenantCode;
    private String phone;
    private String code;
    private String newPassword;
}
