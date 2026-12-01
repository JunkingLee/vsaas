<template>
  <div class="page">
    <div class="page-head"><div><h1>录像回放</h1><p>选择通道和日期，点击时间轴上的青色片段播放。红色刻度是当天的告警时刻。</p></div></div>

    <div class="toolbar">
      <el-select v-model="channelId" placeholder="选择通道" style="width: 240px" filterable @change="load">
        <el-option v-for="c in channels" :key="c.id" :label="c.channelName || c.channelCode" :value="c.id" />
      </el-select>
      <el-date-picker v-model="date" type="date" :clearable="false" :disabled-date="(d) => d > new Date()" value-format="YYYY-MM-DD" @change="load" />
      <el-button @click="shift(-1)">前一天</el-button>
      <el-button :disabled="date >= today" @click="shift(1)">后一天</el-button>
    </div>

    <section class="panel">
      <div class="player">
        <video ref="video" controls playsinline @timeupdate="onTime" @error="onVideoError" />
        <div v-if="!current" class="ph">{{ channelId ? (segments.length ? '点击下方时间轴选择一段录像' : emptyText) : '先选择一个通道' }}</div>
      </div>
      <div class="tl-wrap">
        <TimelineBar :day="dayStart" :segments="segments" :alarms="alarmMarks" :active-id="current?.id" :at="at" @select="play" />
      </div>
    </section>

    <section v-if="segments.length" class="panel list">
      <div class="panel-head"><h2>当天片段</h2><span class="muted">共 {{ segments.length }} 段</span></div>
      <el-table :data="segments" size="small" @row-click="(r) => play({ segment: r, at: r.start })">
        <el-table-column label="开始" width="120"><template #default="{ row }"><span class="timecode">{{ fmtTime(row.start) }}</span></template></el-table-column>
        <el-table-column label="结束" width="120"><template #default="{ row }"><span class="timecode">{{ fmtTime(row.end) }}</span></template></el-table-column>
        <el-table-column label="时长" width="110"><template #default="{ row }">{{ dur(row) }}</template></el-table-column>
        <el-table-column label="大小" width="110"><template #default="{ row }">{{ fmtSize(row.size) }}</template></el-table-column>
        <el-table-column label=""><template #default="{ row }"><el-button link type="primary" @click.stop="play({ segment: row, at: row.start })">播放</el-button></template></el-table-column>
      </el-table>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import TimelineBar from '../components/TimelineBar.vue'
import { getAlarms, getChannels, getRecordFiles, getRecordPlay } from '../api'
import { alarmLabel, fmtDay, fmtSize, fmtTime } from '../utils/format'

const channels = ref([])
const channelId = ref(null)
const today = fmtDay(new Date())
const date = ref(today)
const segments = ref([])
const alarmMarks = ref([])
const current = ref(null)
const at = ref(null)
const video = ref()
const loaded = ref(false)

const dayStart = computed(() => new Date(date.value + 'T00:00:00'))
const emptyText = computed(() => (loaded.value ? '这一天没有录像' : ''))
const toDate = (v) => new Date(String(v).replace(' ', 'T'))
const dur = (r) => { const m = Math.round((r.end - r.start) / 60000); return m >= 60 ? `${Math.floor(m / 60)} 小时 ${m % 60} 分` : `${m} 分钟` }

async function load() {
  current.value = null; at.value = null; segments.value = []; alarmMarks.value = []; loaded.value = false
  if (video.value) { video.value.removeAttribute('src'); video.value.load() }
  if (!channelId.value) return
  const [r, a] = await Promise.all([
    getRecordFiles({ channelId: channelId.value, startTime: date.value + ' 00:00:00', endTime: date.value + ' 23:59:59', page: 1, size: 200 }),
    getAlarms({ channelId: channelId.value, page: 1, size: 200 })
  ])
  segments.value = (r.data?.records || []).map((f) => ({ id: f.id, start: toDate(f.startTime), end: toDate(f.endTime), size: f.fileSize }))
  alarmMarks.value = (a.data?.records || []).map((x) => ({ time: toDate(x.alarmTime), label: alarmLabel(x.alarmType) }))
    .filter((m) => fmtDay(m.time) === date.value)
  loaded.value = true
}

async function play({ segment, at: t }) {
  const res = await getRecordPlay(segment.id)
  const url = res.data?.playUrl
  if (!url) { ElMessage.warning('这段录像暂时无法播放'); return }
  current.value = segment
  at.value = t
  await nextTick()
  video.value.src = url
  const offset = Math.max(0, (t - segment.start) / 1000)
  video.value.onloadedmetadata = () => { video.value.currentTime = Math.min(offset, video.value.duration || offset) }
  video.value.play().catch(() => {})
}
function onTime() {
  if (current.value) at.value = new Date(current.value.start.getTime() + video.value.currentTime * 1000)
}
function onVideoError() {
  if (current.value) ElMessage.error('录像加载失败，播放地址可能已过期，请重新点击该片段')
}
function shift(n) {
  const d = new Date(date.value + 'T00:00:00'); d.setDate(d.getDate() + n)
  date.value = fmtDay(d); load()
}
onMounted(async () => {
  channels.value = (await getChannels({ page: 1, size: 200 })).data?.records || []
  if (channels.value.length) { channelId.value = channels.value[0].id; load() }
})
</script>

<style scoped>
.player { position: relative; background: #0f1820; aspect-ratio: 16 / 7; max-height: 460px; border-radius: var(--r-md) var(--r-md) 0 0; overflow: hidden; }
.player video { width: 100%; height: 100%; background: #000; display: block; }
.ph { position: absolute; inset: 0; display: grid; place-items: center; color: #8fa1b2; background: #0f1820; pointer-events: none; }
.tl-wrap { padding: 16px 18px 0; }
.list { margin-top: 20px; }
</style>
