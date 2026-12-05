<template>
  <div class="flex flex-col gap-gutter-lg">
    <div class="flex items-center gap-gutter-sm">
      <UiButton variant="ghost" icon="arrow_back" @click="router.push('/home')">返回</UiButton>
      <div class="flex flex-col">
        <UiTypography variant="headline-md" as="h2">{{ channel?.channelName || '通道' }}</UiTypography>
        <UiTypography variant="mono-md" tone="on-surface-variant">
          {{ channel?.extra?.gb28181Id || '—' }} · 延迟 {{ channel?.extra?.latencyMs ?? '—' }}ms
        </UiTypography>
      </div>
    </div>

    <div class="grid grid-cols-1 xl:grid-cols-[1fr_320px] gap-gutter-lg">
      <div class="flex flex-col gap-gutter-lg">
        <VideoPlayer
          v-model="protocol"
          :src="playUrl"
          :spec="spec"
          state-label="推流中"
          :placeholder-text="channel ? '正在加载实时画面…' : '未找到该通道'"
          @snapshot="onSnapshot"
          @playback="router.push({ path: '/playback', query: { channelId } })"
        />

        <UiCard class="flex flex-col gap-gutter-md">
          <div class="flex items-center justify-between">
            <UiTypography variant="title-md">云台方向与变焦 (PTZ)</UiTypography>
            <UiTypography variant="label-sm" tone="outline">GB28181 直控</UiTypography>
          </div>
          <div class="grid grid-cols-3 gap-gutter-xs w-40 mx-auto">
            <span />
            <UiButton variant="secondary" icon="keyboard_arrow_up" icon-only aria-label="云台上" @click="ptz('up')" />
            <span />
            <UiButton variant="secondary" icon="keyboard_arrow_left" icon-only aria-label="云台左" @click="ptz('left')" />
            <UiButton variant="primary" icon="my_location" icon-only aria-label="回中" @click="ptz('home')" />
            <UiButton variant="secondary" icon="keyboard_arrow_right" icon-only aria-label="云台右" @click="ptz('right')" />
            <span />
            <UiButton variant="secondary" icon="keyboard_arrow_down" icon-only aria-label="云台下" @click="ptz('down')" />
            <span />
          </div>
          <FilterChips v-model="preset" :options="presetOptions" />
        </UiCard>
      </div>

      <UiCard class="flex flex-col gap-gutter-md self-start">
        <UiTypography variant="title-md">通道诊断信息</UiTypography>
        <dl class="flex flex-col gap-gutter-sm">
          <div v-for="d in diagnostics" :key="d.label" class="flex flex-col gap-gutter-xs">
            <dt class="font-label text-label-sm text-light-on-surface-variant">{{ d.label }}</dt>
            <dd class="font-body text-body-md text-light-on-surface">{{ d.value }}</dd>
          </div>
        </dl>
        <UiButton variant="ghost" icon="restart_alt" :loading="resetting" @click="resetStream">重置通道拉流</UiButton>
      </UiCard>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import VideoPlayer from '../components/VideoPlayer.vue'
import FilterChips from '../components/FilterChips.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import { getChannelList, getPlayByChannel, ptzControl } from '../api'

// 单路高清预览与云台控制（原型 05）。
// 云台 PTZ 后端暂无接口：mock 模式可演示，real 模式下提示「后端接口未提供」。

const route = useRoute()
const router = useRouter()
const channelId = computed(() => route.params.channelId)
const channel = ref(null)
const playUrl = ref('')
const protocol = ref('WebRTC')
const preset = ref('全景')
const resetting = ref(false)

const presetOptions = [
  { label: '收银全景', value: '全景' },
  { label: 'POS 机特写', value: 'POS' },
  { label: '门口通道', value: '门口' }
]

const spec = computed(() => {
  const e = channel.value?.extra
  return e ? `${e.resolution} · ${e.codec} · 25fps · ${e.bitrateMbps} Mbps` : ''
})

const diagnostics = computed(() => {
  const e = channel.value?.extra || {}
  return [
    { label: '设备型号', value: e.model || '—' },
    { label: '接入节点', value: e.node || '—' },
    { label: '最近心跳', value: e.packetLossPct != null ? `丢包 ${e.packetLossPct}%` : '—' },
    { label: '播放协议', value: protocol.value }
  ]
})

async function load() {
  try {
    const res = await getChannelList({ page: 1, size: 100 })
    const all = res.data?.records || []
    channel.value = all.find((c) => String(c.id) === String(channelId.value)) || null
    if (!channel.value) return
    const play = await getPlayByChannel(channel.value.id)
    playUrl.value = (play.data || {})[protocol.value.toLowerCase()] || ''
  } catch (e) {
    ElMessage.error(e?.msg || '加载失败')
  }
}

async function ptz(direction) {
  try {
    await ptzControl(direction)
    ElMessage.success(`已执行云台指令：${direction}`)
  } catch (e) {
    ElMessage.warning(e?.msg || '云台控制不可用')
  }
}

function onSnapshot() {
  ElMessage.success('已抓拍当前画面')
}

async function resetStream() {
  resetting.value = true
  await load()
  resetting.value = false
  ElMessage.success('已重置通道拉流')
}

watch(protocol, async (p) => {
  if (!channel.value) return
  try {
    const play = await getPlayByChannel(channel.value.id)
    playUrl.value = (play.data || {})[p.toLowerCase()] || ''
  } catch {
    playUrl.value = ''
  }
})

onMounted(load)
</script>
