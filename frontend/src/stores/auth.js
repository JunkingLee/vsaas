import { defineStore } from 'pinia'
import axios from 'axios'

// 安全取舍：access token 只放内存（刷新页面即丢失，靠 refresh token 换新），
// refresh token 放 sessionStorage（关闭标签页即清除）。不使用 localStorage，缩小 XSS 窃取窗口。
const RT_KEY = 'vsaas.rt'
const PROFILE_KEY = 'vsaas.profile'

let refreshing = null

export const useAuth = defineStore('auth', {
  state: () => ({
    accessToken: '',
    refreshToken: sessionStorage.getItem(RT_KEY) || '',
    profile: JSON.parse(sessionStorage.getItem(PROFILE_KEY) || 'null')
  }),
  getters: {
    isAuthed: (s) => !!s.refreshToken,
    roles: (s) => s.profile?.roles || [],
    isPlatform: (s) => !!s.profile?.platformAdmin,
    isTenantAdmin() { return this.isPlatform || this.roles.includes('TENANT_ADMIN') },
    canOperate() { return this.isTenantAdmin || this.roles.includes('OPERATOR') }
  },
  actions: {
    apply(d) {
      this.accessToken = d.accessToken
      this.refreshToken = d.refreshToken
      this.profile = {
        userId: d.userId, tenantId: d.tenantId, username: d.username, realName: d.realName,
        roles: Array.from(d.roles || []), platformAdmin: !!d.platformAdmin
      }
      sessionStorage.setItem(RT_KEY, d.refreshToken)
      sessionStorage.setItem(PROFILE_KEY, JSON.stringify(this.profile))
    },
    async login(form) {
      let res
      try {
        res = await axios.post('/api/auth/login', form)
      } catch (e) {
        throw new Error(e.response?.data?.msg || '网络异常，请检查连接')
      }
      if (res.data.code !== 200) throw new Error(res.data.msg || '登录失败')
      this.apply(res.data.data)
    },
    /** 并发请求共用同一次刷新，避免用同一个 refresh token 重复换取 */
    refresh() {
      if (!this.refreshToken) return Promise.reject(new Error('no refresh token'))
      if (!refreshing) {
        refreshing = axios.post('/api/auth/refresh', { refreshToken: this.refreshToken })
          .then((res) => {
            if (res.data.code !== 200) throw new Error(res.data.msg)
            this.apply(res.data.data)
            return this.accessToken
          })
          .catch((e) => { this.clear(); throw e })
          .finally(() => { refreshing = null })
      }
      return refreshing
    },
    async logout() {
      try {
        if (this.accessToken) {
          await axios.post('/api/auth/logout', null, { headers: { Authorization: 'Bearer ' + this.accessToken } })
        }
      } catch (e) { /* 服务端失败也要清理本地会话 */ }
      this.clear()
    },
    clear() {
      this.accessToken = ''
      this.refreshToken = ''
      this.profile = null
      sessionStorage.removeItem(RT_KEY)
      sessionStorage.removeItem(PROFILE_KEY)
    }
  }
})
