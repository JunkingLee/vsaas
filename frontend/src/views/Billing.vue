<template>
  <div class="page">
    <div class="page-head">
      <div><h1>账单与支付</h1><p>每月 1 日自动生成上月账单，也可以手动生成。账单金额以服务端为准。</p></div>
      <el-button @click="genOpen = true">生成账单</el-button>
    </div>

    <div v-if="arrears?.inArrears" class="banner" role="alert">
      <strong>有 {{ arrears.overdueBillCount }} 张账单未支付。</strong>未支付超过 {{ arrears.overdueDays }} 天后将无法新增设备。
    </div>

    <section class="panel">
      <el-table v-loading="loading" :data="rows" empty-text="还没有账单">
        <el-table-column prop="billMonth" label="账期" width="110" />
        <el-table-column prop="billNo" label="账单号" min-width="190"><template #default="{ row }"><span class="timecode">{{ row.billNo }}</span></template></el-table-column>
        <el-table-column label="应付金额" width="130" align="right"><template #default="{ row }"><span class="num">{{ fmtMoney(row.totalAmount) }}</span></template></el-table-column>
        <el-table-column label="已付金额" width="130" align="right"><template #default="{ row }"><span class="num">{{ fmtMoney(row.paidAmount) }}</span></template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><span class="status" :class="row.status === 1 ? 'ok' : 'warn'">{{ row.status === 1 ? '已支付' : '待支付' }}</span></template></el-table-column>
        <el-table-column label="" width="110"><template #default="{ row }"><el-button v-if="row.status !== 1" type="primary" size="small" @click="pay(row)">去支付</el-button></template></el-table-column>
      </el-table>
      <div class="pager"><el-pagination v-model:current-page="page" :page-size="size" :total="total" layout="total, prev, pager, next" @current-change="load" /></div>
    </section>

    <el-dialog v-model="genOpen" title="生成账单" width="380px">
      <el-form label-position="top"><el-form-item label="账期"><el-date-picker v-model="month" type="month" value-format="YYYY-MM" :disabled-date="disabledUnfinishedMonth" style="width:100%" /></el-form-item></el-form>
      <template #footer><el-button @click="genOpen = false">取消</el-button><el-button type="primary" :disabled="!month" :loading="genBusy" @click="gen">生成</el-button></template>
    </el-dialog>

    <el-dialog v-model="payOpen" title="支付账单" width="420px" :close-on-click-modal="false" @closed="stopPoll">
      <div v-if="order" class="pay">
        <p class="amount num">{{ fmtMoney(cur?.totalAmount) }}</p>
        <template v-if="order.provider === 'alipay'">
          <p class="muted">已在新窗口打开支付宝收银台。完成支付后这里会自动更新。</p>
          <el-button type="primary" @click="openUrl(order.payUrl)">重新打开收银台</el-button>
        </template>
        <template v-else-if="order.provider === 'wechat'">
          <img v-if="qr" :src="qr" alt="微信支付二维码" class="qr" />
          <p class="muted">请使用微信扫码支付，完成后这里会自动更新。</p>
        </template>
        <template v-else-if="order.provider === 'mock'">
          <p class="muted">当前是测试支付渠道，仅用于开发演示。</p>
          <el-button type="primary" @click="mockPay">模拟支付成功</el-button>
        </template>
        <p v-if="waiting" class="status warn">等待支付结果…</p>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import QRCode from 'qrcode'
import { confirmMockPay, createPayment, generateBill, getArrears, getBills, getPayOrder } from '../api'
import { fmtMoney } from '../utils/format'

const rows = ref([]); const total = ref(0); const page = ref(1); const size = 12; const loading = ref(false)
const arrears = ref(null)
async function load() {
  loading.value = true
  try { const r = await getBills({ page: page.value, size }); rows.value = r.data?.records || []; total.value = r.data?.total || 0 } finally { loading.value = false }
  try { arrears.value = (await getArrears()).data } catch (e) { /* 忽略 */ }
}

const genOpen = ref(false); const month = ref(''); const genBusy = ref(false)
// 后端只允许生成已结束月份的账单（当月用量尚未发生完），这里同步禁用当月与未来月
function disabledUnfinishedMonth(d) {
  const now = new Date()
  return d.getFullYear() > now.getFullYear()
    || (d.getFullYear() === now.getFullYear() && d.getMonth() >= now.getMonth())
}
async function gen() {
  genBusy.value = true
  try { await generateBill(month.value); ElMessage.success('账单已生成'); genOpen.value = false; load() } finally { genBusy.value = false }
}

const payOpen = ref(false); const cur = ref(null); const order = ref(null); const qr = ref(''); const waiting = ref(false)
let timer = null; let deadline = 0
const openUrl = (u) => window.open(u, '_blank', 'noopener')

async function pay(bill) {
  cur.value = bill
  const r = await createPayment(bill.id)
  const d = r.data
  if (d.provider === 'none') { ElMessage.success('该账单无需支付，已自动结清'); load(); return }
  order.value = d; qr.value = ''; payOpen.value = true
  if (d.provider === 'alipay') openUrl(d.payUrl)
  if (d.provider === 'wechat') qr.value = await QRCode.toDataURL(d.codeUrl, { width: 220, margin: 1 })
  startPoll(d.outTradeNo)
}
async function mockPay() { await confirmMockPay(order.value.outTradeNo) }

// 轮询订单状态；支付结果以服务端回调验签后的状态为准，前端不信任任何"支付成功"的跳转参数
function startPoll(no) {
  stopPoll(); waiting.value = true; deadline = Date.now() + 5 * 60 * 1000
  timer = setInterval(async () => {
    try {
      const r = await getPayOrder(no)
      if (r.data?.status === 1) { stopPoll(); payOpen.value = false; ElMessage.success('支付成功'); load() }
      else if (Date.now() > deadline) { stopPoll(); ElMessage.info('支付结果仍未确认，稍后刷新页面查看') }
    } catch (e) { /* 下次再试 */ }
  }, 3000)
}
function stopPoll() { clearInterval(timer); timer = null; waiting.value = false }
onMounted(load)
onBeforeUnmount(stopPoll)
</script>

<style scoped>
.banner { background: var(--amber-wash); border: 1px solid #ecd49c; color: #7a4d06; padding: 10px 16px; border-radius: var(--r-md); margin-bottom: 20px; }
.pager { padding: 14px 18px; display: flex; justify-content: flex-end; }
.pay { text-align: center; display: flex; flex-direction: column; align-items: center; gap: 12px; }
.amount { font-size: var(--fs-xl); font-weight: 600; margin: 0; }
.qr { width: 220px; height: 220px; }
</style>
