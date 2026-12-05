<template>
  <div class="flex flex-col gap-gutter-lg">
    <PageHeader title="计费与套餐配额" :subtitle="subtitle">
      <template #actions>
        <!-- 后端无开票与扩容接口，置灰保留视觉 -->
        <UiButton variant="secondary" icon="receipt_long" disabled>申请开具发票</UiButton>
        <UiButton icon="upgrade" disabled>扩容通道与云存</UiButton>
      </template>
    </PageHeader>

    <UiCard class="flex flex-wrap items-center justify-between gap-gutter-lg">
      <div class="flex flex-col gap-gutter-xs">
        <div class="flex items-center gap-gutter-sm">
          <UiTypography variant="title-lg">当前订阅套餐</UiTypography>
          <StatusPill status="online" label="生效中" />
        </div>
        <UiTypography variant="headline-md">{{ sub ? `${sub.packageName} · ${sub.channels} 路` : '—' }}</UiTypography>
        <UiTypography variant="body-md" tone="on-surface-variant">
          含 30 天 MinIO 云端循环录像、AI 离岗识别与 WebSocket 实时告警。
        </UiTypography>
        <UiTypography variant="label-sm" tone="outline">
          {{ sub?.autoRenew ? '自动续费已开启' : '自动续费未开启' }}
        </UiTypography>
      </div>
      <div class="flex flex-col items-end">
        <span class="font-display text-display-lg text-light-on-surface tabular-nums">
          ¥ {{ sub ? sub.pricePerMonth.toLocaleString() : '—' }}
        </span>
        <span class="font-label text-label-sm text-light-on-surface-variant">/ 月</span>
      </div>
    </UiCard>

    <div class="grid grid-cols-1 lg:grid-cols-2 gap-gutter-md">
      <UiCard class="flex flex-col gap-gutter-md">
        <UiTypography variant="title-md">视频接入通道配额</UiTypography>
        <div class="flex items-baseline gap-gutter-sm">
          <span class="font-display text-headline-lg text-light-on-surface tabular-nums">{{ sub?.usedChannels ?? '—' }}</span>
          <span class="font-body text-body-md text-light-on-surface-variant">/ {{ sub?.channels ?? '—' }} 路</span>
        </div>
        <div class="h-2 rounded-full bg-light-surface-container overflow-hidden">
          <div
            class="h-full rounded-full"
            :class="channelPct >= 90 ? 'bg-warning' : 'bg-light-primary'"
            :style="{ width: channelPct + '%' }"
          />
        </div>
        <UiTypography variant="body-md" tone="on-surface-variant">
          剩余可接入 {{ sub ? sub.channels - sub.usedChannels : '—' }} 路摄像机，超出后按
          ¥{{ sub?.overagePricePerChannel ?? '—' }}/路/月 自动计费。
        </UiTypography>
        <div class="flex items-center justify-between">
          <StatusPill
            :status="channelPct >= 90 ? 'warning' : 'online'"
            :label="`配额${channelPct >= 90 ? '接近上限' : '充足'} (${channelPct}%)`"
          />
          <UiButton variant="secondary" disabled>增购通道</UiButton>
        </div>
      </UiCard>

      <UiCard class="flex flex-col gap-gutter-md">
        <UiTypography variant="title-md">MinIO 云端录像存储</UiTypography>
        <div class="flex items-baseline gap-gutter-sm">
          <span class="font-display text-headline-lg text-light-on-surface tabular-nums">{{ sub?.storageUsedTb ?? '—' }}</span>
          <span class="font-body text-body-md text-light-on-surface-variant">/ {{ sub?.storageQuotaTb ?? '—' }} TB</span>
        </div>
        <div class="h-2 rounded-full bg-light-surface-container overflow-hidden">
          <div class="h-full rounded-full bg-light-primary" :style="{ width: storagePct + '%' }" />
        </div>
        <UiTypography variant="body-md" tone="on-surface-variant">
          当前按 1080P H.265 码率写入，预计还可稳定保留 {{ sub?.storageRetainDays ?? '—' }} 天。
        </UiTypography>
        <div class="flex items-center justify-between">
          <StatusPill status="online" :label="`已用 ${storagePct}% · 策略：${sub?.storagePolicy ?? '—'}`" />
          <UiButton variant="secondary" disabled>调整保留天数</UiButton>
        </div>
      </UiCard>
    </div>

    <div class="flex flex-col gap-gutter-md">
      <div class="flex items-baseline gap-gutter-sm">
        <UiTypography variant="title-md">月度账单与扣费记录</UiTypography>
        <UiTypography variant="label-sm" tone="outline">近 {{ bills.length }} 个账期</UiTypography>
      </div>
      <DataTable
        :columns="columns"
        :data="bills"
        :loading="loading"
        empty-icon="receipt_long"
        empty-text="还没有账单记录"
        empty-hint="账单在账期结束后自动生成"
      >
        <template #billNo="{ row }">
          <span class="font-mono text-mono-md">{{ row.billNo }}</span>
        </template>
        <template #period="{ row }">{{ row.extra?.period || row.billMonth }}</template>
        <template #items="{ row }">{{ row.extra?.items || '—' }}</template>
        <template #totalAmount="{ row }">
          <span class="font-mono text-mono-md tabular-nums">
            ¥ {{ Number(row.totalAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}
          </span>
        </template>
        <template #status="{ row }">
          <StatusPill
            :status="row.status === 1 ? 'online' : 'warning'"
            :label="row.extra?.statusLabel || (row.status === 1 ? '已结算' : '待支付')"
          />
        </template>
        <template #actions="{ row }">
          <UiButton variant="ghost" @click="openDetail(row)">查看详情</UiButton>
        </template>
      </DataTable>
    </div>

    <el-dialog v-model="detailOpen" title="账单详情" width="480px">
      <dl v-if="detail" class="flex flex-col gap-gutter-sm">
        <div v-for="d in detailRows" :key="d.label" class="flex justify-between gap-gutter-md">
          <dt class="font-label text-label-sm text-light-on-surface-variant">{{ d.label }}</dt>
          <dd class="font-body text-body-md text-light-on-surface text-right">{{ d.value }}</dd>
        </div>
      </dl>
      <template #footer>
        <UiButton variant="ghost" @click="detailOpen = false">关闭</UiButton>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../components/PageHeader.vue'
import DataTable from '../components/DataTable.vue'
import StatusPill from '../components/StatusPill.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import { getBillList, getBillDetail, getCurrentTenant, getSubscription } from '../api'

// 计费与套餐配额（原型 08）。
// 账单字段按后端 BillingBill 映射：billNo → 账单编号、totalAmount → 金额、status → 状态；
// extra 内的 period / items 为原型表格的展示字段。

const loading = ref(true)
const bills = ref([])
const sub = ref(null)
const tenant = ref(null)
const detail = ref(null)
const detailOpen = ref(false)

const columns = [
  { prop: 'billNo', label: '账单编号', width: 160 },
  { prop: 'period', label: '计费周期', width: 200 },
  { prop: 'items', label: '明细项' },
  { prop: 'totalAmount', label: '金额', width: 140, align: 'right' },
  { prop: 'status', label: '状态', width: 120 },
  { prop: 'actions', label: '操作', width: 110, align: 'right' }
]

const subtitle = computed(() =>
  `当前租户：${tenant.value?.tenantName || '—'}（${tenant.value?.tenantCode || '—'}）· 下个账单日 ${sub.value?.nextBillDate || '—'}`)

const channelPct = computed(() =>
  (sub.value ? Math.round((sub.value.usedChannels / sub.value.channels) * 100) : 0))

const storagePct = computed(() =>
  (sub.value ? Math.round((sub.value.storageUsedTb / sub.value.storageQuotaTb) * 100) : 0))

const detailRows = computed(() => {
  const b = detail.value
  if (!b) return []
  return [
    { label: '账单编号', value: b.billNo },
    { label: '账期', value: b.billMonth },
    { label: '计费周期', value: b.extra?.period || '—' },
    { label: '明细项', value: b.extra?.items || '—' },
    { label: '账单金额', value: `¥ ${Number(b.totalAmount).toFixed(2)}` },
    { label: '已付金额', value: `¥ ${Number(b.paidAmount ?? 0).toFixed(2)}` },
    { label: '状态', value: b.extra?.statusLabel || (b.status === 1 ? '已结算' : '待支付') }
  ]
})

async function openDetail(row) {
  try {
    const res = await getBillDetail(row.id)
    detail.value = { ...row, ...(res.data || {}) }
  } catch {
    detail.value = row
  }
  detailOpen.value = true
}

onMounted(async () => {
  loading.value = true
  try {
    const [b, t] = await Promise.all([getBillList({ page: 1, size: 20 }), getCurrentTenant()])
    bills.value = b.data?.records || []
    tenant.value = t.data || null
    try {
      sub.value = (await getSubscription()).data
    } catch {
      sub.value = null
    }
  } catch (e) {
    ElMessage.error(e?.msg || '加载账单失败')
  } finally {
    loading.value = false
  }
})
</script>
