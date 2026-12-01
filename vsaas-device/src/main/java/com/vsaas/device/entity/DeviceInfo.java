package com.vsaas.device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("device_info")
public class DeviceInfo {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String deviceCode;
    private String deviceName;
    private String protocol;
    private String ip;
    private Integer port;
    private String username;
    /** 摄像头凭据只写不读，接口响应中不得回显 */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;
    private Integer status;
    private LocalDateTime lastOnlineAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
