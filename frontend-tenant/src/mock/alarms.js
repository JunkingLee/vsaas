// 告警 mock 数据。字段名对齐后端 AlarmRecord；
// extra 内为原型展示所需的分级、事件编号、通道信息等后端实体中不存在的字段。

// status：0 未处理，1 已处理
export const alarms = [
  {
    id: 9001, tenantId: 1042, channelId: 106,
    alarmType: 'DEVICE_OFFLINE',
    alarmContent: 'GB28181 心跳连续 3 次超时，NVR 网关连接中断',
    alarmTime: '2026-12-05 16:42:18', status: 0, createdAt: '2026-12-05 16:42:18',
    extra: {
      level: 'critical', levelLabel: '严重 · 设备离线',
      channelCode: 'CAM-HZ03-05', channelName: '钱江新城店 · 仓库后门',
      eventNo: 'EVT-20261204-090', orgName: '钱江新城店',
      actionLabel: '立即处理'
    }
  },
  {
    id: 9002, tenantId: 1042, channelId: 104,
    alarmType: 'STREAM_ABNORMAL',
    alarmContent: '推流延迟升至 182ms，上行丢包率 1.2%',
    alarmTime: '2026-12-05 16:58:05', status: 0, createdAt: '2026-12-05 16:58:05',
    extra: {
      level: 'warning', levelLabel: '警告 · 码流异常',
      channelCode: 'CAM-HZ02-04', channelName: '滨江天街店 · 仓储通道',
      eventNo: 'EVT-20261204-091', orgName: '滨江天街店',
      actionLabel: '确认知悉'
    }
  },
  {
    id: 9003, tenantId: 1042, channelId: 101,
    alarmType: 'AI_OFF_DUTY',
    alarmContent: '检测到收银区无人值守超过 5 分钟 · 店长已核实为交接班',
    alarmTime: '2026-12-05 14:20:11', status: 1, createdAt: '2026-12-05 14:20:11',
    extra: {
      level: 'resolved', levelLabel: '已处理 · 收银离岗',
      channelCode: 'CAM-HZ01-01', channelName: '西湖旗舰店 · 收银台 01',
      eventNo: 'EVT-20261204-088', orgName: '西湖旗舰店',
      actionLabel: '回放片段'
    }
  },
  {
    id: 9004, tenantId: 1042, channelId: 105,
    alarmType: 'AI_CROWD',
    alarmContent: '午高峰排队人数超过阈值（12 人）· 已增派人手',
    alarmTime: '2026-12-05 12:15:44', status: 1, createdAt: '2026-12-05 12:15:44',
    extra: {
      level: 'resolved', levelLabel: '已处理 · 客流聚集',
      channelCode: 'CAM-HZ03-02', channelName: '钱江新城店 · 茶饮吧台',
      eventNo: 'EVT-20261204-083', orgName: '钱江新城店',
      actionLabel: '回放片段'
    }
  }
]

// 告警中心 4 张 KPI（后端暂无接口，仅 mock 提供）
export const alarmSummary = {
  pending: 2,
  pendingCritical: 1,
  todayAiEvents: 11,
  avgResponseMinutes: 3.4,
  compliancePct: 98,
  notifyChannels: 3
}
