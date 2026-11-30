import request from '../utils/request'

export const login = (data) => request.post('/api/auth/login', data)
export const getOnlineStats = () => request.get('/api/device/online-stats')
export const getDeviceList = (params) => request.get('/api/device/list', { params })
export const getPlayByChannel = (channelId) => request.get(`/api/media/play/channel/${channelId}`)
export const getAlarmList = (params) => request.get('/api/alarm/list', { params })
export const handleAlarm = (id) => request.put(`/api/alarm/${id}/handle`)
export const getRecordFiles = (params) => request.get('/api/record/file/list', { params })
export const getRecordPlay = (id) => request.get(`/api/record/file/${id}/play`)
export const getBillList = (params) => request.get('/api/billing/bill/list', { params })
export const getUserList = (params) => request.get('/api/user/list', { params })
