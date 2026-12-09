package com.vsaas.auth.dto;

import lombok.Data;

@Data
public class RegisterRequest {
    /** 企业 / 连锁品牌名称 */
    private String tenantName;
    /** 管理员手机号，同时作为登录用户名 */
    private String adminPhone;
    /** 短信验证码 */
    private String code;
    /** 管理员登录密码 */
    private String adminPassword;
    /** 接入路数；当前仅用于展示与后续扩容，不影响套餐绑定 */
    private Integer channels;
}
