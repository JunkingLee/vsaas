// 录像 mock 数据。字段名对齐后端 RecordFile / RecordPlan。

// 通道 + 保留天数（对应后端 RecordPlan.retainDays）
export const channelPlans = [
  { channelId: 101, channelName: '收银台 01', orgName: '西湖旗舰店', retainDays: 30 },
  { channelId: 102, channelName: '正门入口', orgName: '西湖旗舰店', retainDays: 30 },
  { channelId: 103, channelName: '主货架区', orgName: '滨江天街店', retainDays: 30 },
  { channelId: 104, channelName: '仓储通道', orgName: '滨江天街店', retainDays: 15 },
  { channelId: 105, channelName: '茶饮吧台', orgName: '钱江新城店', retainDays: 30 }
]

// 对应后端 RecordFile
export const recordFiles = [
  {
    id: 5001, tenantId: 1042, channelId: 101,
    startTime: '2026-12-04 14:00:00', endTime: '2026-12-04 14:30:00',
    filePath: 'tenant-1042/CAM-HZ01-01/20261204/140000.ts',
    fileSize: 138240000, createdAt: '2026-12-04 14:30:05'
  },
  {
    id: 5002, tenantId: 1042, channelId: 101,
    startTime: '2026-12-04 14:30:00', endTime: '2026-12-04 15:00:00',
    filePath: 'tenant-1042/CAM-HZ01-01/20261204/143000.ts',
    fileSize: 141000000, createdAt: '2026-12-04 15:00:04'
  },
  {
    id: 5003, tenantId: 1042, channelId: 101,
    startTime: '2026-12-04 15:00:00', endTime: '2026-12-04 15:30:00',
    filePath: 'tenant-1042/CAM-HZ01-01/20261204/150000.ts',
    fileSize: 139500000, createdAt: '2026-12-04 15:30:03'
  }
]

// 时间轴事件标记（后端暂无接口，仅 mock 提供）
export const timelineMarkers = [
  { time: '14:20', label: 'AI 离岗事件', type: 'ai' }
]

// 播放地址（对应 GET /api/record/file/{id}/play 的 Map）
export const recordPlay = {
  hls: 'https://edge01.vsaas.cn/record/CAM-HZ01-01/20261204/index.m3u8',
  protocol: 'HLS'
}
