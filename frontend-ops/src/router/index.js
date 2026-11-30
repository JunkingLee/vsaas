import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/login', component: () => import('../views/Login.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('../layouts/OpsLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '总览' } },
      { path: 'tenants', component: () => import('../views/Tenants.vue'), meta: { title: '租户管理' } },
      { path: 'packages', component: () => import('../views/Packages.vue'), meta: { title: '套餐管理' } },
      { path: 'bills', component: () => import('../views/Bills.vue'), meta: { title: '全局账单' } },
      { path: 'devices', component: () => import('../views/Devices.vue'), meta: { title: '设备巡检' } },
      { path: 'alarms', component: () => import('../views/Alarms.vue'), meta: { title: '告警总览' } },
      { path: 'system', component: () => import('../views/System.vue'), meta: { title: '系统状态' } }
    ]
  }
]

const router = createRouter({ history: createWebHistory(), routes })
router.beforeEach((to, _f, next) => {
  const token = localStorage.getItem('ops_token') || localStorage.getItem('token')
  if (!to.meta.public && !token) next('/login')
  else next()
})
export default router
