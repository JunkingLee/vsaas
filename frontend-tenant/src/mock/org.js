// 组织与成员 mock 数据。字段名对齐后端 SysOrg / SysUser / SysRole；
// extra 内为原型展示所需的通道数、健康状态、角色名、门店范围、最近登录时间等
// 后端实体中不存在的字段。

// 对应后端 SysOrg
export const orgs = [
  {
    id: 1, tenantId: 1042, parentId: 0, orgName: '西湖旗舰店', orgCode: 'STORE-HZ01', sort: 1, status: 1,
    extra: {
      channelCount: 12, health: 'all-online', healthLabel: '全部在线',
      address: '杭州市西湖区延安路 188 号', manager: '陈思远'
    }
  },
  {
    id: 2, tenantId: 1042, parentId: 0, orgName: '滨江天街店', orgCode: 'STORE-HZ02', sort: 2, status: 1,
    extra: {
      channelCount: 10, health: 'high-latency', healthLabel: '1 路高延迟',
      address: '杭州市滨江区江南大道 228 号', manager: '王志强'
    }
  },
  {
    id: 3, tenantId: 1042, parentId: 0, orgName: '钱江新城店', orgCode: 'STORE-HZ03', sort: 3, status: 1,
    extra: {
      channelCount: 8, health: 'offline', healthLabel: '1 路离线',
      address: '杭州市上城区富春路 701 号', manager: '林晓敏'
    }
  }
]

// 对应后端 SysUser
export const members = [
  {
    id: 1, tenantId: 1042, username: 'lijunjie', realName: '李俊杰',
    phone: '138****0001', email: null, status: 1,
    extra: {
      roleName: '租户超级管理员',
      scope: '全部 6 家门店（含计费与设备接入）',
      lastLoginAt: '12-04 17:05:12', editable: false, ownerLabel: '所有者'
    }
  },
  {
    id: 2, tenantId: 1042, username: 'chensiyuan', realName: '陈思远',
    phone: '138****0002', email: null, status: 1,
    extra: {
      roleName: '门店店长',
      scope: '西湖旗舰店（实时预览 / 回放 / 告警确认）',
      lastLoginAt: '12-04 16:48:03', editable: true, ownerLabel: null
    }
  },
  {
    id: 3, tenantId: 1042, username: 'linxiaomin', realName: '林晓敏',
    phone: '138****0003', email: null, status: 1,
    extra: {
      roleName: '区域巡检员',
      scope: '滨江天街店、钱江新城店（只读预览）',
      lastLoginAt: '12-04 15:19:40', editable: true, ownerLabel: null
    }
  }
]

// 对应后端 SysRole
export const roles = [
  { id: 1, tenantId: 1042, roleCode: 'TENANT_ADMIN', roleName: '租户管理员', remark: '全部权限', status: 1 },
  { id: 2, tenantId: 1042, roleCode: 'OPERATOR', roleName: '操作员', remark: '预览/回放/告警确认', status: 1 },
  { id: 3, tenantId: 1042, roleCode: 'VIEWER', roleName: '只读用户', remark: '只读预览', status: 1 }
]
