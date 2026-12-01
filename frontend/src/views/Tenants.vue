<template>
  <div class="page">
    <div class="page-head">
      <div><h1>租户管理</h1><p>开通新租户时会同时创建内置角色和首个租户管理员。</p></div>
      <el-button type="primary" @click="openOnboard">开通租户</el-button>
    </div>

    <section class="panel">
      <el-table v-loading="loading" :data="rows" empty-text="还没有租户">
        <el-table-column label="租户" min-width="200"><template #default="{ row }"><strong>{{ row.tenantName }}</strong><div class="muted small timecode">{{ row.tenantCode }}</div></template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><span class="status" :class="row.status === 1 ? 'ok' : 'off'">{{ row.status === 1 ? '正常' : '已停用' }}</span></template></el-table-column>
        <el-table-column label="到期时间" width="190"><template #default="{ row }">{{ row.expireTime ? fmtDateTime(row.expireTime) : '不限期' }}</template></el-table-column>
        <el-table-column label="创建时间" width="190"><template #default="{ row }">{{ fmtDateTime(row.createdAt) }}</template></el-table-column>
        <el-table-column label="" width="110">
          <template #default="{ row }">
            <el-button v-if="row.id !== auth.profile.tenantId" link :type="row.status === 1 ? 'danger' : 'primary'" @click="toggle(row)">{{ row.status === 1 ? '停用' : '启用' }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager"><el-pagination v-model:current-page="page" :page-size="size" :total="total" layout="total, prev, pager, next" @current-change="load" /></div>
    </section>

    <el-dialog v-model="open" title="开通租户" width="500px" @closed="formRef?.resetFields()">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="two">
          <el-form-item label="租户名称" prop="tenantName"><el-input v-model="form.tenantName" /></el-form-item>
          <el-form-item label="租户编码" prop="tenantCode"><el-input v-model="form.tenantCode" placeholder="小写字母、数字、连字符" /></el-form-item>
        </div>
        <div class="two">
          <el-form-item label="管理员用户名" prop="adminUsername"><el-input v-model="form.adminUsername" autocomplete="off" /></el-form-item>
          <el-form-item label="管理员初始密码" prop="adminPassword"><el-input v-model="form.adminPassword" type="password" show-password autocomplete="new-password" /></el-form-item>
        </div>
        <el-form-item label="到期时间（可选）"><el-date-picker v-model="form.expireTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="open = false">取消</el-button><el-button type="primary" :loading="busy" @click="submit">开通租户</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getTenants, onboardTenant, setTenantStatus } from '../api'
import { useAuth } from '../stores/auth'
import { fmtDateTime } from '../utils/format'

const auth = useAuth()
const rows = ref([]); const total = ref(0); const page = ref(1); const size = 20; const loading = ref(false)
async function load() {
  loading.value = true
  try { const r = await getTenants({ page: page.value, size }); rows.value = r.data?.records || []; total.value = r.data?.total || 0 } finally { loading.value = false }
}
const open = ref(false); const busy = ref(false); const formRef = ref()
const form = reactive({ tenantName: '', tenantCode: '', adminUsername: '', adminPassword: '', expireTime: null })
const rules = {
  tenantName: [{ required: true, message: '请填写租户名称', trigger: 'blur' }],
  tenantCode: [{ required: true, pattern: /^[a-z0-9][a-z0-9-]{2,31}$/, message: '3–32 位小写字母、数字或连字符', trigger: 'blur' }],
  adminUsername: [{ required: true, message: '请填写管理员用户名', trigger: 'blur' }],
  adminPassword: [{ required: true, validator: (r, v, cb) => (v && v.length >= 10 && /[A-Za-z]/.test(v) && /\d/.test(v) ? cb() : cb(new Error('至少 10 位，且同时包含字母和数字'))), trigger: 'blur' }]
}
function openOnboard() { Object.assign(form, { tenantName: '', tenantCode: '', adminUsername: '', adminPassword: '', expireTime: null }); open.value = true }
async function submit() {
  await formRef.value.validate(); busy.value = true
  try { await onboardTenant({ ...form, expireTime: form.expireTime || undefined }); ElMessage.success('租户已开通'); open.value = false; load() } finally { busy.value = false }
}
async function toggle(row) {
  const to = row.status === 1 ? 0 : 1
  if (to === 0) await ElMessageBox.confirm(`停用后「${row.tenantName}」的所有成员都将无法登录。`, '停用租户', { type: 'warning', confirmButtonText: '停用', cancelButtonText: '取消' })
  await setTenantStatus(row.id, to); ElMessage.success(to ? '租户已启用' : '租户已停用'); load()
}
onMounted(load)
</script>

<style scoped>
.small { font-size: var(--fs-xs); }
.pager { padding: 14px 18px; display: flex; justify-content: flex-end; }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
</style>
