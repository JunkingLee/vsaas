<template>
  <UiCard class="flex flex-col gap-gutter-sm">
    <div class="flex items-center justify-between gap-gutter-sm">
      <UiTypography variant="body-md" tone="on-surface-variant">{{ label }}</UiTypography>
      <span class="material-symbols-outlined text-title-lg text-light-on-surface-variant">{{ icon }}</span>
    </div>
    <div v-if="unavailable" class="font-display text-headline-lg text-light-outline">暂无数据</div>
    <div v-else class="font-display text-headline-lg text-light-on-surface tabular-nums">{{ value }}</div>
    <div class="flex items-center gap-gutter-xs">
      <span v-if="!unavailable && status" :class="['w-2 h-2 rounded-full', dotClass]" />
      <UiTypography variant="label-sm" :tone="unavailable ? 'outline' : 'on-surface-variant'">
        {{ unavailable ? '后端接口未提供' : note }}
      </UiTypography>
    </div>
  </UiCard>
</template>

<script setup>
import { computed } from 'vue'
import UiCard from './ui/UiCard.vue'
import UiTypography from './ui/UiTypography.vue'

// KPI 指标卡（原型 04 的 4 张：在线摄像机 / NVR 网关健康度 / 云端存储用量 / 平均推流延迟）。
// unavailable 为 true 时显示「暂无数据」，用于 real 模式下后端无接口的指标。
const props = defineProps({
  label: { type: String, required: true },
  icon: { type: String, required: true },
  value: { type: String, default: '' },
  note: { type: String, default: '' },
  status: {
    type: String,
    default: '',
    validator: (v) => ['', 'online', 'warning', 'offline'].includes(v)
  },
  unavailable: { type: Boolean, default: false }
})

// 设计系统的状态语义：绿=在线、橙=高延迟警告、红=离线/严重告警
const dotClass = computed(() => ({
  online: 'bg-success',
  warning: 'bg-warning',
  offline: 'bg-light-error'
}[props.status] || 'bg-light-outline'))
</script>
