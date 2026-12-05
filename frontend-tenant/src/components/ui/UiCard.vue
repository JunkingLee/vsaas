<template>
  <component :is="interactive ? 'button' : 'div'" :class="cls" @click="interactive && $emit('click', $event)">
    <header
      v-if="$slots.header"
      class="flex items-center justify-between gap-gutter-md pb-gutter-md border-b border-light-outline-variant"
    >
      <slot name="header" />
    </header>
    <slot />
    <footer
      v-if="$slots.footer"
      class="flex items-center gap-gutter-sm pt-gutter-md border-t border-light-outline-variant"
    >
      <slot name="footer" />
    </footer>
  </component>
</template>

<script setup>
import { computed } from 'vue'

// 设计系统 Components 一节的 Card（card-elevated / card-action / card-interactive）。
// 规格：surface-container-lowest（#FFFFFF）+ 1px outline-variant 细边框
//      + 0 1px 3px rgba(26,28,27,0.04) 环境投影 + 16px 圆角（rounded-md）。
const props = defineProps({
  variant: {
    type: String,
    default: 'elevated',
    validator: (v) => ['elevated', 'action', 'interactive'].includes(v)
  },
  padding: {
    type: String,
    default: 'md',
    validator: (v) => ['none', 'sm', 'md', 'lg'].includes(v)
  }
})
defineEmits(['click'])

const PADDING = { none: 'p-0', sm: 'p-gutter-md', md: 'p-gutter-lg', lg: 'p-gutter-xl' }

const interactive = computed(() => props.variant === 'interactive' || props.variant === 'action')

const cls = computed(() => [
  'bg-light-surface-container-lowest border border-light-outline-variant rounded-md text-left',
  'shadow-[0_1px_3px_rgba(26,28,27,0.04)]',
  PADDING[props.padding],
  interactive.value && [
    'transition-colors duration-state-change ease-state-change',
    'hover:border-light-primary focus-visible:outline focus-visible:outline-2 focus-visible:outline-light-secondary'
  ]
])
</script>
