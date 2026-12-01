<template>
  <div class="page">
    <div class="page-head">
      <div><h1>设备管理</h1><p>添加摄像头或录像机，并为它配置可播放的通道。</p></div>
      <el-button v-if="auth.canOperate" type="primary" @click="openForm()">添加设备</el-button>
    </div>

    <section class="panel">
      <el-table v-loading="loading" :data="rows" empty-text="还没有设备">
        <el-table-column label="设备" min-width="200">
          <template #default="{ row }"><strong>{{ row.deviceName }}</strong><div class="muted code">{{ row.deviceCode }}</div></template>
        </el-table-column>
        <el-table-column prop="protocol" label="协议" width="110" />
        <el-table-column label="地址" min-width="160"><template #default="{ row }"><span class="timecode">{{ row.ip }}{{ row.port ? ':' + row.port : '' }}</span></template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><span class="status" :class="row.status === 1 ? 'ok' : 'off'">{{ row.status === 1 ? '在线' : '离线' }}</span></template></el-table-column>
        <el-table-column label="最近在线" width="180"><template #default="{ row }">{{ fmtDateTime(row.lastOnlineAt) }}</template></el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openChannels(row)">通道</el-button>
            <template v-if="auth.canOperate">
              <el-button link type="primary" @click="openForm(row)">编辑</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager"><el-pagination v-model:current-page="page" :page-size="size" :total="total" layout="total, prev, pager, next" @current-change="load" /></div>
    </section>

    <el-dialog v-model="formOpen" :title="form.id ? '编辑设备' : '添加设备'" width="520px" @closed="formRef?.resetFields()">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="two">
          <el-form-item label="设备名称" prop="deviceName"><el-input v-model="form.deviceName" /></el-form-item>
          <el-form-item label="设备编号" prop="deviceCode"><el-input v-model="form.deviceCode" :disabled="!!form.id" placeholder="唯一，如 cam-lobby-01" /></el-form-item>
        </div>
        <div class="two">
          <el-form-item label="接入协议" prop="protocol"><el-select v-model="form.protocol"><el-option v-for="p in ['RTSP','ONVIF','GB28181']" :key="p" :label="p" :value="p" /></el-select></el-form-item>
          <el-form-item label="IP 地址" prop="ip"><el-input v-model="form.ip" /></el-form-item>
        </div>
        <div class="two">
          <el-form-item label="端口" prop="port"><el-input-number v-model="form.port" :min="1" :max="65535" controls-position="right" style="width:100%" /></el-form-item>
          <el-form-item label="登录用户名"><el-input v-model="form.username" autocomplete="off" /></el-form-item>
        </div>
        <el-form-item label="登录密码"><el-input v-model="form.password" type="password" show-password autocomplete="new-password" :placeholder="form.id ? '不修改请留空' : ''" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="formOpen = false">取消</el-button><el-button type="primary" :loading="busy" @click="save">{{ form.id ? '保存修改' : '添加设备' }}</el-button></template>
    </el-dialog>

    <el-drawer v-model="chOpen" :title="(curDevice?.deviceName || '') + ' 的通道'" size="520px">
      <div v-if="auth.canOperate" class="ch-add">
        <el-input v-model="chForm.channelName" placeholder="通道名称" />
        <el-input v-model="chForm.channelCode" placeholder="通道编号" />
        <el-input v-model="chForm.streamUrl" placeholder="取流地址，如 rtsp://…" class="wide" />
        <el-button type="primary" :loading="chBusy" @click="addCh">添加通道</el-button>
      </div>
      <el-table :data="chRows" empty-text="这台设备还没有通道">
        <el-table-column prop="channelName" label="名称" />
        <el-table-column prop="channelCode" label="编号" width="100" />
        <el-table-column label="状态" width="80"><template #default="{ row }"><span class="status" :class="row.status === 1 ? 'ok' : 'off'">{{ row.status === 1 ? '在线' : '离线' }}</span></template></el-table-column>
        <el-table-column v-if="auth.canOperate" label="" width="70"><template #default="{ row }"><el-button link type="danger" @click="removeCh(row)">删除</el-button></template></el-table-column>
      </el-table>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { addChannel, addDevice, deleteChannel, deleteDevice, getChannelsByDevice, getDevices, updateDevice } from '../api'
import { useAuth } from '../stores/auth'
import { fmtDateTime } from '../utils/format'

const auth = useAuth()
const rows = ref([]); const total = ref(0); const page = ref(1); const size = 20; const loading = ref(false)

async function load() {
  loading.value = true
  try { const r = await getDevices({ page: page.value, size }); rows.value = r.data?.records || []; total.value = r.data?.total || 0 } finally { loading.value = false }
}

const formOpen = ref(false); const busy = ref(false); const formRef = ref()
const blank = () => ({ id: null, deviceName: '', deviceCode: '', protocol: 'RTSP', ip: '', port: 554, username: '', password: '' })
const form = reactive(blank())
const rules = {
  deviceName: [{ required: true, message: '请填写设备名称', trigger: 'blur' }],
  deviceCode: [{ required: true, message: '请填写设备编号', trigger: 'blur' }],
  ip: [{ required: true, message: '请填写 IP 地址', trigger: 'blur' }]
}
function openForm(row) { Object.assign(form, blank(), row ? { ...row, password: '' } : {}); formOpen.value = true }
async function save() {
  await formRef.value.validate()
  busy.value = true
  try {
    const body = { ...form }; if (!body.password) delete body.password
    form.id ? await updateDevice(form.id, body) : await addDevice(body)
    ElMessage.success(form.id ? '设备已更新' : '设备已添加')
    formOpen.value = false; load()
  } finally { busy.value = false }
}
async function remove(row) {
  await ElMessageBox.confirm(`删除「${row.deviceName}」后，它的所有通道也会一并删除，已有录像不受影响。`, '删除设备', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
  await deleteDevice(row.id); ElMessage.success('设备已删除'); load()
}

const chOpen = ref(false); const curDevice = ref(null); const chRows = ref([]); const chBusy = ref(false)
const chForm = reactive({ channelName: '', channelCode: '', streamUrl: '' })
async function openChannels(row) { curDevice.value = row; chOpen.value = true; await loadCh() }
async function loadCh() { chRows.value = (await getChannelsByDevice(curDevice.value.id)).data || [] }
async function addCh() {
  if (!chForm.channelName || !chForm.channelCode) { ElMessage.warning('请填写通道名称和编号'); return }
  chBusy.value = true
  try { await addChannel({ ...chForm, deviceId: curDevice.value.id }); Object.assign(chForm, { channelName: '', channelCode: '', streamUrl: '' }); ElMessage.success('通道已添加'); loadCh() } finally { chBusy.value = false }
}
async function removeCh(row) {
  await ElMessageBox.confirm(`删除通道「${row.channelName}」？`, '删除通道', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
  await deleteChannel(row.id); loadCh()
}
onMounted(load)
</script>

<style scoped>
.code { font-size: var(--fs-xs); }
.pager { padding: 14px 18px; display: flex; justify-content: flex-end; }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.ch-add { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-bottom: 18px; }
.ch-add .wide { grid-column: 1 / -1; }
.ch-add .el-button { grid-column: 1 / -1; }
</style>
