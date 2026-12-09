import request from '../utils/request'

// ---- 认证 ----
export const login = (data) => request.post('/api/auth/login', data)
export const refreshToken = (refreshToken) => request.post('/api/auth/refresh', { refreshToken })
export const logout = () => request.post('/api/auth/logout')
export const getMe = () => request.get('/api/auth/me')
export const changePassword = (data) => request.post('/api/auth/password', data)
export const sendSmsCode = (data) => request.post('/api/auth/sms/send', data)
export const resetPassword = (data) => request.post('/api/auth/password/reset', data)
export const register = (data) => request.post('/api/auth/register', data)

// ---- 设备与通道 ----
export const getOnlineStats = () => request.get('/api/device/online-stats')
export const getDeviceList = (params) => request.get('/api/device/list', { params })
export const getDeviceDetail = (id) => request.get(`/api/device/${id}`)
export const addDevice = (data) => request.post('/api/device', data)
export const updateDevice = (id, data) => request.put(`/api/device/${id}`, data)
export const deleteDevice = (id) => request.delete(`/api/device/${id}`)
export const getChannelList = (params) => request.get('/api/channel/list', { params })
export const getChannelsByDevice = (deviceId) => request.get(`/api/channel/by-device/${deviceId}`)

// ---- 播放 ----
export const getPlayByChannel = (channelId) => request.get(`/api/media/play/channel/${channelId}`)

// ---- 告警 ----
export const getAlarmList = (params) => request.get('/api/alarm/list', { params })
export const handleAlarm = (id) => request.put(`/api/alarm/${id}/handle`)
export const getAlarmWsTicket = () => request.get('/api/alarm/ws-ticket')

// ---- 录像 ----
export const getRecordFiles = (params) => request.get('/api/record/file/list', { params })
export const getRecordPlay = (id) => request.get(`/api/record/file/${id}/play`)
export const getRecordPlans = (channelId) => request.get('/api/record/plan/list', { params: { channelId } })

// ---- 计费 ----
export const getBillList = (params) => request.get('/api/billing/bill/list', { params })
export const getBillDetail = (id) => request.get(`/api/billing/bill/${id}`)
export const getPackageList = () => request.get('/api/billing/package/list')
export const getUsageSummary = (params) => request.get('/api/billing/usage/summary', { params })
export const getArrearsStatus = () => request.get('/api/billing/arrears/status')

// ---- 租户 / 组织 / 用户 / 角色 ----
export const getCurrentTenant = () => request.get('/api/tenant/current')
export const getOrgList = () => request.get('/api/org/list')
export const createOrg = (data) => request.post('/api/org', data)
export const updateOrg = (id, data) => request.put(`/api/org/${id}`, data)
export const deleteOrg = (id) => request.delete(`/api/org/${id}`)
export const getUserList = (params) => request.get('/api/user/list', { params })
export const getRoleList = (params) => request.get('/api/role/list', { params })

/*
 * 以下能力后端当前没有接口，本文件故意不提供对应函数：
 *   ptzControl                                     云台 PTZ 控制
 *   getNvrHealth / getStorageUsage / getStreamLatency   监控指标采集
 *   getTenantSettings / updateTenantSettings / rotateGb28181Secret   系统设置
 *   inviteMember / getRegisterPlans / getAlarmSummary / getTimelineMarkers / getSubscription
 *
 * 页面通过 api/index.js 的 mockOnly() 通道调用这些能力：mock 模式下可用，
 * real 模式下 reject 并提示「后端接口未提供」，不会假装成功。
 * 补齐后端后在此添加对应函数，页面代码无需改动。
 */
