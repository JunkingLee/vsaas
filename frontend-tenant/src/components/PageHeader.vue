<template>
  <div class="flex flex-col md:flex-row md:items-center justify-between gap-gutter-md">
    <div class="flex flex-col gap-gutter-xs">
      <UiTypography variant="headline-lg">{{ title }}</UiTypography>
      <UiTypography v-if="subtitle" variant="body-md" tone="on-surface-variant">{{ subtitle }}</UiTypography>
    </div>
    <div class="flex flex-wrap items-center gap-gutter-sm">
      <slot name="actions" />
    </div>
  </div>
</template>

<script setup>
import UiTypography from './ui/UiTypography.vue'

// 页面头部：标题 + 副标题 + 右侧操作区。
// 结构与原型 04 的 PageHeader 一致。
defineProps({
  title: { type: String, required: true },
  subtitle: { type: String, default: '' }
})
</script>
