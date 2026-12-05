<template>
  <div class="flex flex-col gap-gutter-lg">
    <PageHeader title="我的设备" :subtitle="`门店设备 (${total})`">
      <template #actions>
        <UiSearchbar v-model="keyword" placeholder="搜索设备名称或编号" />
        <UiButton icon="add" @click="dialogOpen = true">接入</UiButton>
      </template>
    </PageHeader>

    <FilterChips v-model="statusFilter" :options="statusOptions" />

    <DataTable
      :columns="columns"
      :data="filtered"
      :loading="loading"
      empty-icon="videocam_off"
      empty-text="没有匹配的设备通道"
      empty-hint="尝试清除搜索词或切换状态筛选"
      @row-click="(row) => router.push(`/live/${row.id}`)"
    >
      <template #channelName="{ row }">
        <div class="flex flex-col">
          <span class="font-title text-title-md text-light-on-surface">{{ row.channelName }}</span>
          <span class="font-mono text-mono-md text-light-on-surface-variant">{{ row.channelCode }}</span>
        </div>
      </template>
      <template #orgName="{ row }">{{ orgNameOf(row) }}</template>
      <template #status="{ row }">
        <StatusPill :status="statusOf(row)" :label="statusLabelOf(row)" />
      </template>
      <template #latency="{ row }">
        <span class="font-mono text-mono-md tabular-nums">
          {{ row.extra?.latencyMs != null ? `${row.extra.latencyMs}ms` : '—' }}
        </span>
      </template>
      <template #actions="{ row }">
        <div class="flex items-center gap-gutter-xs" @click.stop>
          <UiButton
            variant="ghost"
            icon="play_circle"
            icon-only
            aria-label="实时预览"
            @click="router.push(`/live/${row.id}`)"
          />
          <UiButton
            variant="ghost"
            icon="history"
            icon-only
            aria-label="查看回放"
            @click="router.push({ path: '/playback', query: { channelId: row.id } })"
          />
        </div>
      </template>
    </DataTable>

    <el-dialog v-model="dialogOpen" title="接入摄像机" width="480px">
      <div class="flex flex-col gap-gutter-md">
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">通道名称</span>
          <el-input v-model="newDevice.channelName" placeholder="例如 西湖旗舰店 · 收银台 02" />
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">通道编号</span>
          <el-input v-model="newDevice.channelCode" placeholder="例如 CAM-HZ01-03" />
        </label>
        <UiTypography variant="label-sm" tone="outline">
          新通道需在设备侧完成 GB28181 注册后才会出现在列表中。
        </UiTypography>
      </div>
      <template #footer>
        <UiButton variant="ghost" @click="dialogOpen = false">取消</UiButton>
        <UiButton :loading="creating" @click="create">接入摄像机</UiButton>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageHeader from '../components/PageHeader.vue'
import FilterChips from '../components/FilterChips.vue'
import DataTable from '../components/DataTable.vue'
import StatusPill from '../components/StatusPill.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiSearchbar from '../components/ui/UiSearchbar.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import { getChannelList, getOrgList, addDevice } from '../api'

// 我的设备。无对应桌面原型：参照 docs/design/prototypes/mobile/02-device-list.html
// 的筛选胶囊 + 状态行，改写为桌面表格。

const router = useRouter()
const loading = ref(true)
const keyword = ref('')
const statusFilter = ref('all')
const channels = ref([])
const orgs = ref([])
const dialogOpen = ref(false)
const creating = ref(false)
const newDevice = reactive({ channelName: '', channelCode: '' })

const columns = [
  { prop: 'channelName', label: '通道名称' },
  { prop: 'orgName', label: '所属门店', width: 160 },
  { prop: 'status', label: '状态', width: 120 },
  { prop: 'latency', label: '延迟', width: 100, align: 'right' },
  { prop: 'actions', label: '操作', width: 110, align: 'right' }
]

const total = computed(() => channels.value.length)

const statusOf = (row) => {
  if (row.status !== 1) return 'offline'
  return (row.extra?.latencyMs ?? 0) > 100 ? 'warning' : 'online'
}

const statusLabelOf = (row) => ({ online: '在线', warning: '高延迟', offline: '离线' }[statusOf(row)])

const orgNameOf = (row) => orgs.value.find((o) => o.id === row.extra?.orgId)?.orgName || '—'

const statusOptions = computed(() => [
  { label: '全部', value: 'all', count: channels.value.length },
  { label: '在线', value: 'online', count: channels.value.filter((c) => statusOf(c) === 'online').length },
  { label: '异常', value: 'abnormal', count: channels.value.filter((c) => statusOf(c) !== 'online').length }
])

const filtered = computed(() => channels.value.filter((c) => {
  if (statusFilter.value === 'online' && statusOf(c) !== 'online') return false
  if (statusFilter.value === 'abnormal' && statusOf(c) === 'online') return false
  if (keyword.value) {
    const k = keyword.value.toLowerCase()
    if (!c.channelName.toLowerCase().includes(k) && !c.channelCode.toLowerCase().includes(k)) return false
  }
  return true
}))

async function load() {
  loading.value = true
  try {
    const [c, o] = await Promise.all([getChannelList({ page: 1, size: 100 }), getOrgList()])
    channels.value = c.data?.records || []
    orgs.value = o.data || []
  } catch (e) {
    ElMessage.error(e?.msg || '加载失败')
  } finally {
    loading.value = false
  }
}

async function create() {
  if (!newDevice.channelName || !newDevice.channelCode) {
    ElMessage.warning('请填写通道名称与编号')
    return
  }
  creating.value = true
  try {
    await addDevice({ channelName: newDevice.channelName, channelCode: newDevice.channelCode })
    ElMessage.success('已提交接入请求')
    dialogOpen.value = false
    newDevice.channelName = ''
    newDevice.channelCode = ''
    await load()
  } catch (e) {
    ElMessage.error(e?.msg || '接入失败')
  } finally {
    creating.value = false
  }
}

onMounted(load)
</script>
