<template>
  <div class="login">
    <section class="intro" aria-hidden="true">
      <div class="wall">
        <div v-for="n in 6" :key="n" class="cell" :class="{ rec: n === 2 || n === 5, alert: n === 4 }">
          <span class="cam">CH{{ String(n).padStart(2, '0') }}</span>
          <span class="tc timecode">{{ tc }}</span>
          <i v-if="n === 2 || n === 5" class="recdot" />
        </div>
      </div>
      <p class="claim">多路画面、录像回放和告警处理，在同一个控制台完成。</p>
    </section>

    <section class="panel-wrap">
      <form class="card" @submit.prevent="submit" novalidate>
        <div class="logo"><Logo :size="36" /><h1>登录控制台</h1></div>
        <p v-if="route.query.expired" class="note" role="status">登录已过期，请重新登录。</p>
        <label>租户编码
          <el-input v-model="form.tenantCode" placeholder="如 acme（只有一个租户时可不填）" autocomplete="organization" size="large" />
        </label>
        <label>用户名
          <el-input v-model="form.username" autocomplete="username" size="large" />
        </label>
        <label>密码
          <el-input v-model="form.password" type="password" show-password autocomplete="current-password" size="large" @keyup.enter="submit" />
        </label>
        <p v-if="error" class="error" role="alert">{{ error }}</p>
        <el-button type="primary" size="large" native-type="submit" :loading="busy" class="go">登录</el-button>
        <p class="muted foot">连续输错 5 次将锁定该账号 15 分钟。</p>
      </form>
    </section>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Logo from '../components/Logo.vue'
import { useAuth } from '../stores/auth'
import { fmtTime } from '../utils/format'

const route = useRoute()
const router = useRouter()
const auth = useAuth()
const form = reactive({ tenantCode: '', username: '', password: '' })
const busy = ref(false)
const error = ref('')
const tc = ref(fmtTime(new Date()))
let t
onMounted(() => { t = setInterval(() => (tc.value = fmtTime(new Date())), 1000) })
onBeforeUnmount(() => clearInterval(t))

async function submit() {
  error.value = ''
  if (!form.username.trim() || !form.password) { error.value = '请输入用户名和密码'; return }
  busy.value = true
  try {
    await auth.login({ tenantCode: form.tenantCode.trim() || undefined, username: form.username.trim(), password: form.password })
    router.replace(typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/') ? route.query.redirect : '/overview')
  } catch (e) {
    error.value = e.message
    form.password = ''
  } finally { busy.value = false }
}
</script>

<style scoped>
.login { min-height: 100%; display: grid; grid-template-columns: minmax(0, 1.1fr) minmax(380px, 0.9fr); }
.intro { background: var(--ink); padding: 56px; display: flex; flex-direction: column; justify-content: center; gap: 28px; }
.wall { display: grid; grid-template-columns: repeat(3, 1fr); gap: 6px; max-width: 560px; }
.cell { aspect-ratio: 16 / 10; background: linear-gradient(160deg, #2a3b4b, #1c2833); border-radius: 3px; position: relative; outline: 1px solid #2f4152; }
.cell.rec { outline: 1px solid var(--tally); }
.cell.alert { outline: 2px solid var(--tally); }
.cam, .tc { position: absolute; font-size: 10px; color: #9fb0c0; }
.cam { left: 7px; top: 6px; }
.tc { left: 7px; bottom: 6px; font-size: 10px; }
.recdot { position: absolute; right: 8px; top: 8px; width: 7px; height: 7px; border-radius: 50%; background: var(--tally); animation: blink 1.6s steps(2, jump-none) infinite; }
@keyframes blink { 50% { opacity: .25; } }
.claim { color: #c8d3dd; font-size: var(--fs-lg); line-height: 1.5; max-width: 22em; margin: 0; }
.panel-wrap { display: grid; place-items: center; padding: 32px; background: var(--paper); }
.card { width: 100%; max-width: 380px; display: flex; flex-direction: column; gap: 16px; }
.logo { display: flex; align-items: center; gap: 12px; margin-bottom: 8px; }
.logo h1 { font-size: var(--fs-xl); }
label { display: flex; flex-direction: column; gap: 6px; font-size: var(--fs-sm); color: var(--text-2); font-weight: 500; }
.go { margin-top: 4px; width: 100%; }
.error { color: var(--tally); margin: 0; font-size: var(--fs-sm); }
.note { background: var(--amber-wash); color: var(--amber); padding: 8px 12px; border-radius: var(--r-sm); margin: 0; font-size: var(--fs-sm); }
.foot { font-size: var(--fs-xs); margin: 0; }
@media (max-width: 860px) { .login { grid-template-columns: 1fr; } .intro { display: none; } }
</style>
