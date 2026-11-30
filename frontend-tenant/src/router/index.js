import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/login', name: 'Login', component: () => import('../views/Login.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('../layouts/TenantLayout.vue'),
    redirect: '/home',
    children: [
      { path: 'home', name: 'Home', component: () => import('../views/Home.vue'), meta: { title: '首页' } },
      { path: 'devices', name: 'Devices', component: () => import('../views/Devices.vue'), meta: { title: '我的设备' } },
      { path: 'live', name: 'Live', component: () => import('../views/Live.vue'), meta: { title: '实时监控' } },
      { path: 'playback', name: 'Playback', component: () => import('../views/Playback.vue'), meta: { title: '录像回放' } },
      { path: 'alarms', name: 'Alarms', component: () => import('../views/Alarms.vue'), meta: { title: '告警' } },
      { path: 'billing', name: 'Billing', component: () => import('../views/Billing.vue'), meta: { title: '我的账单' } },
      { path: 'account', name: 'Account', component: () => import('../views/Account.vue'), meta: { title: '账号' } }
    ]
  }
]

const router = createRouter({ history: createWebHistory(), routes })
router.beforeEach((to, _from, next) => {
  if (!to.meta.public && !localStorage.getItem('token')) next('/login')
  else next()
})
export default router
