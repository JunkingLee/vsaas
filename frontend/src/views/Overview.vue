<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>总览</h1>
        <p>先处理告警，再看设备是否都在线。</p>
      </div>
      <el-button type="primary" @click="$router.push('/live')">打开实时画面</el-button>
    </div>

    <div v-if="arrears?.inArrears" class="banner" role="alert">
      <strong>有 {{ arrears.overdueBillCount }} 张账单未支付。</strong>
      <span>未支付超过 {{ arrears.overdueDays }} 天后将限制新增设备。</span>
      <router-link to="/billing">去支付</router-link>
    </div>

    <div class="grid">
      <section class="panel">
        <div class="panel-head">
          <h2>待处理告警 <span v-if="alarmTotal" class="count num">{{ alarmTotal }}</span></h2>
          <router-link to="/alarms">全部告警</router-link>
        </div>
        <ul v-if="alarms.length" class="alarm-list">
          <li v-for="a in alarms" :key="a.id">
            <span class="tag">{{ alarmLabel(a.alarmType) }}</span>
            <div class="body">
              <div>{{ a.alarmContent || '无详情' }}</div>
              <div class="muted meta">
                <span v-if="a.channelId">通道 {{ a.channelId }}</span>
                <span class="timecode">{{ fmtDateTime(a.alarmTime) }}</span>
                <span>{{ relTime(a.alarmTime) }}</span>
              </div>
            </div>
            <el-button v-if="auth.canOperate" size="small" @click="markHandled(a)">标记已处理</el-button>
          </li>
        </ul>
        <div v-else-if="!loading" class="empty"><strong>没有待处理的告警</strong>新的告警会实时出现在这里。</div>
      </section>

      <section class="panel">
        <div class="panel-head"><h2>设备在线情况</h2><router-link to="/devices">设备管理</router-link></div>
        <div class="health">
          <div class="big num"><b>{{ stats.online }}</b><span>/ {{ stats.total }} 台在线</span></div>
          <div class="bar" role="img" :aria-label="`${stats.online} 台在线，${stats.offline} 台离线`">
            <i class="on" :style="{ width: pct + '%' }" />
          </div>
          <dl>
            <div><dt class="status ok">在线</dt><dd class="num">{{ stats.online }}</dd></div>
            <div><dt class="status off">离线</dt><dd class="num">{{ stats.offline }}</dd></div>
          </dl>
          <p v-if="stats.offline > 0" class="muted warn-text">有 {{ stats.offline }} 台设备离线，请检查供电和网络。</p>
          <p v-else-if="stats.total === 0" class="muted warn-text">还没有设备，先去添加第一台。</p>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getAlarms, getArrears, getOnlineStats, handleAlarm } from '../api'
import { useAuth } from '../stores/auth'
import { useAlerts } from '../stores/alerts'
import { alarmLabel, fmtDateTime, relTime } from '../utils/format'

const auth = useAuth()
const alerts = useAlerts()
const alarms = ref([])
const alarmTotal = ref(0)
const loading = ref(true)
const stats = reactive({ total: 0, online: 0, offline: 0 })
const arrears = ref(null)
const pct = computed(() => (stats.total ? Math.round((stats.online / stats.total) * 100) : 0))

async function load() {
  const [a, s] = await Promise.allSettled([getAlarms({ status: 0, page: 1, size: 6 }), getOnlineStats()])
  if (a.status === 'fulfilled') { alarms.value = a.value.data?.records || []; alarmTotal.value = a.value.data?.total || 0 }
  if (s.status === 'fulfilled') Object.assign(stats, s.value.data || {})
  loading.value = false
  if (auth.isTenantAdmin) { try { arrears.value = (await getArrears()).data } catch (e) { /* 无权限或未开通计费 */ } }
}
async function markHandled(a) {
  await handleAlarm(a.id)
  ElMessage.success('已标记为已处理')
  alerts.refreshCount()
  load()
}
onMounted(load)
watch(() => alerts.lastEvent, load)
</script>

<style scoped>
.grid { display: grid; grid-template-columns: minmax(0, 1.7fr) minmax(280px, 1fr); gap: 20px; align-items: start; }
.banner { display: flex; gap: 12px; flex-wrap: wrap; background: var(--amber-wash); border: 1px solid #ecd49c; color: #7a4d06; padding: 10px 16px; border-radius: var(--r-md); margin-bottom: 20px; }
.count { background: var(--tally); color: #fff; border-radius: 10px; padding: 0 8px; font-size: var(--fs-xs); margin-left: 6px; vertical-align: 2px; }
.alarm-list { list-style: none; margin: 0; padding: 0; }
.alarm-list li { display: flex; gap: 14px; align-items: center; padding: 14px 18px; border-bottom: 1px solid var(--line-soft); }
.alarm-list li:last-child { border-bottom: 0; }
.tag { flex: none; min-width: 84px; text-align: center; background: var(--tally-wash); color: var(--tally); font-size: var(--fs-sm); font-weight: 600; padding: 3px 8px; border-radius: var(--r-sm); }
.body { flex: 1; min-width: 0; }
.meta { display: flex; gap: 14px; font-size: var(--fs-sm); flex-wrap: wrap; }
.health { padding: 18px; }
.big b { font-size: var(--fs-xl); font-weight: 600; }
.big span { margin-left: 8px; color: var(--text-3); }
.bar { height: 10px; background: var(--line-soft); border-radius: 5px; overflow: hidden; margin: 14px 0 18px; }
.bar .on { display: block; height: 100%; background: var(--moss); border-radius: 5px; transition: width .4s; }
dl { margin: 0; display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
dl div { border: 1px solid var(--line-soft); border-radius: var(--r-sm); padding: 10px 12px; }
dd { margin: 4px 0 0; font-size: var(--fs-lg); font-weight: 600; }
.warn-text { margin: 14px 0 0; font-size: var(--fs-sm); }
@media (max-width: 980px) { .grid { grid-template-columns: 1fr; } }
</style>
