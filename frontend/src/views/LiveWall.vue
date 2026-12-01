<template>
  <div class="live">
    <aside class="picker">
      <div class="picker-head">
        <el-input v-model="keyword" placeholder="搜索通道" clearable :prefix-icon="Search" />
      </div>
      <ul v-if="filtered.length" class="chs">
        <li v-for="c in filtered" :key="c.id">
          <button :class="{ on: tiles.includes(c.id) }" @click="assign(c)">
            <span class="status" :class="c.status === 1 ? 'ok' : 'off'">{{ c.channelName || c.channelCode }}</span>
            <small class="muted">{{ deviceName(c.deviceId) }}</small>
          </button>
        </li>
      </ul>
      <div v-else class="empty"><strong>没有可用通道</strong>先在设备管理里添加设备和通道。</div>
    </aside>

    <section class="wall">
      <div class="wall-bar">
        <el-radio-group v-model="layout" size="small" @change="onLayout">
          <el-radio-button :value="1">1 画面</el-radio-button>
          <el-radio-button :value="4">4 画面</el-radio-button>
          <el-radio-button :value="9">9 画面</el-radio-button>
        </el-radio-group>
        <span class="muted tip">点击画面选中，再从左侧选择通道即可替换。</span>
        <el-button size="small" :disabled="!tiles.some(Boolean)" @click="clearAll">清空</el-button>
      </div>
      <div class="grid" :style="{ gridTemplateColumns: `repeat(${cols}, 1fr)` }">
        <LiveTile
          v-for="(id, i) in tiles" :key="i + ':' + (id || 'x')"
          :channel="byId[id]" :selected="selected === i"
          @select="selected = i" @remove="tiles[i] = null"
        />
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import LiveTile from '../components/LiveTile.vue'
import { getChannels, getDevices } from '../api'

const channels = ref([])
const devices = ref({})
const keyword = ref('')
const layout = ref(4)
const tiles = ref(Array(4).fill(null))
const selected = ref(0)

const cols = computed(() => Math.sqrt(layout.value))
const byId = computed(() => Object.fromEntries(channels.value.map((c) => [c.id, c])))
const filtered = computed(() => channels.value.filter((c) => !keyword.value || (c.channelName || c.channelCode || '').includes(keyword.value)))
const deviceName = (id) => devices.value[id] || '未知设备'

function onLayout(n) {
  const next = Array(n).fill(null)
  tiles.value.slice(0, n).forEach((v, i) => (next[i] = v))
  tiles.value = next
  if (selected.value >= n) selected.value = 0
}
function assign(c) {
  if (tiles.value.includes(c.id)) return
  let idx = tiles.value[selected.value] == null ? selected.value : tiles.value.findIndex((v) => v == null)
  if (idx < 0) idx = selected.value
  tiles.value[idx] = c.id
  const nextEmpty = tiles.value.findIndex((v) => v == null)
  if (nextEmpty >= 0) selected.value = nextEmpty
}
function clearAll() { tiles.value = Array(layout.value).fill(null) }

onMounted(async () => {
  const [c, d] = await Promise.all([getChannels({ page: 1, size: 200 }), getDevices({ page: 1, size: 200 })])
  channels.value = c.data?.records || []
  devices.value = Object.fromEntries((d.data?.records || []).map((x) => [x.id, x.deviceName]))
  // 默认把前几个在线通道放进画面，进入页面就能看到内容
  channels.value.filter((x) => x.status === 1).slice(0, layout.value).forEach((x, i) => (tiles.value[i] = x.id))
})
</script>

<style scoped>
.live { display: flex; height: calc(100vh - 56px); background: var(--ink); }
.picker { width: 248px; flex: none; border-right: 1px solid var(--ink-line); display: flex; flex-direction: column; background: var(--ink-2); }
.picker-head { padding: 14px; }
.chs { list-style: none; margin: 0; padding: 0 8px 12px; overflow-y: auto; flex: 1; }
.chs button { width: 100%; text-align: left; border: 0; background: none; color: #c8d3dd; padding: 8px 10px; border-radius: var(--r-sm); cursor: pointer; display: flex; flex-direction: column; gap: 2px; }
.chs button:hover { background: var(--ink-line); }
.chs button.on { background: rgba(63, 184, 194, .16); }
.chs .status { color: inherit; }
.chs .status.ok::before { background: #4cc38a; }
.chs .status.off::before { box-shadow: inset 0 0 0 2px #6f8396; }
.chs small { padding-left: 14px; color: #7d90a2; }
.empty { color: #8fa1b2; }
.empty strong { color: #dbe5ee; }
.wall { flex: 1; min-width: 0; padding: 14px 16px; display: flex; flex-direction: column; gap: 12px; overflow-y: auto; }
.wall-bar { display: flex; align-items: center; gap: 14px; }
.tip { font-size: var(--fs-sm); flex: 1; color: #8fa1b2; }
.grid { display: grid; gap: 6px; align-content: start; }
@media (max-width: 860px) { .live { flex-direction: column; height: auto; } .picker { width: 100%; max-height: 220px; } }
</style>
