package com.vsaas.auth.dto;

import lombok.Data;

@Data
public class SmsSendRequest {
    /** 手机号 */
    private String phone;
    /** 用途：register | reset | login */
    private String purpose;
}
