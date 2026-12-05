<template>
  <span :class="cls">
    <span class="w-1.5 h-1.5 rounded-full" :class="dot" />
    <span class="font-label text-label-sm">{{ label }}</span>
  </span>
</template>

<script setup>
import { computed } from 'vue'

// 状态胶囊。设计系统的状态语义：绿=在线、橙=高延迟警告、红=离线/严重告警。
// 规格：状态徽章使用全圆角（rounded-full）。
const props = defineProps({
  status: {
    type: String,
    required: true,
    validator: (v) => ['online', 'warning', 'offline', 'neutral'].includes(v)
  },
  label: { type: String, required: true }
})

const TONE = {
  online: 'bg-success-container text-on-success-container',
  warning: 'bg-warning-container text-on-warning-container',
  offline: 'bg-light-error-container text-light-on-error-container',
  neutral: 'bg-light-surface-container text-light-on-surface-variant'
}

const DOT = {
  online: 'bg-success',
  warning: 'bg-warning',
  offline: 'bg-light-error',
  neutral: 'bg-light-outline'
}

const cls = computed(() => ['inline-flex items-center gap-gutter-xs px-2 py-0.5 rounded-full', TONE[props.status]])
const dot = computed(() => DOT[props.status])
</script>
