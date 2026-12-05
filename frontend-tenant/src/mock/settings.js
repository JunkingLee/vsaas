// 系统设置与注册流程 mock 数据。
// 后端暂无对应接口（getTenantSettings / register 等），仅 mock 下可用。

export const settings = {
  adminName: '李俊杰',
  phone: '138****0001',
  twoFactorEnabled: true,
  wechatQuickLogin: true,
  sip: {
    domainId: '34020000002000000001',
    endpoint: 'sip.vsaas.cn:5060 (UDP/TCP)',
    secretMasked: 'vsaas_live_8f92••••••••4b1e'
  },
  notify: {
    wsPopup: true,
    wechatTemplate: true
  },
  storage: {
    recordMode: 'continuous', // continuous | motion
    recordModeLabel: '24 小时连续云端切片 (H.265)',
    autoOverwrite: true,
    quotaTb: 2.0
  }
}

// 注册流程套餐（原型 02 的三档）。
// 与后端 billing_package 的种子数据不同，属注册页展示数据。
export const registerPlans = [
  {
    key: 'trial', name: '7 天免费试用', price: 0, unit: '', recommended: false,
    features: '含 8 路通道 · 7 天云端回放 · 快速验证 GB28181 接入。', cta: '点击选择'
  },
  {
    key: 'pro', name: '连锁专业版', price: 89, unit: '/ 路 / 月', recommended: true,
    features: '15 天循环录像 · 人形移动告警 · 小程序多端实时巡检。', cta: '当前已选'
  },
  {
    key: 'flagship', name: '企业旗舰版', price: 139, unit: '/ 路 / 月', recommended: false,
    features: '30 天异地冗余存储 · 独立 SRS 边缘带宽保障 · 全量审计。', cta: '点击选择'
  }
]

export const registerPreview = {
  tenantCode: 'TEN-2048',
  channels: 16,
  firstMonthEstimate: 1424
}
