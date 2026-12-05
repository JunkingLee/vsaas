<template>
  <component :is="tag" :class="cls"><slot /></component>
</template>

<script setup>
import { computed } from 'vue'

// 设计系统 Components 一节的 Typography（typography-display / typography-body / typography-label）。
// variant 取值与 tailwind.config.js 的 fontSize 一致，
// 字体族由 fontFamily 决定：display/headline 用 Plus Jakarta Sans，
// title/body/label 用 Inter，mono-md 用 JetBrains Mono。
const props = defineProps({
  variant: {
    type: String,
    required: true,
    validator: (v) => [
      'display-lg', 'display-lg-mobile', 'headline-lg', 'headline-md',
      'title-lg', 'title-md', 'body-lg', 'body-md', 'label-lg', 'label-sm', 'mono-md'
    ].includes(v)
  },
  tone: {
    type: String,
    default: 'on-surface',
    validator: (v) => ['on-surface', 'on-surface-variant', 'primary', 'error', 'success', 'warning', 'outline'].includes(v)
  },
  as: { type: String, default: '' }
})

const TAG = {
  'display-lg': 'h1',
  'display-lg-mobile': 'h1',
  'headline-lg': 'h2',
  'headline-md': 'h3',
  'title-lg': 'h4',
  'title-md': 'h5',
  'body-lg': 'p',
  'body-md': 'p',
  'label-lg': 'span',
  'label-sm': 'span',
  'mono-md': 'span'
}

const FONT = {
  'display-lg': 'font-display',
  'display-lg-mobile': 'font-display',
  'headline-lg': 'font-headline',
  'headline-md': 'font-headline',
  'title-lg': 'font-title',
  'title-md': 'font-title',
  'body-lg': 'font-body',
  'body-md': 'font-body',
  'label-lg': 'font-label',
  'label-sm': 'font-label',
  'mono-md': 'font-mono tabular-nums'
}

const TONE = {
  'on-surface': 'text-light-on-surface',
  'on-surface-variant': 'text-light-on-surface-variant',
  primary: 'text-light-primary',
  error: 'text-light-error',
  success: 'text-success',
  warning: 'text-warning',
  outline: 'text-light-outline'
}

const tag = computed(() => props.as || TAG[props.variant])
const cls = computed(() => ['m-0', `text-${props.variant}`, FONT[props.variant], TONE[props.tone]])
</script>
