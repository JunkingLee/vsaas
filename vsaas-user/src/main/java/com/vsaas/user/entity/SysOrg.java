package com.vsaas.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_org")
public class SysOrg {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long parentId;
    private String orgName;
    /** 表列名是 sort，不是 sort_order，必须显式映射，否则运行期 SQL 报错 */
    @TableField("sort")
    private Integer sortOrder;
    private Integer status;
    private LocalDateTime createdAt;
}
