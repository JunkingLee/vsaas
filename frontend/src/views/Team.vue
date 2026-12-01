<template>
  <div class="page">
    <div class="page-head">
      <div><h1>成员管理</h1><p>租户管理员可管理设备和成员；操作员可管理设备和处理告警；只读用户只能查看。</p></div>
      <el-button type="primary" @click="openCreate">添加成员</el-button>
    </div>

    <section class="panel">
      <el-table v-loading="loading" :data="rows" empty-text="还没有成员">
        <el-table-column label="成员" min-width="180"><template #default="{ row }"><strong>{{ row.realName || row.username }}</strong><div class="muted small">{{ row.username }}</div></template></el-table-column>
        <el-table-column prop="phone" label="手机" width="140" />
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column label="状态" width="100"><template #default="{ row }"><span class="status" :class="row.status === 1 ? 'ok' : 'off'">{{ row.status === 1 ? '正常' : '已禁用' }}</span></template></el-table-column>
        <el-table-column label="操作" width="280">
          <template #default="{ row }">
            <el-button link type="primary" @click="openRoles(row)">角色</el-button>
            <el-button link type="primary" @click="openReset(row)">重置密码</el-button>
            <el-button v-if="row.id !== auth.profile.userId" link :type="row.status === 1 ? 'danger' : 'primary'" @click="toggle(row)">{{ row.status === 1 ? '禁用' : '启用' }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager"><el-pagination v-model:current-page="page" :page-size="size" :total="total" layout="total, prev, pager, next" @current-change="load" /></div>
    </section>

    <el-dialog v-model="createOpen" title="添加成员" width="480px" @closed="createRef?.resetFields()">
      <el-form ref="createRef" :model="form" :rules="rules" label-position="top">
        <div class="two">
          <el-form-item label="用户名" prop="username"><el-input v-model="form.username" autocomplete="off" /></el-form-item>
          <el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item>
        </div>
        <el-form-item label="初始密码" prop="password"><el-input v-model="form.password" type="password" show-password autocomplete="new-password" /></el-form-item>
        <el-form-item label="角色"><el-select v-model="form.roleIds" multiple placeholder="选择角色" style="width:100%"><el-option v-for="r in roles" :key="r.id" :label="r.roleName" :value="r.id" /></el-select></el-form-item>
        <div class="two">
          <el-form-item label="手机"><el-input v-model="form.phone" /></el-form-item>
          <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
        </div>
      </el-form>
      <template #footer><el-button @click="createOpen = false">取消</el-button><el-button type="primary" :loading="busy" @click="create">添加成员</el-button></template>
    </el-dialog>

    <el-dialog v-model="rolesOpen" :title="'设置角色：' + (target?.username || '')" width="420px">
      <el-select v-model="roleSel" multiple placeholder="选择角色" style="width:100%"><el-option v-for="r in roles" :key="r.id" :label="r.roleName" :value="r.id" /></el-select>
      <template #footer><el-button @click="rolesOpen = false">取消</el-button><el-button type="primary" :loading="busy" @click="saveRoles">保存角色</el-button></template>
    </el-dialog>

    <el-dialog v-model="resetOpen" :title="'重置密码：' + (target?.username || '')" width="420px" @closed="newPwd = ''">
      <el-input v-model="newPwd" type="password" show-password autocomplete="new-password" placeholder="新密码，至少 10 位且含字母和数字" />
      <template #footer><el-button @click="resetOpen = false">取消</el-button><el-button type="primary" :loading="busy" :disabled="newPwd.length < 10" @click="doReset">重置密码</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createUser, getRoles, getUserRoles, getUsers, resetUserPassword, setUserRoles, setUserStatus } from '../api'
import { useAuth } from '../stores/auth'

const auth = useAuth()
const rows = ref([]); const total = ref(0); const page = ref(1); const size = 20; const loading = ref(false); const busy = ref(false)
const roles = ref([])
async function load() {
  loading.value = true
  try { const r = await getUsers({ page: page.value, size }); rows.value = r.data?.records || []; total.value = r.data?.total || 0 } finally { loading.value = false }
}

const createOpen = ref(false); const createRef = ref()
const form = reactive({ username: '', realName: '', password: '', phone: '', email: '', roleIds: [] })
const rules = {
  username: [{ required: true, message: '请填写用户名', trigger: 'blur' }],
  password: [{ required: true, validator: (r, v, cb) => (v && v.length >= 10 && /[A-Za-z]/.test(v) && /\d/.test(v) ? cb() : cb(new Error('至少 10 位，且同时包含字母和数字'))), trigger: 'blur' }]
}
function openCreate() { Object.assign(form, { username: '', realName: '', password: '', phone: '', email: '', roleIds: [] }); createOpen.value = true }
async function create() {
  await createRef.value.validate(); busy.value = true
  try { await createUser({ ...form }); ElMessage.success('成员已添加'); createOpen.value = false; load() } finally { busy.value = false }
}

const target = ref(null); const rolesOpen = ref(false); const roleSel = ref([])
async function openRoles(row) { target.value = row; roleSel.value = (await getUserRoles(row.id)).data || []; rolesOpen.value = true }
async function saveRoles() {
  busy.value = true
  try { await setUserRoles(target.value.id, roleSel.value); ElMessage.success('角色已更新'); rolesOpen.value = false } finally { busy.value = false }
}

const resetOpen = ref(false); const newPwd = ref('')
function openReset(row) { target.value = row; resetOpen.value = true }
async function doReset() {
  busy.value = true
  try { await resetUserPassword(target.value.id, newPwd.value); ElMessage.success('密码已重置'); resetOpen.value = false } finally { busy.value = false }
}
async function toggle(row) {
  const to = row.status === 1 ? 0 : 1
  if (to === 0) await ElMessageBox.confirm(`禁用后「${row.username}」将无法再登录。`, '禁用成员', { type: 'warning', confirmButtonText: '禁用', cancelButtonText: '取消' })
  await setUserStatus(row.id, to); ElMessage.success(to ? '已启用' : '已禁用'); load()
}
onMounted(async () => { load(); roles.value = (await getRoles({ page: 1, size: 100 })).data?.records || [] })
</script>

<style scoped>
.small { font-size: var(--fs-xs); }
.pager { padding: 14px 18px; display: flex; justify-content: flex-end; }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
</style>
