<template>
  <div class="flex flex-col gap-gutter-lg">
    <PageHeader
      title="录像回放中心"
      subtitle="MinIO 云端对象存储切片检索 · 支持按事件标记快速定位与剪辑导出"
    >
      <template #actions>
        <UiButton icon="download" :disabled="!selectedFile" @click="exportSlice">导出录像切片</UiButton>
      </template>
    </PageHeader>

    <div class="grid grid-cols-1 xl:grid-cols-[260px_1fr] gap-gutter-lg">
      <UiCard class="flex flex-col gap-gutter-md self-start">
        <UiTypography variant="title-md">选择门店通道</UiTypography>
        <div v-for="g in grouped" :key="g.orgName" class="flex flex-col gap-gutter-xs">
          <UiTypography variant="label-lg" tone="on-surface-variant">{{ g.orgName }}</UiTypography>
          <button
            v-for="p in g.plans"
            :key="p.channelId"
            type="button"
            :class="[
              'flex items-center justify-between px-gutter-sm py-gutter-xs rounded font-body text-body-md text-left',
              'transition-colors duration-state-change ease-state-change',
              activeChannelId === p.channelId
                ? 'bg-light-surface-variant text-light-primary'
                : 'text-light-on-surface hover:bg-light-surface-container-low'
            ]"
            @click="activeChannelId = p.channelId"
          >
            <span>{{ p.channelName }}</span>
            <span class="font-mono text-mono-md text-light-on-surface-variant tabular-nums">{{ p.retainDays }} 天</span>
          </button>
        </div>
      </UiCard>

      <div class="flex flex-col gap-gutter-lg">
        <UiCard class="flex flex-col gap-gutter-md">
          <div class="flex items-center justify-between">
            <UiTypography variant="title-md">{{ activePlan?.channelName || '未选择通道' }}</UiTypography>
            <UiTypography variant="mono-md" tone="on-surface-variant">{{ playTime }}</UiTypography>
          </div>
          <VideoPlayer
            v-model="protocol"
            :src="playUrl"
            spec="云端 HLS 回放"
            state-label="回放中"
            placeholder-text="选择通道以加载录像"
            :protocols="['HLS']"
          />
          <TimelineBar
            v-model:rate="rate"
            :markers="markers"
            :progress-pct="progressPct"
            :playing="playing"
            @toggle="playing = !playing"
            @seek="onSeek"
          />
        </UiCard>

        <DataTable
          :columns="columns"
          :data="files"
          :loading="loading"
          empty-icon="video_library"
          empty-text="该通道在所选时段没有录像切片"
          empty-hint="尝试调整时间范围或确认录像计划是否生效"
          @row-click="(row) => (selectedFile = row)"
        >
          <template #startTime="{ row }">
            <span class="font-mono text-mono-md tabular-nums">{{ row.startTime }}</span>
          </template>
          <template #endTime="{ row }">
            <span class="font-mono text-mono-md tabular-nums">{{ row.endTime }}</span>
          </template>
          <template #fileSize="{ row }">
            <span class="font-mono text-mono-md tabular-nums">{{ formatSize(row.fileSize) }}</span>
          </template>
        </DataTable>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageHeader from '../components/PageHeader.vue'
import DataTable from '../components/DataTable.vue'
import VideoPlayer from '../components/VideoPlayer.vue'
import TimelineBar from '../components/TimelineBar.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import { getRecordPlans, getRecordFiles, getRecordPlay, getTimelineMarkers } from '../api'

// 录像回放中心（原型 06）。
// 左：门店通道树；右：播放器 + 时间轴 + 录像切片表格。

const route = useRoute()
const loading = ref(false)
const plans = ref([])
const files = ref([])
const markers = ref([])
const activeChannelId = ref(null)
const selectedFile = ref(null)
const playUrl = ref('')
const protocol = ref('HLS')
const playing = ref(false)
const rate = ref('1.0x')
const playTime = ref('2026-12-04 14:20:11')
const progressPct = ref(63)

const columns = [
  { prop: 'startTime', label: '开始时间', width: 180 },
  { prop: 'endTime', label: '结束时间', width: 180 },
  { prop: 'fileSize', label: '大小', width: 120, align: 'right' },
  { prop: 'filePath', label: '对象路径' }
]

const grouped = computed(() => {
  const map = new Map()
  for (const p of plans.value) {
    if (!map.has(p.orgName)) map.set(p.orgName, [])
    map.get(p.orgName).push(p)
  }
  return [...map.entries()].map(([orgName, list]) => ({ orgName, plans: list }))
})

const activePlan = computed(() => plans.value.find((p) => p.channelId === activeChannelId.value))

function formatSize(bytes) {
  if (!bytes) return '—'
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

async function loadChannel() {
  if (!activeChannelId.value) return
  loading.value = true
  try {
    const [f, m] = await Promise.all([
      getRecordFiles({ channelId: activeChannelId.value, page: 1, size: 50 }),
      getTimelineMarkers().catch(() => ({ data: [] }))
    ])
    files.value = f.data?.records || []
    markers.value = m.data || []
    if (files.value.length) {
      selectedFile.value = files.value[0]
      const play = await getRecordPlay(files.value[0].id)
      playUrl.value = play.data?.hls || ''
    } else {
      selectedFile.value = null
      playUrl.value = ''
    }
  } catch (e) {
    ElMessage.error(e?.msg || '加载录像失败')
  } finally {
    loading.value = false
  }
}

function onSeek(delta) {
  progressPct.value = Math.min(100, Math.max(0, progressPct.value + delta / 6))
}

function exportSlice() {
  if (!selectedFile.value) return
  ElMessage.success(`已加入导出队列：${selectedFile.value.filePath}`)
}

watch(activeChannelId, loadChannel)

onMounted(async () => {
  try {
    const res = await getRecordPlans()
    plans.value = res.data || []
    const q = Number(route.query.channelId)
    activeChannelId.value =
      plans.value.find((p) => p.channelId === q)?.channelId ?? plans.value[0]?.channelId ?? null
  } catch (e) {
    ElMessage.error(e?.msg || '加载录像计划失败')
  }
})
</script>
