// 认证 mock 数据。字段名对齐后端 AuthController 的返回结构。

export const loginResult = {
  accessToken: 'mock-access-token',
  token: 'mock-access-token', // 兼容旧客户端
  refreshToken: 'mock-refresh-token',
  expiresIn: 1800,
  userId: 1,
  tenantId: 1042,
  username: 'lijunjie',
  realName: '李俊杰',
  roles: ['TENANT_ADMIN'],
  platformAdmin: false
}

// 对应 GET /api/auth/me
export const me = {
  userId: 1,
  tenantId: 1042,
  username: 'lijunjie',
  realName: '李俊杰',
  roles: ['TENANT_ADMIN'],
  platformAdmin: false
}

// 侧栏展示用
export const profile = {
  displayName: '李俊杰',
  initial: '李',
  roleLabel: '华东连锁区 · 店主'
}
