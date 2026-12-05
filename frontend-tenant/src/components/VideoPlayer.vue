<template>
  <div class="flex flex-col gap-gutter-sm">
    <!-- 视频预览框：6px 圆角（rounded-sm） -->
    <div class="relative aspect-video bg-light-inverse-surface rounded-sm overflow-hidden flex items-center justify-center">
      <video v-if="src" :src="src" class="w-full h-full object-contain" controls playsinline />
      <div v-else class="flex flex-col items-center gap-gutter-sm text-light-inverse-on-surface opacity-70">
        <span class="material-symbols-outlined text-[48px]">play_circle</span>
        <span class="font-body text-body-md">{{ placeholderText }}</span>
      </div>
      <div class="absolute left-3 top-3 flex items-center gap-gutter-sm">
        <StatusPill status="online" :label="stateLabel" />
        <span
          v-if="spec"
          class="px-2 py-0.5 rounded bg-light-scrim/60 text-light-inverse-on-surface font-mono text-mono-md tabular-nums"
        >
          {{ spec }}
        </span>
      </div>
    </div>

    <div class="flex flex-wrap items-center justify-between gap-gutter-sm">
      <div class="flex items-center gap-gutter-xs">
        <button
          v-for="p in protocols"
          :key="p"
          type="button"
          :class="[
            'px-gutter-md py-gutter-sm rounded font-label text-label-lg transition-colors duration-state-change ease-state-change',
            modelValue === p
              ? 'bg-light-primary text-light-on-primary'
              : 'bg-light-surface-container-high text-light-on-surface'
          ]"
          @click="$emit('update:modelValue', p)"
        >
          {{ p }}
        </button>
      </div>
      <div class="flex items-center gap-gutter-sm">
        <UiButton variant="secondary" icon="photo_camera" @click="$emit('snapshot')">抓拍截图</UiButton>
        <UiButton variant="ghost" icon="history" @click="$emit('playback')">查看历史回放</UiButton>
      </div>
    </div>
  </div>
</template>

<script setup>
import UiButton from './ui/UiButton.vue'
import StatusPill from './StatusPill.vue'

// 播放器容器 + 协议切换 + 抓拍/回放操作（原型 05 / 06）。
// 真实播放器（WebRTC / FLV / HLS 播放库）不在本轮范围：
// src 为空时显示占位画面，不引入播放器依赖。
defineProps({
  src: { type: String, default: '' },
  protocols: { type: Array, default: () => ['WebRTC', 'FLV', 'HLS'] },
  modelValue: { type: String, default: 'WebRTC' },
  spec: { type: String, default: '' },
  stateLabel: { type: String, default: '推流中' },
  placeholderText: { type: String, default: '点击通道以加载实时画面' }
})
defineEmits(['update:modelValue', 'snapshot', 'playback'])
</script>
