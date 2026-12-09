/**
 * 数据层唯一入口。页面只从本文件 import。
 *
 * VITE_USE_MOCK=true  → src/api/mock.js（本地数据，不请求后端）
 * VITE_USE_MOCK=false → src/api/real.js（真实后端）
 *
 * 不做静默回退：real 模式下请求失败即抛错，避免联调时 mock 掩盖真实问题。
 *
 * 用静态导入而非顶层 await：Vite 5 默认 build target 为 modules（chrome87），
 * 顶层 await 需要 chrome89+，会导致构建失败。
 */
import * as real from './real.js'
import * as mock from './mock.js'

const useMock = import.meta.env.VITE_USE_MOCK === 'true'

const impl = useMock ? mock : real

export const isMock = useMock

/**
 * 后端未提供的能力统一走这里。real 模式下 reject，页面据此提示「后端接口未提供」。
 * 补齐后端并在 real.js 中添加对应函数后，本通道自动失效（见下方 mockOnly）。
 */
export const unavailable = (name) =>
  Promise.reject({ code: 501, msg: `后端接口未提供：${name}`, unavailable: true, name })

/**
 * 仅 mock 提供的能力。real 模式下替换为 unavailable()。
 * 若 real.js 后续补齐了同名函数，real 模式下自动改用真实实现，无需改动页面。
 *
 * mock 模式优先取 mock：real.js 里补齐同名函数不应让 mock 模式也开始请求后端
 * （否则本地不启后端时注册/找回密码页面会直接报错）。
 */
const mockOnly = (name) => {
  if (useMock && mock[name]) return mock[name]
  return real[name] || (() => unavailable(name))
}

// ---- 两端共有 ----
export const {
  login, refreshToken, logout, getMe, changePassword,
  getOnlineStats, getDeviceList, getDeviceDetail, addDevice, updateDevice, deleteDevice,
  getChannelList, getChannelsByDevice, getPlayByChannel,
  getAlarmList, handleAlarm, getAlarmWsTicket,
  getRecordFiles, getRecordPlay, getRecordPlans,
  getBillList, getBillDetail, getPackageList, getUsageSummary, getArrearsStatus,
  getCurrentTenant, getOrgList, createOrg, updateOrg, deleteOrg,
  getUserList, getRoleList
} = impl

// ---- 后端暂无接口 ----
export const getAlarmSummary = mockOnly('getAlarmSummary')
export const getTimelineMarkers = mockOnly('getTimelineMarkers')
export const getSubscription = mockOnly('getSubscription')
export const register = mockOnly('register')
export const sendSmsCode = mockOnly('sendSmsCode')
export const resetPassword = mockOnly('resetPassword')
export const ptzControl = mockOnly('ptzControl')
export const getNvrHealth = mockOnly('getNvrHealth')
export const getStorageUsage = mockOnly('getStorageUsage')
export const getStreamLatency = mockOnly('getStreamLatency')
export const getTenantSettings = mockOnly('getTenantSettings')
export const updateTenantSettings = mockOnly('updateTenantSettings')
export const rotateGb28181Secret = mockOnly('rotateGb28181Secret')
export const inviteMember = mockOnly('inviteMember')
export const getRegisterPlans = mockOnly('getRegisterPlans')
