package com.vsaas.auth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class SysUser {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String username;
    private String password;
    private String realName;
    private String phone;
    private String email;
    private Integer status;
    /** 令牌版本：登出/改密时自增，使旧 refresh token 失效 */
    private Integer tokenVersion;
    /** 当前有效的 refresh token 标识（jti）。刷新时轮换，旧令牌重复使用即判定为泄露 */
    private String refreshJti;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
