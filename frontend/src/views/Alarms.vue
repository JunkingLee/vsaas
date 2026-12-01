<template>
  <div class="page">
    <div class="page-head"><div><h1>告警中心</h1><p>新告警会实时出现在列表顶部，处理完成后标记为已处理。</p></div></div>

    <div class="toolbar">
      <el-radio-group v-model="status" @change="reset">
        <el-radio-button :value="''">全部</el-radio-button>
        <el-radio-button :value="0">待处理</el-radio-button>
        <el-radio-button :value="1">已处理</el-radio-button>
      </el-radio-group>
    </div>

    <section class="panel">
      <el-table v-loading="loading" :data="rows" empty-text="没有符合条件的告警">
        <el-table-column label="时间" width="190"><template #default="{ row }"><span class="timecode">{{ fmtDateTime(row.alarmTime) }}</span></template></el-table-column>
        <el-table-column label="类型" width="130"><template #default="{ row }"><span class="type" :class="{ done: row.status === 1 }">{{ alarmLabel(row.alarmType) }}</span></template></el-table-column>
        <el-table-column prop="alarmContent" label="详情" min-width="260" />
        <el-table-column label="通道" width="90"><template #default="{ row }">{{ row.channelId || '—' }}</template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><span class="status" :class="row.status === 1 ? 'ok' : 'bad'">{{ row.status === 1 ? '已处理' : '待处理' }}</span></template></el-table-column>
        <el-table-column v-if="auth.canOperate" label="" width="120">
          <template #default="{ row }"><el-button v-if="row.status !== 1" size="small" @click="done(row)">标记已处理</el-button></template>
        </el-table-column>
      </el-table>
      <div class="pager"><el-pagination v-model:current-page="page" :page-size="size" :total="total" layout="total, prev, pager, next" @current-change="load" /></div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getAlarms, handleAlarm } from '../api'
import { useAuth } from '../stores/auth'
import { useAlerts } from '../stores/alerts'
import { alarmLabel, fmtDateTime } from '../utils/format'

const auth = useAuth(); const alerts = useAlerts()
const rows = ref([]); const total = ref(0); const page = ref(1); const size = 20; const loading = ref(false)
const status = ref('')

async function load() {
  loading.value = true
  try {
    const r = await getAlarms({ page: page.value, size, status: status.value === '' ? undefined : status.value })
    rows.value = r.data?.records || []; total.value = r.data?.total || 0
  } finally { loading.value = false }
}
function reset() { page.value = 1; load() }
async function done(row) { await handleAlarm(row.id); ElMessage.success('已标记为已处理'); alerts.refreshCount(); load() }
onMounted(load)
watch(() => alerts.lastEvent, () => { if (page.value === 1) load() })
</script>

<style scoped>
.type { font-weight: 600; color: var(--tally); }
.type.done { color: var(--text-3); font-weight: 500; }
.pager { padding: 14px 18px; display: flex; justify-content: flex-end; }
</style>
