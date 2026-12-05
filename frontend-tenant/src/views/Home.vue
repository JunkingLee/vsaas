<template>
  <div class="flex flex-col gap-gutter-lg">
    <PageHeader title="设备与监控总览" :subtitle="subtitle">
      <template #actions>
        <UiSearchbar v-model="keyword" placeholder="搜索通道名称或编号" />
        <UiButton variant="secondary" icon="refresh" :loading="refreshing" @click="reload">刷新流状态</UiButton>
        <UiButton icon="add_circle" @click="router.push('/devices')">接入摄像机</UiButton>
      </template>
    </PageHeader>

    <div class="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-gutter-md">
      <StatCard
        label="在线摄像机"
        icon="videocam"
        :value="`${stats.online} / ${stats.total}`"
        :note="`在线率 ${onlinePct}%`"
        :status="onlinePct >= 95 ? 'online' : 'warning'"
      />
      <StatCard
        label="NVR 网关健康度"
        icon="router"
        :value="nvr ? `${nvr.healthy} / ${nvr.total}` : ''"
        :note="nvr?.allHealthy ? '全部心跳正常' : '存在心跳异常'"
        :status="nvr?.allHealthy ? 'online' : 'warning'"
        :unavailable="!nvr"
      />
      <StatCard
        label="云端存储用量"
        icon="cloud_queue"
        :value="storage ? `${storage.usedTb} TB` : ''"
        :note="storage ? `配额 ${storage.quotaTb} TB · 余 ${storage.remainDays} 天` : ''"
        status="online"
        :unavailable="!storage"
      />
      <StatCard
        label="平均推流延迟"
        icon="speed"
        :value="latency ? `${latency.avgMs} ms` : ''"
        :note="latency?.transport || ''"
        :status="(latency?.avgMs ?? 0) > 100 ? 'warning' : 'online'"
        :unavailable="!latency"
      />
    </div>

    <div class="flex flex-wrap items-center justify-between gap-gutter-md">
      <FilterChips v-model="orgFilter" :options="orgOptions" />
      <div class="flex items-center gap-gutter-xs">
        <button
          v-for="g in grids"
          :key="g.value"
          type="button"
          :class="[
            'px-gutter-md py-gutter-sm rounded font-label text-label-lg transition-colors duration-state-change ease-state-change',
            grid === g.value
              ? 'bg-light-primary text-light-on-primary'
              : 'bg-light-surface-container-high text-light-on-surface'
          ]"
          @click="grid = g.value"
        >
          {{ g.label }}
        </button>
      </div>
    </div>

    <div v-if="loading" class="grid gap-gutter-md" :class="gridClass">
      <UiCard v-for="i in 6" :key="i" class="h-64 animate-pulse" />
    </div>
    <div v-else-if="!filtered.length" class="flex flex-col items-center gap-gutter-sm py-gutter-xl">
      <span class="material-symbols-outlined text-[32px] text-light-outline">videocam_off</span>
      <UiTypography variant="body-md" tone="on-surface-variant">没有匹配的摄像机通道</UiTypography>
      <UiTypography variant="label-sm" tone="outline">尝试清除搜索词或切换门店筛选</UiTypography>
    </div>
    <div v-else class="grid gap-gutter-md" :class="gridClass">
      <CameraTile
        v-for="ch in filtered"
        :key="ch.id"
        :channel="ch"
        @open="router.push(`/live/${ch.id}`)"
        @playback="router.push({ path: '/playback', query: { channelId: ch.id } })"
        @switch-substream="onSwitchSubstream"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageHeader from '../components/PageHeader.vue'
import StatCard from '../components/StatCard.vue'
import FilterChips from '../components/FilterChips.vue'
import CameraTile from '../components/CameraTile.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiSearchbar from '../components/ui/UiSearchbar.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import {
  getOnlineStats, getChannelList, getOrgList,
  getNvrHealth, getStorageUsage, getStreamLatency
} from '../api'

// 设备与监控总览（原型 04）。
// 4 张 KPI 中只有「在线摄像机」有真实后端接口；其余 3 张调后端暂无的接口，
// 失败即置 null，StatCard 显示「暂无数据 / 后端接口未提供」。

const router = useRouter()
const loading = ref(true)
const refreshing = ref(false)
const keyword = ref('')
const orgFilter = ref('all')
const grid = ref(4)
const grids = [
  { label: '单路', value: 1 },
  { label: '4 宫格', value: 4 },
  { label: '6 宫格', value: 6 }
]

const stats = ref({ total: 0, online: 0, offline: 0 })
const nvr = ref(null)
const storage = ref(null)
const latency = ref(null)
const channels = ref([])
const orgs = ref([])
const lastSync = ref('')

const subtitle = computed(() =>
  `共接入 ${orgs.value.length} 家门店 · ${stats.value.total} 路摄像机，最近心跳同步 ${lastSync.value || '—'}`)

const onlinePct = computed(() =>
  (stats.value.total ? ((stats.value.online / stats.value.total) * 100).toFixed(1) : '0.0'))

const orgOptions = computed(() => [
  { label: '全部门店', value: 'all', count: channels.value.length },
  ...orgs.value.map((o) => ({
    label: o.orgName,
    value: o.id,
    count: channels.value.filter((c) => c.extra?.orgId === o.id).length
  })),
  { label: '仅看异常', value: 'abnormal', count: channels.value.filter(isAbnormal).length }
])

const filtered = computed(() => channels.value.filter((c) => {
  if (orgFilter.value === 'abnormal' && !isAbnormal(c)) return false
  if (orgFilter.value !== 'all' && orgFilter.value !== 'abnormal' && c.extra?.orgId !== orgFilter.value) return false
  if (keyword.value) {
    const k = keyword.value.toLowerCase()
    if (!c.channelName.toLowerCase().includes(k) && !c.channelCode.toLowerCase().includes(k)) return false
  }
  return true
}))

const gridClass = computed(() => ({
  1: 'grid-cols-1',
  4: 'grid-cols-1 sm:grid-cols-2 xl:grid-cols-4',
  6: 'grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6'
}[grid.value]))

function isAbnormal(c) {
  return c.status !== 1 || (c.extra?.latencyMs ?? 0) > 100
}

/** 后端无接口的能力：失败即置 null，StatCard 显示「暂无数据」 */
async function tryLoad(fn, target) {
  try {
    const r = await fn()
    target.value = r.data ?? null
  } catch {
    target.value = null
  }
}

async function load() {
  loading.value = true
  try {
    const [s, c, o] = await Promise.all([
      getOnlineStats(),
      getChannelList({ page: 1, size: 100 }),
      getOrgList()
    ])
    stats.value = s.data || { total: 0, online: 0, offline: 0 }
    channels.value = c.data?.records || []
    orgs.value = o.data || []
    await Promise.all([
      tryLoad(getNvrHealth, nvr),
      tryLoad(getStorageUsage, storage),
      tryLoad(getStreamLatency, latency)
    ])
    lastSync.value = new Date().toTimeString().slice(0, 8)
  } catch (e) {
    ElMessage.error(e?.msg || '加载失败')
  } finally {
    loading.value = false
  }
}

async function reload() {
  refreshing.value = true
  await load()
  refreshing.value = false
  ElMessage.success('流状态已刷新')
}

function onSwitchSubstream(ch) {
  ElMessage.info(`已请求切换 ${ch.channelCode} 至子码流`)
}

onMounted(load)
</script>
