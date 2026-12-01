<template>
  <div class="tl">
    <div ref="track" class="track" role="slider" tabindex="0" aria-label="录像时间轴" :aria-valuetext="valueText"
         @click="onClick" @keydown.left.prevent="step(-1)" @keydown.right.prevent="step(1)">
      <div v-for="s in segs" :key="s.id" class="seg" :class="{ on: s.id === activeId }" :style="s.style" :title="s.title" />
      <div v-for="(m, i) in marks" :key="i" class="mark" :style="{ left: m.left }" :title="m.title" />
      <div v-if="playhead != null" class="head" :style="{ left: playhead + '%' }" />
    </div>
    <div class="ticks" aria-hidden="true">
      <span v-for="h in 9" :key="h" class="timecode" :style="{ left: ((h - 1) * 12.5) + '%' }">{{ String((h - 1) * 3).padStart(2, '0') }}:00</span>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { fmtTime } from '../utils/format'

const props = defineProps({
  day: { type: Date, required: true },            // 当天 00:00
  segments: { type: Array, default: () => [] },   // [{id,start:Date,end:Date}]
  alarms: { type: Array, default: () => [] },     // [{time:Date,label}]
  activeId: [Number, String],
  at: Date                                        // 当前播放时刻
})
const emit = defineEmits(['select'])
const track = ref()
const DAY = 86400000

const pct = (d) => Math.min(100, Math.max(0, ((d.getTime() - props.day.getTime()) / DAY) * 100))
const segs = computed(() => props.segments.map((s) => ({
  id: s.id,
  style: { left: pct(s.start) + '%', width: Math.max(0.35, pct(s.end) - pct(s.start)) + '%' },
  title: `${fmtTime(s.start)} – ${fmtTime(s.end)}`
})))
const marks = computed(() => props.alarms.map((a) => ({ left: pct(a.time) + '%', title: `${fmtTime(a.time)} ${a.label}` })))
const playhead = computed(() => (props.at ? pct(props.at) : null))
const valueText = computed(() => (props.at ? fmtTime(props.at) : '未选择'))

function timeAt(clientX) {
  const r = track.value.getBoundingClientRect()
  return new Date(props.day.getTime() + ((clientX - r.left) / r.width) * DAY)
}
function onClick(e) { pick(timeAt(e.clientX)) }
// 点击落在空白处时，吸附到最近的一段录像，避免"点了没反应"
function pick(t) {
  if (!props.segments.length) return
  const hit = props.segments.find((s) => t >= s.start && t <= s.end)
  if (hit) return emit('select', { segment: hit, at: t })
  const nearest = [...props.segments].sort((a, b) => Math.abs(a.start - t) - Math.abs(b.start - t))[0]
  emit('select', { segment: nearest, at: nearest.start })
}
function step(dir) {
  const base = props.at ? props.at.getTime() : props.day.getTime()
  pick(new Date(base + dir * 60000 * 10))
}
</script>

<style scoped>
.tl { padding: 4px 0 22px; }
.track { position: relative; height: 44px; background: #e6ecf0; border-radius: var(--r-sm); cursor: pointer; overflow: hidden;
  background-image: repeating-linear-gradient(90deg, transparent 0, transparent calc(12.5% - 1px), #c9d3db calc(12.5% - 1px), #c9d3db 12.5%); }
.seg { position: absolute; top: 8px; bottom: 8px; background: var(--lens); border-radius: 2px; opacity: .85; }
.seg.on { background: var(--lens-strong); opacity: 1; box-shadow: 0 0 0 2px #fff, 0 0 0 3px var(--lens-strong); }
.mark { position: absolute; top: 0; width: 3px; height: 9px; background: var(--tally); transform: translateX(-1px); }
.head { position: absolute; top: 0; bottom: 0; width: 2px; background: var(--ink); }
.ticks { position: relative; height: 16px; margin-top: 4px; }
.ticks span { position: absolute; transform: translateX(-50%); font-size: 11px; color: var(--text-3); }
.ticks span:first-child { transform: none; } .ticks span:last-child { transform: translateX(-100%); }
</style>
