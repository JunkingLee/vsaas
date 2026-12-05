<template>
  <button :type="type" :class="cls" :disabled="disabled || loading" @click="$emit('click', $event)">
    <span v-if="loading" class="material-symbols-outlined text-title-lg animate-spin">progress_activity</span>
    <span v-else-if="icon" class="material-symbols-outlined text-title-lg">{{ icon }}</span>
    <span v-if="!iconOnly" class="font-label text-label-lg"><slot /></span>
  </button>
</template>

<script setup>
import { computed } from 'vue'

// 设计系统 Components 一节的 Button（button-primary / button-icon / button-with-icon）。
// 规格：按钮使用 10px 圆角（rounded-DEFAULT）；状态反馈 100ms ease-out。
// 文案遵循「动词 + 对象」格式，不使用「确定」「提交」等泛化词。
const props = defineProps({
  variant: {
    type: String,
    default: 'primary',
    validator: (v) => ['primary', 'secondary', 'ghost', 'danger'].includes(v)
  },
  icon: { type: String, default: '' },
  iconOnly: { type: Boolean, default: false },
  type: { type: String, default: 'button' },
  disabled: { type: Boolean, default: false },
  loading: { type: Boolean, default: false },
  block: { type: Boolean, default: false }
})
defineEmits(['click'])

const VARIANT = {
  primary: 'bg-light-primary text-light-on-primary hover:bg-light-primary-container',
  secondary: 'bg-light-secondary-container text-light-on-secondary-container hover:bg-light-surface-variant',
  ghost: 'bg-transparent text-light-on-surface-variant hover:bg-light-surface-container-low hover:text-light-on-surface',
  danger: 'bg-light-error text-light-on-error hover:opacity-90'
}

const cls = computed(() => [
  'inline-flex items-center justify-center gap-gutter-sm rounded font-label text-label-lg',
  'transition-colors duration-state-change ease-state-change',
  'disabled:opacity-50 disabled:cursor-not-allowed',
  props.iconOnly ? 'p-gutter-sm' : 'px-gutter-lg py-gutter-sm',
  VARIANT[props.variant],
  props.block && 'w-full'
])
</script>
