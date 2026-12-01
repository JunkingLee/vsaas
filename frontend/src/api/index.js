import request from '../utils/request'

const q = (params) => ({ params })

export const getMe = () => request.get('/api/auth/me')
export const changePassword = (data) => request.post('/api/auth/password', data)

export const getDevices = (params) => request.get('/api/device/list', q(params))
export const getOnlineStats = () => request.get('/api/device/online-stats')
export const addDevice = (data) => request.post('/api/device', data)
export const updateDevice = (id, data) => request.put('/api/device/' + id, data)
export const deleteDevice = (id) => request.delete('/api/device/' + id)
export const getChannels = (params) => request.get('/api/channel/list', q(params))
export const getChannelsByDevice = (deviceId) => request.get('/api/channel/by-device/' + deviceId)
export const addChannel = (data) => request.post('/api/channel', data)
export const deleteChannel = (id) => request.delete('/api/channel/' + id)

export const getPlayUrls = (channelId) => request.get('/api/media/play/channel/' + channelId, { silent: true })
export const getRecordFiles = (params) => request.get('/api/record/file/list', q(params))
export const getRecordPlay = (id) => request.get('/api/record/file/' + id + '/play')

export const getAlarms = (params) => request.get('/api/alarm/list', q(params))
export const handleAlarm = (id) => request.put('/api/alarm/' + id + '/handle')
export const getWsTicket = () => request.get('/api/alarm/ws-ticket', { silent: true })

export const getBills = (params) => request.get('/api/billing/bill/list', q(params))
export const getArrears = () => request.get('/api/billing/arrears/status', { silent: true })
export const generateBill = (month) => request.post('/api/billing/bill/generate', null, q({ billMonth: month }))
export const createPayment = (billId) => request.post('/api/billing/pay/create/' + billId)
export const getPayOrder = (no) => request.get('/api/billing/pay/order/' + no, { silent: true })
export const confirmMockPay = (no) => request.post('/api/billing/pay/mock/confirm', null, q({ outTradeNo: no }))

export const getUsers = (params) => request.get('/api/user/list', q(params))
export const createUser = (data) => request.post('/api/user', data)
export const setUserStatus = (id, status) => request.put('/api/user/' + id + '/status', null, q({ status }))
export const resetUserPassword = (id, newPassword) => request.put('/api/user/' + id + '/password', { newPassword })
export const getUserRoles = (id) => request.get('/api/user/' + id + '/roles')
export const setUserRoles = (id, ids) => request.put('/api/user/' + id + '/roles', ids)
export const getRoles = (params) => request.get('/api/role/list', q(params))

export const getTenants = (params) => request.get('/api/tenant/list', q(params))
export const getCurrentTenant = () => request.get('/api/tenant/current', { silent: true })
export const onboardTenant = (data) => request.post('/api/tenant/onboard', data)
export const setTenantStatus = (id, status) => request.put('/api/tenant/' + id + '/status', null, q({ status }))
