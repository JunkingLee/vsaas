<template>
  <div class="flex flex-col gap-gutter-lg">
    <PageHeader
      title="异常告警中心"
      subtitle="WebSocket 实时通道已连接 · 点击左侧任意告警可实时联动右侧证据"
    >
      <template #actions>
        <UiButton variant="secondary" icon="done_all" @click="markAllRead">全部标记已读</UiButton>
        <!-- 后端无告警规则配置接口，置灰保留视觉 -->
        <UiButton icon="tune" disabled>配置告警规则</UiButton>
      </template>
    </PageHeader>

    <div class="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-gutter-md">
      <StatCard
        label="待处理告警"
        icon="error"
        :value="summary ? `${summary.pending} 条` : ''"
        :note="summary ? `含 ${summary.pendingCritical} 条严重离线` : ''"
        status="offline"
        :unavailable="!summary"
      />
      <StatCard
        label="今日 AI 识别事件"
        icon="smart_toy"
        :value="summary ? `${summary.todayAiEvents} 条` : ''"
        :note="summary ? '区域入侵 / 离岗' : ''"
        status="online"
        :unavailable="!summary"
      />
      <StatCard
        label="平均响应耗时"
        icon="timer"
        :value="summary ? `${summary.avgResponseMinutes} 分钟` : ''"
        :note="summary ? `达标率 ${summary.compliancePct}%` : ''"
        status="online"
        :unavailable="!summary"
      />
      <StatCard
        label="已开启通知渠道"
        icon="mark_chat_read"
        :value="summary ? `${summary.notifyChannels} 路` : ''"
        :note="summary ? 'App / 企微 / 短信' : ''"
        status="online"
        :unavailable="!summary"
      />
    </div>

    <div class="grid grid-cols-1 xl:grid-cols-[1fr_380px] gap-gutter-lg">
      <div class="flex flex-col gap-gutter-md">
        <UiTypography variant="title-md">实时告警事件流</UiTypography>
        <FilterChips v-model="filter" :options="filterOptions" />

        <div v-if="loading" class="flex flex-col gap-gutter-sm">
          <UiCard v-for="i in 4" :key="i" class="h-24 animate-pulse" />
        </div>
        <div v-else-if="!filtered.length" class="flex flex-col items-center gap-gutter-sm py-gutter-xl">
          <span class="material-symbols-outlined text-[32px] text-light-outline">notifications_off</span>
          <UiTypography variant="body-md" tone="on-surface-variant">当前筛选条件下没有告警</UiTypography>
        </div>
        <div v-else class="flex flex-col gap-gutter-sm">
          <UiCard
            v-for="a in filtered"
            :key="a.id"
            variant="interactive"
            :class="selected?.id === a.id ? '!border-light-primary ring-1 ring-light-primary' : ''"
            @click="selected = a"
          >
            <div class="flex items-start justify-between gap-gutter-md">
              <div class="flex flex-col gap-gutter-xs min-w-0">
                <div class="flex items-center gap-gutter-sm">
                  <StatusPill :status="levelOf(a)" :label="a.extra?.levelLabel || a.alarmType" />
                  <span class="font-mono text-mono-md text-light-on-surface-variant tabular-nums">{{ timeOf(a) }}</span>
                </div>
                <UiTypography variant="title-md">
                  {{ a.extra?.channelName || '未知通道' }}（{{ a.extra?.channelCode || '—' }}）
                </UiTypography>
                <UiTypography variant="body-md" tone="on-surface-variant">{{ a.alarmContent }}</UiTypography>
              </div>
              <UiButton
                v-if="a.status === 0"
                :variant="a.extra?.level === 'critical' ? 'danger' : 'secondary'"
                class="shrink-0"
                :loading="handling === a.id"
                @click.stop="handle(a)"
              >
                {{ a.extra?.actionLabel || '处理' }}
              </UiButton>
              <UiButton v-else variant="ghost" class="shrink-0" @click.stop="goPlayback(a)">回放片段</UiButton>
            </div>
          </UiCard>
        </div>
      </div>

      <UiCard class="flex flex-col gap-gutter-md self-start">
        <UiTypography variant="title-md">告警抓拍与联动录像</UiTypography>
        <template v-if="selected">
          <div class="aspect-video bg-light-inverse-surface rounded-sm flex items-center justify-center">
            <span class="material-symbols-outlined text-[32px] text-light-inverse-on-surface opacity-60">image</span>
          </div>
          <dl class="flex flex-col gap-gutter-sm">
            <div v-for="d in detailRows" :key="d.label" class="flex justify-between gap-gutter-md">
              <dt class="font-label text-label-sm text-light-on-surface-variant shrink-0">{{ d.label }}</dt>
              <dd class="font-body text-body-md text-light-on-surface text-right">{{ d.value }}</dd>
            </div>
          </dl>
          <UiButton variant="secondary" icon="history" @click="goPlayback(selected)">查看联动录像</UiButton>
        </template>
        <template v-else>
          <UiTypography variant="body-md" tone="on-surface-variant">
            在左侧选择一条告警以查看抓拍与联动录像
          </UiTypography>
        </template>
      </UiCard>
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
import StatusPill from '../components/StatusPill.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import { getAlarmList, getAlarmSummary, handleAlarm } from '../api'

// 异常告警中心（原型 07）。
// 左：实时告警事件流；右：选中告警的抓拍与联动录像。
// 4 张 KPI 依赖后端暂无的 getAlarmSummary，real 模式下显示「暂无数据」。

const router = useRouter()
const loading = ref(true)
const alarms = ref([])
const summary = ref(null)
const filter = ref('all')
const selected = ref(null)
const handling = ref(null)

const levelOf = (a) => (a.status === 1 ? 'online' : a.extra?.level === 'critical' ? 'offline' : 'warning')
const timeOf = (a) => (a.alarmTime || '').slice(11, 19)

const filterOptions = computed(() => [
  { label: '全部', value: 'all', count: alarms.value.length },
  { label: '未处理', value: 'pending', count: alarms.value.filter((a) => a.status === 0).length }
])

const filtered = computed(() =>
  (filter.value === 'pending' ? alarms.value.filter((a) => a.status === 0) : alarms.value))

const detailRows = computed(() => {
  const a = selected.value
  if (!a) return []
  return [
    { label: '事件编号', value: a.extra?.eventNo || '—' },
    { label: '所属门店', value: a.extra?.orgName || '—' },
    { label: '触发通道', value: a.extra?.channelCode || '—' },
    { label: '告警类型', value: a.alarmType },
    { label: '触发时间', value: a.alarmTime },
    { label: '处理状态', value: a.status === 1 ? '已处理' : '待处理' }
  ]
})

async function load() {
  loading.value = true
  try {
    const res = await getAlarmList({ page: 1, size: 50 })
    alarms.value = res.data?.records || []
    selected.value = alarms.value[0] || null
    try {
      summary.value = (await getAlarmSummary()).data
    } catch {
      summary.value = null
    }
  } catch (e) {
    ElMessage.error(e?.msg || '加载告警失败')
  } finally {
    loading.value = false
  }
}

async function handle(a) {
  handling.value = a.id
  try {
    await handleAlarm(a.id)
    a.status = 1
    ElMessage.success('已标记为已处理')
  } catch (e) {
    ElMessage.error(e?.msg || '处理失败')
  } finally {
    handling.value = null
  }
}

function markAllRead() {
  alarms.value.forEach((a) => { a.status = 1 })
  ElMessage.success('已全部标记为已读')
}

function goPlayback(a) {
  router.push({ path: '/playback', query: { channelId: a.channelId } })
}

onMounted(load)
</script>
