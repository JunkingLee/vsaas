import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useAuth } from '../stores/auth'
import router from '../router'

const request = axios.create({ baseURL: '', timeout: 15000 })

request.interceptors.request.use((config) => {
  const auth = useAuth()
  if (auth.accessToken) config.headers.Authorization = 'Bearer ' + auth.accessToken
  return config
})

function fail(msg, silent) {
  if (!silent) ElMessage.error(msg)
  return Promise.reject(new Error(msg))
}

async function onUnauthorized(config) {
  const auth = useAuth()
  if (!config || config._retried || !auth.refreshToken) {
    auth.clear()
    router.replace({ path: '/login', query: { expired: 1 } })
    return Promise.reject(new Error('登录已过期'))
  }
  config._retried = true
  try {
    await auth.refresh()
    return request(config)
  } catch (e) {
    router.replace({ path: '/login', query: { expired: 1 } })
    return Promise.reject(new Error('登录已过期'))
  }
}

request.interceptors.response.use(
  (res) => {
    const body = res.data
    if (body && typeof body === 'object' && 'code' in body && body.code !== 200) {
      if (body.code === 401) return onUnauthorized(res.config)
      return fail(body.msg || '请求失败', res.config.silent)
    }
    return body
  },
  (err) => {
    const status = err.response?.status
    if (status === 401) return onUnauthorized(err.config)
    const msg = err.response?.data?.msg
      || (status === 403 ? '没有权限执行该操作' : status === 429 ? '请求过于频繁，请稍后再试' : '网络异常，请检查连接')
    return fail(msg, err.config?.silent)
  }
)

export default request
