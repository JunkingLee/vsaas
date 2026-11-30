import request from '../utils/request'

export const login = (data) => request.post('/api/auth/login', data)
export const getTenantList = (params) => request.get('/api/tenant/list', { params })
export const getOnlineStats = () => request.get('/api/device/online-stats')
export const getDeviceList = (params) => request.get('/api/device/list', { params })
export const getBillList = (params) => request.get('/api/billing/bill/list', { params })
export const getPackageList = (params) => request.get('/api/billing/package/list', { params })
export const getAlarmList = (params) => request.get('/api/alarm/list', { params })
export const getUserList = (params) => request.get('/api/user/list', { params })
