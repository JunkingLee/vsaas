// 计费 mock 数据。字段名对齐后端 BillingBill / BillingPackage / SysTenant；
// extra 内为原型表格所需的「计费周期」「明细项」等展示字段。

// 对应后端 BillingBill（status：0 待支付，1 已结算）
export const bills = [
  {
    id: 7001, tenantId: 1042, billNo: 'INV-202612-01', billMonth: '2026-12',
    totalAmount: 2480.00, paidAmount: 2480.00, status: 1,
    startTime: '2026-12-01 00:00:00', endTime: '2026-12-31 23:59:59',
    createdAt: '2026-12-01 02:00:00',
    extra: { period: '2026-12-01 ~ 12-31', items: '连锁商业版 50 路 + 2TB 云存', statusLabel: '已结算' }
  },
  {
    id: 7002, tenantId: 1042, billNo: 'INV-202611-01', billMonth: '2026-11',
    totalAmount: 2540.00, paidAmount: 2540.00, status: 1,
    startTime: '2026-11-01 00:00:00', endTime: '2026-11-30 23:59:59',
    createdAt: '2026-11-01 02:00:00',
    extra: { period: '2026-11-01 ~ 11-30', items: '连锁商业版 50 路 + 弹性流量包', statusLabel: '已结算' }
  },
  {
    id: 7003, tenantId: 1042, billNo: 'INV-202610-01', billMonth: '2026-10',
    totalAmount: 2480.00, paidAmount: 2480.00, status: 1,
    startTime: '2026-10-01 00:00:00', endTime: '2026-10-31 23:59:59',
    createdAt: '2026-10-01 02:00:00',
    extra: { period: '2026-10-01 ~ 10-31', items: '连锁商业版 50 路', statusLabel: '已结算' }
  }
]

// 对应后端 BillingPackage（与 V1 迁移的种子数据一致）
export const packages = [
  { id: 1, packageCode: 'basic', packageName: '基础版', price: 99.00, billingType: 1, maxChannels: 10, maxStorageGb: 100, retainDays: 7, status: 1 },
  { id: 2, packageCode: 'pro', packageName: '专业版', price: 299.00, billingType: 1, maxChannels: 50, maxStorageGb: 500, retainDays: 30, status: 1 },
  { id: 3, packageCode: 'enterprise', packageName: '企业版', price: 999.00, billingType: 1, maxChannels: 200, maxStorageGb: 2000, retainDays: 90, status: 1 }
]

// 当前订阅与配额（后端暂无聚合接口，仅 mock 提供）
export const subscription = {
  packageName: '连锁商业版',
  channels: 50,
  pricePerMonth: 2480,
  autoRenew: true,
  usedChannels: 48,
  overagePricePerChannel: 45,
  storageUsedTb: 1.42,
  storageQuotaTb: 2.0,
  storageRetainDays: 18,
  storagePolicy: '自动覆盖',
  nextBillDate: '2027-01-01'
}

// 对应后端 SysTenant
export const tenant = {
  id: 1042,
  tenantCode: 'TENANT-1042',
  tenantName: '华东连锁餐饮',
  status: 1,
  packageId: 2,
  expireTime: '2027-01-01 00:00:00'
}
