<template>
  <div class="tile" :class="{ selected, empty: !channel, 'live-on': state === 'playing' }" tabindex="0" :aria-label="channel ? channel.channelName : '空画面'" @click="$emit('select')" @keydown.enter="$emit('select')">
    <template v-if="channel">
      <video ref="video" muted autoplay playsinline />
      <div class="top">
        <span class="name">{{ channel.channelName || channel.channelCode }}</span>
        <span v-if="state === 'playing'" class="rec"><i /> 直播</span>
      </div>
      <div v-if="state !== 'playing'" class="overlay">
        <template v-if="state === 'connecting'">正在连接…</template>
        <template v-else>
          <span>{{ message }}</span>
          <el-button size="small" @click.stop="start">重试</el-button>
        </template>
      </div>
      <div class="bottom">
        <span class="timecode">{{ tc }}</span>
        <span class="actions">
          <button title="全屏" aria-label="全屏" @click.stop="fullscreen"><el-icon><FullScreen /></el-icon></button>
          <button title="移除" aria-label="移除该画面" @click.stop="$emit('remove')"><el-icon><Close /></el-icon></button>
        </span>
      </div>
    </template>
    <div v-else class="hint">从左侧选择一个通道</div>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import mpegts from 'mpegts.js'
import { Close, FullScreen } from '@element-plus/icons-vue'
import { getPlayUrls } from '../api'
import { fmtTime } from '../utils/format'

const props = defineProps({ channel: Object, selected: Boolean })
defineEmits(['select', 'remove'])

const video = ref()
const state = ref('idle') // idle | connecting | playing | error
const message = ref('')
const tc = ref(fmtTime(new Date()))
let player = null
let clock = null
let retried = false

async function start() {
  stop()
  if (!props.channel) return
  state.value = 'connecting'
  try {
    const res = await getPlayUrls(props.channel.id)
    const url = res.data?.flv
    if (!url) throw new Error('该通道暂无可用的直播地址')
    if (!mpegts.isSupported()) throw new Error('当前浏览器不支持直播播放')
    await nextTick()
    player = mpegts.createPlayer({ type: 'flv', isLive: true, url }, { enableWorker: false, liveBufferLatencyChasing: true })
    player.attachMediaElement(video.value)
    player.on(mpegts.Events.ERROR, onError)
    player.load()
    await player.play()
    state.value = 'playing'
    retried = false
  } catch (e) {
    state.value = 'error'
    message.value = e.message || '连接失败'
  }
}

// 播放令牌过期或网络抖动：自动换新令牌重连一次，仍失败再提示
function onError() {
  if (!retried) { retried = true; start(); return }
  state.value = 'error'
  message.value = '直播中断，设备可能离线'
}

function stop() {
  if (player) {
    try { player.pause(); player.unload(); player.detachMediaElement(); player.destroy() } catch (e) { /* 已销毁 */ }
    player = null
  }
  state.value = 'idle'
}

function fullscreen() { video.value?.requestFullscreen?.() }

watch(() => props.channel?.id, () => { retried = false; start() })
onMounted(() => { clock = setInterval(() => (tc.value = fmtTime(new Date())), 1000); start() })
onBeforeUnmount(() => { clearInterval(clock); stop() })
</script>

<style scoped>
.tile { position: relative; aspect-ratio: 16 / 9; background: #0f1820; border-radius: 3px; overflow: hidden; outline: 1px solid var(--ink-line); cursor: pointer; color: #dbe5ee; }
.tile.live-on { outline: 1px solid var(--tally); }
.tile.selected { outline: 2px solid #3fb8c2; outline-offset: 0; }
video { width: 100%; height: 100%; object-fit: contain; background: #000; display: block; }
.top, .bottom { position: absolute; left: 0; right: 0; display: flex; justify-content: space-between; align-items: center; padding: 6px 10px; font-size: var(--fs-xs); background: linear-gradient(rgba(0,0,0,.6), transparent); }
.top { top: 0; }
.bottom { bottom: 0; background: linear-gradient(transparent, rgba(0,0,0,.65)); }
.name { font-weight: 600; text-shadow: 0 1px 2px #000; }
.rec { display: inline-flex; gap: 6px; align-items: center; color: #fff; }
.rec i { width: 8px; height: 8px; border-radius: 50%; background: var(--tally); animation: blink 1.6s steps(2, jump-none) infinite; }
@keyframes blink { 50% { opacity: .25; } }
.actions { display: flex; gap: 4px; opacity: 0; transition: opacity .15s; }
.tile:hover .actions, .tile:focus-within .actions { opacity: 1; }
.actions button { border: 0; background: rgba(255,255,255,.14); color: #fff; width: 24px; height: 24px; border-radius: 3px; cursor: pointer; display: grid; place-items: center; }
.actions button:hover { background: rgba(255,255,255,.28); }
.overlay { position: absolute; inset: 0; display: flex; flex-direction: column; gap: 10px; align-items: center; justify-content: center; font-size: var(--fs-sm); color: #aebccb; background: rgba(15,24,32,.82); text-align: center; padding: 12px; }
.hint { position: absolute; inset: 0; display: grid; place-items: center; color: #62788c; font-size: var(--fs-sm); }
.tile.empty { outline-style: dashed; }
</style>
