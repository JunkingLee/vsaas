import { createRouter, createWebHistory } from 'vue-router'
import { useAuth } from '../stores/auth'

const routes = [
  { path: '/login', name: 'login', component: () => import('../views/Login.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('../components/AppShell.vue'),
    redirect: '/overview',
    children: [
      { path: 'overview', name: 'overview', component: () => import('../views/Overview.vue'), meta: { title: '总览' } },
      { path: 'live', name: 'live', component: () => import('../views/LiveWall.vue'), meta: { title: '实时画面' } },
      { path: 'playback', name: 'playback', component: () => import('../views/Playback.vue'), meta: { title: '录像回放' } },
      { path: 'devices', name: 'devices', component: () => import('../views/Devices.vue'), meta: { title: '设备管理' } },
      { path: 'alarms', name: 'alarms', component: () => import('../views/Alarms.vue'), meta: { title: '告警中心' } },
      { path: 'billing', name: 'billing', component: () => import('../views/Billing.vue'), meta: { title: '账单与支付', need: 'tenantAdmin' } },
      { path: 'team', name: 'team', component: () => import('../views/Team.vue'), meta: { title: '成员管理', need: 'tenantAdmin' } },
      { path: 'tenants', name: 'tenants', component: () => import('../views/Tenants.vue'), meta: { title: '租户管理', need: 'platform' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/overview' }
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach(async (to) => {
  const auth = useAuth()
  if (to.meta.public) return true
  if (!auth.isAuthed) return { path: '/login', query: { redirect: to.fullPath } }
  // 页面刷新后 access token 在内存里已丢失，先用 refresh token 换回
  if (!auth.accessToken) {
    try { await auth.refresh() } catch (e) { return { path: '/login', query: { expired: 1 } } }
  }
  // 路由级权限仅用于引导，真正的权限判断在后端
  if (to.meta.need === 'platform' && !auth.isPlatform) return '/overview'
  if (to.meta.need === 'tenantAdmin' && !auth.isTenantAdmin) return '/overview'
  return true
})

export default router
