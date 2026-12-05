<template>
  <div class="flex flex-col gap-gutter-sm">
    <div class="flex items-center gap-gutter-sm">
      <UiButton variant="ghost" icon="replay_10" icon-only aria-label="快退 10 秒" @click="$emit('seek', -10)" />
      <UiButton
        variant="primary"
        :icon="playing ? 'pause' : 'play_arrow'"
        icon-only
        :aria-label="playing ? '暂停' : '播放'"
        @click="$emit('toggle')"
      />
      <UiButton variant="ghost" icon="forward_10" icon-only aria-label="快进 10 秒" @click="$emit('seek', 10)" />
      <div class="flex items-center gap-gutter-xs ml-gutter-md">
        <UiTypography variant="label-lg" tone="on-surface-variant">倍速</UiTypography>
        <button
          v-for="r in rates"
          :key="r"
          type="button"
          :class="[
            'px-gutter-sm py-1 rounded font-label text-label-sm transition-colors duration-state-change ease-state-change',
            rate === r
              ? 'bg-light-primary text-light-on-primary'
              : 'bg-light-surface-container text-light-on-surface-variant'
          ]"
          @click="$emit('update:rate', r)"
        >
          {{ r }}
        </button>
      </div>
    </div>

    <div class="relative h-10 bg-light-surface-container-low rounded overflow-hidden">
      <div class="absolute inset-y-0 left-0 bg-light-secondary-container" :style="{ width: progressPct + '%' }" />
      <div class="absolute inset-x-0 bottom-0 flex justify-between px-gutter-sm">
        <span
          v-for="h in hours"
          :key="h"
          class="font-mono text-mono-md text-light-on-surface-variant tabular-nums"
        >
          {{ h }}
        </span>
      </div>
      <div
        v-for="m in markers"
        :key="m.time + m.label"
        class="absolute top-1 flex items-center gap-gutter-xs -translate-x-1/2"
        :style="{ left: markerPct(m.time) + '%' }"
      >
        <span class="w-2 h-2 rounded-full bg-light-error" />
        <UiTypography variant="label-sm" tone="error">{{ m.label }}</UiTypography>
      </div>
    </div>
  </div>
</template>

<script setup>
import UiButton from './ui/UiButton.vue'
import UiTypography from './ui/UiTypography.vue'

// 回放时间轴（原型 06）：播放控制 + 倍速 + 小时刻度 + 事件标记。
// 时间戳使用等宽数字（tabular-nums），格式遵循设计系统的 MM-DD HH:mm:ss 约定。
const props = defineProps({
  hours: { type: Array, default: () => ['08:00', '12:00', '14:20', '16:00', '18:00'] },
  markers: { type: Array, default: () => [] }, // [{ time: '14:20', label }]
  progressPct: { type: Number, default: 0 },
  playing: { type: Boolean, default: false },
  rate: { type: String, default: '1.0x' },
  rates: { type: Array, default: () => ['1.0x', '2.0x', '4.0x'] },
  rangeStart: { type: String, default: '08:00' },
  rangeEnd: { type: String, default: '18:00' }
})
defineEmits(['seek', 'toggle', 'update:rate'])

const toMin = (t) => {
  const [h, m] = t.split(':').map(Number)
  return h * 60 + m
}

const markerPct = (t) => {
  const span = toMin(props.rangeEnd) - toMin(props.rangeStart)
  if (!span) return 0
  return Math.min(100, Math.max(0, ((toMin(t) - toMin(props.rangeStart)) / span) * 100))
}
</script>
