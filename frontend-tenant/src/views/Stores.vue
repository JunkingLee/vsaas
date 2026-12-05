<template>
  <div class="flex flex-col gap-gutter-lg">
    <PageHeader
      title="门店与团队权限"
      subtitle="管理连锁门店组织架构与 RBAC 角色授权（店主 / 店长 / 巡检员）"
    >
      <template #actions>
        <UiButton variant="secondary" icon="add_business" @click="orgDialog = true">新建门店分组</UiButton>
        <UiButton icon="person_add" @click="invite">邀请团队成员</UiButton>
      </template>
    </PageHeader>

    <div v-if="loading" class="grid grid-cols-1 md:grid-cols-3 gap-gutter-md">
      <UiCard v-for="i in 3" :key="i" class="h-32 animate-pulse" />
    </div>
    <div v-else class="grid grid-cols-1 md:grid-cols-3 gap-gutter-md">
      <UiCard v-for="o in orgs" :key="o.id" class="flex flex-col gap-gutter-sm">
        <div class="flex items-start justify-between gap-gutter-sm">
          <div class="flex flex-col">
            <UiTypography variant="title-md">{{ o.orgName }}</UiTypography>
            <UiTypography variant="mono-md" tone="on-surface-variant">
              {{ o.orgCode || '—' }} · {{ o.extra?.channelCount ?? '—' }} 路
            </UiTypography>
          </div>
          <StatusPill :status="healthOf(o)" :label="o.extra?.healthLabel || '状态未知'" />
        </div>
        <UiTypography variant="body-md" tone="on-surface-variant">
          {{ o.extra?.address || '—' }} · 店长：{{ o.extra?.manager || '—' }}
        </UiTypography>
      </UiCard>
    </div>

    <div class="flex flex-col gap-gutter-md">
      <div class="flex items-baseline gap-gutter-sm">
        <UiTypography variant="title-md">团队成员权限矩阵</UiTypography>
        <UiTypography variant="label-sm" tone="outline">共 {{ members.length }} 名成员</UiTypography>
      </div>
      <DataTable
        :columns="columns"
        :data="members"
        :loading="loading"
        empty-icon="group"
        empty-text="还没有团队成员"
        empty-hint="点击右上角「邀请团队成员」添加"
      >
        <template #realName="{ row }">
          <span class="font-title text-title-md text-light-on-surface">{{ row.realName || row.username }}</span>
        </template>
        <template #roleName="{ row }">{{ row.extra?.roleName || '—' }}</template>
        <template #scope="{ row }">{{ row.extra?.scope || '—' }}</template>
        <template #lastLoginAt="{ row }">
          <span class="font-mono text-mono-md tabular-nums">{{ row.extra?.lastLoginAt || '—' }}</span>
        </template>
        <template #actions="{ row }">
          <UiButton v-if="row.extra?.editable" variant="ghost" @click="editMember(row)">编辑权限</UiButton>
          <UiTypography v-else variant="label-sm" tone="outline">{{ row.extra?.ownerLabel || '—' }}</UiTypography>
        </template>
      </DataTable>
    </div>

    <el-dialog v-model="orgDialog" title="新建门店分组" width="480px">
      <div class="flex flex-col gap-gutter-md">
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">门店名称</span>
          <el-input v-model="newOrg.orgName" placeholder="例如 城西银泰店" />
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">门店编码</span>
          <el-input v-model="newOrg.orgCode" placeholder="例如 STORE-HZ04" />
        </label>
      </div>
      <template #footer>
        <UiButton variant="ghost" @click="orgDialog = false">取消</UiButton>
        <UiButton :loading="creating" @click="createOrgGroup">创建</UiButton>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../components/PageHeader.vue'
import DataTable from '../components/DataTable.vue'
import StatusPill from '../components/StatusPill.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import { getOrgList, getUserList, createOrg, inviteMember } from '../api'

// 门店与团队权限（原型 09）。
// 门店来自 /api/org/list，成员来自 /api/user/list；
// 通道数、健康状态、角色名、门店范围、最近登录时间后端实体中不存在，
// 缺失时显示「—」。

const loading = ref(true)
const orgs = ref([])
const members = ref([])
const orgDialog = ref(false)
const creating = ref(false)
const newOrg = reactive({ orgName: '', orgCode: '' })

const columns = [
  { prop: 'realName', label: '成员姓名', width: 140 },
  { prop: 'roleName', label: '角色权限', width: 160 },
  { prop: 'scope', label: '授权门店范围' },
  { prop: 'lastLoginAt', label: '最近登录', width: 160 },
  { prop: 'actions', label: '操作', width: 120, align: 'right' }
]

const healthOf = (o) => ({
  'all-online': 'online',
  'high-latency': 'warning',
  offline: 'offline'
}[o.extra?.health] || 'neutral')

async function load() {
  loading.value = true
  try {
    const [o, u] = await Promise.all([getOrgList(), getUserList({ page: 1, size: 50 })])
    orgs.value = o.data || []
    members.value = u.data?.records || []
  } catch (e) {
    ElMessage.error(e?.msg || '加载失败')
  } finally {
    loading.value = false
  }
}

async function createOrgGroup() {
  if (!newOrg.orgName) {
    ElMessage.warning('请填写门店名称')
    return
  }
  creating.value = true
  try {
    await createOrg({ orgName: newOrg.orgName, orgCode: newOrg.orgCode, parentId: 0, sort: orgs.value.length + 1 })
    ElMessage.success('门店分组已创建')
    orgDialog.value = false
    newOrg.orgName = ''
    newOrg.orgCode = ''
    await load()
  } catch (e) {
    ElMessage.error(e?.msg || '创建失败')
  } finally {
    creating.value = false
  }
}

async function invite() {
  try {
    await inviteMember({})
    ElMessage.success('邀请已发送')
  } catch (e) {
    ElMessage.warning(e?.msg || '邀请功能后端接口未提供')
  }
}

function editMember(row) {
  ElMessage.info(`编辑 ${row.realName} 的权限（后端接口待补齐）`)
}

onMounted(load)
</script>
