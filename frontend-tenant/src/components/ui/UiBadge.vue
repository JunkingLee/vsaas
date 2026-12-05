<template>
  <span v-if="variant === 'numeric'" :class="numericClass">
    <slot>{{ count }}</slot>
  </span>
  <span v-else :class="dotClass" />
</template>

<script setup>
import { computed } from 'vue'

// 设计系统 Components 一节的 Badge（badge-numeric / badge-dot）。
// 规格：状态徽章使用全圆角（rounded-full），数字用 tabular-nums 对齐。
const props = defineProps({
  variant: {
    type: String,
    default: 'numeric',
    validator: (v) => ['numeric', 'dot'].includes(v)
  },
  count: { type: [Number, String], default: null },
  tone: {
    type: String,
    default: 'primary',
    validator: (v) => ['primary', 'error', 'success', 'warning', 'neutral'].includes(v)
  }
})

const TONE = {
  primary: 'bg-light-primary text-light-on-primary',
  error: 'bg-light-error text-light-on-error',
  success: 'bg-success text-on-success',
  warning: 'bg-warning text-on-warning',
  neutral: 'bg-light-surface-container text-light-on-surface-variant'
}

const numericClass = computed(() => [
  'inline-flex items-center justify-center min-w-5 h-5 px-1.5 rounded-full font-label text-label-sm tabular-nums',
  TONE[props.tone]
])

const dotClass = computed(() => ['inline-block w-2 h-2 rounded-full', TONE[props.tone]])
</script>
