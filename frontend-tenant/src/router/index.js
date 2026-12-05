import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    component: () => import('../layouts/AuthLayout.vue'),
    meta: { public: true },
    children: [
      { path: '', name: 'Login', component: () => import('../views/Login.vue'), meta: { title: '登录' } }
    ]
  },
  {
    path: '/register',
    component: () => import('../layouts/AuthLayout.vue'),
    meta: { public: true },
    children: [
      { path: '', name: 'Register', component: () => import('../views/Register.vue'), meta: { title: '企业注册' } }
    ]
  },
  {
    path: '/forgot-password',
    component: () => import('../layouts/AuthLayout.vue'),
    meta: { public: true },
    children: [
      { path: '', name: 'ForgotPassword', component: () => import('../views/ForgotPassword.vue'), meta: { title: '重置密码' } }
    ]
  },
  {
    path: '/',
    component: () => import('../layouts/TenantLayout.vue'),
    redirect: '/home',
    children: [
      { path: 'home', name: 'Home', component: () => import('../views/Home.vue'), meta: { title: '设备与监控总览' } },
      { path: 'devices', name: 'Devices', component: () => import('../views/Devices.vue'), meta: { title: '我的设备' } },
      { path: 'live/:channelId', name: 'Live', component: () => import('../views/Live.vue'), meta: { title: '实时预览' } },
      { path: 'playback', name: 'Playback', component: () => import('../views/Playback.vue'), meta: { title: '录像回放' } },
      { path: 'alarms', name: 'Alarms', component: () => import('../views/Alarms.vue'), meta: { title: '异常告警' } },
      { path: 'billing', name: 'Billing', component: () => import('../views/Billing.vue'), meta: { title: '云存与配额' } },
      { path: 'stores', name: 'Stores', component: () => import('../views/Stores.vue'), meta: { title: '门店与团队权限' } },
      { path: 'settings', name: 'Settings', component: () => import('../views/Settings.vue'), meta: { title: '系统设置与安全' } },
      // 兼容旧书签：Account.vue 已由 Settings.vue 取代
      { path: 'account', redirect: '/settings' }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/home' }
]

const router = createRouter({ history: createWebHistory(), routes })

// meta.public 挂在父路由上即可生效：to.meta 会合并所有匹配到的路由记录的 meta。
router.beforeEach((to, _from, next) => {
  if (!to.meta.public && !localStorage.getItem('token')) next('/login')
  else next()
})

export default router
