<template>
  <UiCard variant="interactive" padding="none" class="overflow-hidden flex flex-col" @click="$emit('open', channel)">
    <!-- 视频预览框：设计系统规定使用 6px 圆角（rounded-sm） -->
    <div class="relative aspect-video bg-light-inverse-surface rounded-t-md flex items-center justify-center overflow-hidden">
      <span v-if="!isOnline" class="material-symbols-outlined text-[32px] text-light-inverse-on-surface opacity-60">videocam_off</span>
      <span v-else class="material-symbols-outlined text-[32px] text-light-inverse-on-surface opacity-40">videocam</span>
      <div class="absolute left-2 top-2">
        <StatusPill :status="status" :label="statusLabel" />
      </div>
      <div
        v-if="channel.extra?.latencyMs != null"
        class="absolute right-2 top-2 px-1.5 py-0.5 rounded bg-light-scrim/60 text-light-inverse-on-surface font-mono text-mono-md tabular-nums"
      >
        {{ channel.extra.latencyMs }}ms
      </div>
    </div>

    <div class="flex flex-col gap-gutter-xs p-gutter-md">
      <UiTypography variant="title-md">{{ channel.channelName }}</UiTypography>
      <UiTypography variant="mono-md" tone="on-surface-variant">{{ channel.channelCode }}</UiTypography>
      <UiTypography variant="body-md" tone="on-surface-variant">{{ streamNote }}</UiTypography>

      <div v-if="channel.extra?.storageUsedPct != null" class="flex items-center gap-gutter-sm pt-gutter-xs">
        <div class="flex-1 h-1.5 rounded-full bg-light-surface-container overflow-hidden">
          <div class="h-full rounded-full bg-light-primary" :style="{ width: channel.extra.storageUsedPct + '%' }" />
        </div>
        <UiTypography variant="label-sm" tone="on-surface-variant">云存已用 {{ channel.extra.storageUsedPct }}%</UiTypography>
      </div>

      <div class="flex items-center gap-gutter-sm pt-gutter-xs">
        <UiButton variant="ghost" icon="history" @click.stop="$emit('playback', channel)">查看回放</UiButton>
        <UiButton v-if="status === 'warning'" variant="secondary" @click.stop="$emit('switch-substream', channel)">
          切换子码流
        </UiButton>
      </div>
    </div>
  </UiCard>
</template>

<script setup>
import { computed } from 'vue'
import UiCard from './ui/UiCard.vue'
import UiButton from './ui/UiButton.vue'
import UiTypography from './ui/UiTypography.vue'
import StatusPill from './StatusPill.vue'

// 摄像机网格卡（原型 04 的摄像机状态网格）。
// 文案遵循设计系统：离线时明确给出原因与下一步建议。
const props = defineProps({
  channel: { type: Object, required: true }
})
defineEmits(['open', 'playback', 'switch-substream'])

const isOnline = computed(() => props.channel.status === 1)

const status = computed(() => {
  if (!isOnline.value) return 'offline'
  if ((props.channel.extra?.latencyMs ?? 0) > 100) return 'warning'
  return 'online'
})

const statusLabel = computed(() => ({ online: '在线', warning: '高延迟', offline: '离线' }[status.value]))

const streamNote = computed(() => {
  const e = props.channel.extra || {}
  if (!isOnline.value) return 'NVR 网关心跳超时 · 建议检查门店路由器供电'
  if (status.value === 'warning') return `上行波动 · 丢包率 ${e.packetLossPct}%，建议切换子码流`
  return `云端循环录像中 · ${e.resolution} ${e.codec} · 码率 ${e.bitrateMbps} Mbps`
})
</script>
