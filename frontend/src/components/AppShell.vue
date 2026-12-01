<template>
  <div class="shell">
    <aside class="side" :class="{ open: menuOpen }">
      <div class="brand">
        <Logo :size="30" />
        <div>
          <strong>VSaaS</strong>
          <span>视频监控云平台</span>
        </div>
      </div>
      <nav aria-label="主导航">
        <template v-for="g in groups" :key="g.title">
          <div v-if="g.items.length" class="group">
            <div class="group-title">{{ g.title }}</div>
            <router-link v-for="it in g.items" :key="it.to" :to="it.to" class="nav" @click="menuOpen = false">
              <el-icon><component :is="it.icon" /></el-icon>
              <span>{{ it.label }}</span>
              <b v-if="it.to === '/alarms' && alerts.open" class="badge num">{{ alerts.open > 99 ? '99+' : alerts.open }}</b>
            </router-link>
          </div>
        </template>
      </nav>
      <div class="side-foot">
        <span class="status" :class="alerts.live ? 'ok' : 'off'">{{ alerts.live ? '告警通道已连接' : '告警通道未连接' }}</span>
      </div>
    </aside>

    <div class="main">
      <header class="top">
        <button class="burger" aria-label="打开菜单" @click="menuOpen = !menuOpen"><el-icon><Menu /></el-icon></button>
        <div class="tenant">{{ tenantName }}</div>
        <div class="spacer" />
        <router-link to="/alarms" class="bell" :aria-label="`未处理告警 ${alerts.open} 条`">
          <el-icon :size="18"><Bell /></el-icon>
          <b v-if="alerts.open" class="dot" />
        </router-link>
        <el-dropdown trigger="click" @command="onCommand">
          <button class="user">
            <span class="avatar">{{ initial }}</span>
            <span class="uname">{{ auth.profile?.realName || auth.profile?.username }}</span>
            <el-icon><ArrowDown /></el-icon>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="pwd">修改密码</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </header>
      <main class="content"><router-view /></main>
    </div>

    <el-dialog v-model="pwdOpen" title="修改密码" width="420px" @closed="resetPwd">
      <el-form ref="pwdForm" :model="pwd" :rules="pwdRules" label-position="top">
        <el-form-item label="当前密码" prop="oldPassword"><el-input v-model="pwd.oldPassword" type="password" show-password autocomplete="current-password" /></el-form-item>
        <el-form-item label="新密码" prop="newPassword"><el-input v-model="pwd.newPassword" type="password" show-password autocomplete="new-password" /></el-form-item>
        <p class="muted hint">至少 10 位，需同时包含字母和数字。修改后其他设备上的登录将在 30 分钟内失效。</p>
      </el-form>
      <template #footer>
        <el-button @click="pwdOpen = false">取消</el-button>
        <el-button type="primary" :loading="pwdBusy" @click="submitPwd">保存新密码</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, onBeforeUnmount, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Bell, ArrowDown, Menu, DataBoard, VideoCamera, VideoPlay, Monitor, Warning, Wallet, User, OfficeBuilding } from '@element-plus/icons-vue'
import Logo from './Logo.vue'
import { useAuth } from '../stores/auth'
import { useAlerts } from '../stores/alerts'
import { changePassword, getCurrentTenant } from '../api'

const auth = useAuth()
const alerts = useAlerts()
const router = useRouter()
const menuOpen = ref(false)
const tenantName = ref('')

const groups = computed(() => [
  { title: '监控', items: [
    { to: '/overview', label: '总览', icon: DataBoard },
    { to: '/live', label: '实时画面', icon: VideoCamera },
    { to: '/playback', label: '录像回放', icon: VideoPlay }
  ] },
  { title: '管理', items: [
    { to: '/devices', label: '设备管理', icon: Monitor },
    { to: '/alarms', label: '告警中心', icon: Warning }
  ] },
  { title: '账户', items: auth.isTenantAdmin ? [
    { to: '/billing', label: '账单与支付', icon: Wallet },
    { to: '/team', label: '成员管理', icon: User }
  ] : [] },
  { title: '平台', items: auth.isPlatform ? [{ to: '/tenants', label: '租户管理', icon: OfficeBuilding }] : [] }
])

const initial = computed(() => (auth.profile?.realName || auth.profile?.username || '?').slice(0, 1).toUpperCase())

onMounted(async () => {
  alerts.connect()
  try { tenantName.value = (await getCurrentTenant()).data?.tenantName || '' } catch (e) { tenantName.value = auth.isPlatform ? '平台运营' : '' }
})
onBeforeUnmount(() => alerts.disconnect())

async function onCommand(cmd) {
  if (cmd === 'logout') {
    alerts.disconnect()
    await auth.logout()
    router.replace('/login')
  } else if (cmd === 'pwd') {
    pwdOpen.value = true
  }
}

const pwdOpen = ref(false)
const pwdBusy = ref(false)
const pwdForm = ref()
const pwd = reactive({ oldPassword: '', newPassword: '' })
const pwdRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { validator: (r, v, cb) => (v && v.length >= 10 && /[A-Za-z]/.test(v) && /\d/.test(v) ? cb() : cb(new Error('至少 10 位，且同时包含字母和数字'))), trigger: 'blur' }
  ]
}
function resetPwd() { pwd.oldPassword = ''; pwd.newPassword = '' }
async function submitPwd() {
  await pwdForm.value.validate()
  pwdBusy.value = true
  try {
    await changePassword({ ...pwd })
    ElMessage.success('密码已更新，请重新登录')
    pwdOpen.value = false
    alerts.disconnect()
    await auth.logout()
    router.replace('/login')
  } finally { pwdBusy.value = false }
}
</script>

<style scoped>
.shell { display: flex; min-height: 100%; }
.side { width: var(--sidebar-w); background: var(--ink); color: #c8d3dd; display: flex; flex-direction: column; position: fixed; inset: 0 auto 0 0; z-index: 20; }
.brand { display: flex; gap: 10px; align-items: center; padding: 20px 18px 16px; }
.brand strong { display: block; color: #fff; font-size: var(--fs-md); line-height: 1.2; }
.brand span { font-size: var(--fs-xs); color: #8fa1b2; }
nav { flex: 1; overflow-y: auto; padding: 4px 10px; }
.group { margin-top: 14px; }
.group-title { padding: 0 10px 6px; font-size: var(--fs-xs); color: #7d90a2; }
.nav { display: flex; align-items: center; gap: 10px; padding: 9px 10px; border-radius: var(--r-sm); color: #c8d3dd; position: relative; }
.nav:hover { background: var(--ink-2); text-decoration: none; color: #fff; }
.nav.router-link-active { background: var(--ink-2); color: #fff; }
.nav.router-link-active::before { content: ''; position: absolute; left: -10px; top: 8px; bottom: 8px; width: 3px; border-radius: 0 3px 3px 0; background: #3fb8c2; }
.badge { margin-left: auto; background: var(--tally); color: #fff; font-size: 11px; font-weight: 600; padding: 0 6px; border-radius: 9px; line-height: 18px; }
.side-foot { padding: 14px 18px; border-top: 1px solid var(--ink-line); }
.side-foot .status { color: #9fb0c0; }
.side-foot .status.ok::before { background: #4cc38a; }
.main { flex: 1; margin-left: var(--sidebar-w); min-width: 0; display: flex; flex-direction: column; }
.top { height: 56px; background: var(--surface); border-bottom: 1px solid var(--line); display: flex; align-items: center; gap: 14px; padding: 0 24px; position: sticky; top: 0; z-index: 10; }
.tenant { font-weight: 600; }
.spacer { flex: 1; }
.bell { position: relative; color: var(--text-2); display: grid; place-items: center; width: 34px; height: 34px; border-radius: var(--r-sm); }
.bell:hover { background: var(--paper); }
.dot { position: absolute; top: 6px; right: 7px; width: 8px; height: 8px; border-radius: 50%; background: var(--tally); border: 2px solid var(--surface); box-sizing: content-box; }
.user { display: flex; align-items: center; gap: 8px; border: 0; background: none; cursor: pointer; padding: 4px 6px; border-radius: var(--r-sm); color: var(--text); font-size: var(--fs-base); }
.user:hover { background: var(--paper); }
.avatar { width: 28px; height: 28px; border-radius: 50%; background: var(--lens-wash); color: var(--lens-strong); display: grid; place-items: center; font-weight: 600; font-size: var(--fs-sm); }
.content { flex: 1; }
.burger { display: none; border: 0; background: none; font-size: 20px; cursor: pointer; }
.hint { font-size: var(--fs-sm); margin: 0; }
@media (max-width: 860px) {
  .side { transform: translateX(-100%); transition: transform .2s; }
  .side.open { transform: none; }
  .main { margin-left: 0; }
  .burger { display: block; }
  .uname { display: none; }
}
</style>
