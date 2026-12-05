import { respond, page, ok } from '../mock/helper.js'
import { loginResult, me } from '../mock/auth.js'
import { devices, channels, onlineStats } from '../mock/devices.js'
import { alarms, alarmSummary } from '../mock/alarms.js'
import { recordFiles, recordPlay, channelPlans, timelineMarkers } from '../mock/records.js'
import { bills, packages, subscription, tenant } from '../mock/billing.js'
import { orgs, members, roles } from '../mock/org.js'
import { settings, registerPlans, registerPreview } from '../mock/settings.js'

// ---- 认证 ----
export const login = async (data) => {
  await respond(null)
  if (!data?.username || !data?.password) {
    return Promise.reject({ code: 400, msg: '用户名和密码不能为空' })
  }
  return ok({ ...loginResult, username: data.username })
}
export const refreshToken = async () => respond({ ...loginResult })
export const logout = async () => respond(null)
export const getMe = async () => respond(me)
export const changePassword = async () => respond(null)

// ---- 设备与通道 ----
export const getOnlineStats = async () => respond(onlineStats)
export const getDeviceList = async ({ page: p = 1, size = 20 } = {}) => respond(page(devices, { page: p, size }))
export const getDeviceDetail = async (id) => respond(devices.find((d) => d.id === Number(id)) || null)
export const addDevice = async (data) => respond({ id: Date.now(), ...data })
export const updateDevice = async () => respond(null)
export const deleteDevice = async () => respond(null)
export const getChannelList = async ({ deviceId } = {}) =>
  respond(page(deviceId ? channels.filter((c) => c.deviceId === Number(deviceId)) : channels))
export const getChannelsByDevice = async (deviceId) =>
  respond(channels.filter((c) => c.deviceId === Number(deviceId)))

// ---- 播放 ----
export const getPlayByChannel = async (channelId) => {
  const ch = channels.find((c) => c.id === Number(channelId))
  return respond({ webrtc: ch?.streamUrl || '', flv: '', hls: '' })
}

// ---- 告警 ----
export const getAlarmList = async ({ channelId, status } = {}) => {
  let list = alarms
  if (channelId != null) list = list.filter((a) => a.channelId === Number(channelId))
  if (status != null) list = list.filter((a) => a.status === Number(status))
  return respond(page(list))
}
export const handleAlarm = async (id) => {
  const a = alarms.find((x) => x.id === Number(id))
  if (a) a.status = 1
  return respond(null)
}
export const getAlarmWsTicket = async () => respond({ ticket: 'mock-ws-ticket', url: null })
export const getAlarmSummary = async () => respond(alarmSummary)

// ---- 录像 ----
export const getRecordFiles = async ({ channelId } = {}) =>
  respond(page(channelId ? recordFiles.filter((f) => f.channelId === Number(channelId)) : recordFiles))
export const getRecordPlay = async () => respond(recordPlay)
export const getRecordPlans = async () => respond(channelPlans)
export const getTimelineMarkers = async () => respond(timelineMarkers)

// ---- 计费 ----
export const getBillList = async () => respond(page(bills))
export const getBillDetail = async (id) => respond(bills.find((b) => b.id === Number(id)) || null)
export const getPackageList = async () => respond(packages)
export const getUsageSummary = async () => respond({ summary: { channel: 48, storage_gb: 1454 }, detailCount: 2 })
export const getArrearsStatus = async () => respond({ inArrears: false, overdueDays: 0 })
export const getSubscription = async () => respond(subscription)

// ---- 租户 / 组织 / 用户 / 角色 ----
export const getCurrentTenant = async () => respond(tenant)
export const getOrgList = async () => respond(orgs)
export const createOrg = async (data) => respond({ id: Date.now(), ...data })
export const updateOrg = async () => respond(null)
export const deleteOrg = async () => respond(null)
export const getUserList = async () => respond(page(members))
export const getRoleList = async () => respond(page(roles))

// ---- 后端暂无接口，仅 mock 下可用 ----
export const register = async () => respond({ tenantCode: registerPreview.tenantCode, userId: 1 })
export const sendSmsCode = async (phone) => respond({ phone, expiresIn: 300 })
export const resetPassword = async () => respond(null)
export const ptzControl = async (direction) => respond({ direction })
export const getNvrHealth = async () => respond({ total: 6, healthy: 6, allHealthy: true })
export const getStorageUsage = async () => respond({ usedTb: 1.42, quotaTb: 2.0, remainDays: 18 })
export const getStreamLatency = async () => respond({ avgMs: 41, transport: 'WebRTC' })
export const getTenantSettings = async () => respond(settings)
export const updateTenantSettings = async () => respond(null)
export const rotateGb28181Secret = async () => respond({ secretMasked: 'vsaas_live_3a71••••••••9c2d' })
export const inviteMember = async (data) => respond({ id: Date.now(), ...data })
export const getRegisterPlans = async () => respond(registerPlans)
