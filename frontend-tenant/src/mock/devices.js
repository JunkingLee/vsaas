// 设备与通道 mock 数据。
// 字段名对齐后端 DeviceInfo / DeviceChannel / SysOrg 实体；
// extra 内的字段（延迟 ms、云存已用 % 等）是原型展示所需、后端实体中不存在的，
// 单独放在 extra 里以免与真实实体字段混淆。

// 门店（对应后端 SysOrg）
export const orgs = [
  { id: 1, tenantId: 1042, parentId: 0, orgName: '西湖旗舰店', orgCode: 'STORE-HZ01', sort: 1, status: 1 },
  { id: 2, tenantId: 1042, parentId: 0, orgName: '滨江天街店', orgCode: 'STORE-HZ02', sort: 2, status: 1 },
  { id: 3, tenantId: 1042, parentId: 0, orgName: '钱江新城店', orgCode: 'STORE-HZ03', sort: 3, status: 1 }
]

// 通道（对应后端 DeviceChannel）
export const channels = [
  {
    id: 101, tenantId: 1042, deviceId: 1,
    channelCode: 'CAM-HZ01-01', channelName: '西湖旗舰店 · 收银台 01',
    streamUrl: 'webrtc://edge01.vsaas.cn/live/CAM-HZ01-01', status: 1,
    extra: {
      orgId: 1, latencyMs: 36, storageUsedPct: 64,
      resolution: '1080P', codec: 'H.265', bitrateMbps: 1.8,
      gb28181Id: '34020000001320000001', model: '海康 DS-2CD3T46WD',
      node: '杭州边缘节点 01', packetLossPct: 0.0
    }
  },
  {
    id: 102, tenantId: 1042, deviceId: 1,
    channelCode: 'CAM-HZ01-02', channelName: '西湖旗舰店 · 正门入口',
    streamUrl: 'webrtc://edge01.vsaas.cn/live/CAM-HZ01-02', status: 1,
    extra: {
      orgId: 1, latencyMs: 39, storageUsedPct: 71,
      resolution: '2K', codec: 'H.265', bitrateMbps: 2.4,
      gb28181Id: '34020000001320000002', model: '海康 DS-2CD3T46WD',
      node: '杭州边缘节点 01', packetLossPct: 0.0
    }
  },
  {
    id: 103, tenantId: 1042, deviceId: 2,
    channelCode: 'CAM-HZ02-01', channelName: '滨江天街店 · 主货架区',
    streamUrl: 'webrtc://edge02.vsaas.cn/live/CAM-HZ02-01', status: 1,
    extra: {
      orgId: 2, latencyMs: 44, storageUsedPct: 58,
      resolution: '1080P', codec: 'H.265', bitrateMbps: 1.6,
      gb28181Id: '34020000001320000003', model: '海康 DS-2CD3T46WD',
      node: '杭州边缘节点 02', packetLossPct: 0.0
    }
  },
  {
    id: 104, tenantId: 1042, deviceId: 2,
    channelCode: 'CAM-HZ02-04', channelName: '滨江天街店 · 仓储通道',
    streamUrl: 'webrtc://edge02.vsaas.cn/live/CAM-HZ02-04', status: 1,
    extra: {
      orgId: 2, latencyMs: 182, storageUsedPct: 62,
      resolution: '1080P', codec: 'H.265', bitrateMbps: 1.1,
      gb28181Id: '34020000001320000004', model: '海康 DS-2CD3T46WD',
      node: '杭州边缘节点 02', packetLossPct: 1.2
    }
  },
  {
    id: 105, tenantId: 1042, deviceId: 3,
    channelCode: 'CAM-HZ03-02', channelName: '钱江新城店 · 茶饮吧台',
    streamUrl: 'webrtc://edge03.vsaas.cn/live/CAM-HZ03-02', status: 1,
    extra: {
      orgId: 3, latencyMs: 35, storageUsedPct: 55,
      resolution: '1080P', codec: 'H.265', bitrateMbps: 1.7,
      gb28181Id: '34020000001320000005', model: '海康 DS-2CD3T46WD',
      node: '杭州边缘节点 03', packetLossPct: 0.0
    }
  },
  {
    id: 106, tenantId: 1042, deviceId: 3,
    channelCode: 'CAM-HZ03-05', channelName: '钱江新城店 · 仓库后门',
    streamUrl: null, status: 0,
    extra: {
      orgId: 3, latencyMs: null, storageUsedPct: 48,
      resolution: '1080P', codec: 'H.265', bitrateMbps: 0,
      gb28181Id: '34020000001320000006', model: '海康 DS-2CD3T46WD',
      node: '杭州边缘节点 03', packetLossPct: null
    }
  }
]

// 设备（对应后端 DeviceInfo）。password 为 WRITE_ONLY，接口不回显，mock 中也不提供。
export const devices = [
  {
    id: 1, tenantId: 1042, deviceCode: 'NVR-HZ01', deviceName: '西湖旗舰店 NVR 网关',
    protocol: 'GB28181', ip: '10.11.1.10', port: 5060, username: 'admin', status: 1,
    lastOnlineAt: '2026-12-05 17:09:42', createdAt: '2026-01-12 09:00:00',
    updatedAt: '2026-12-05 17:09:42', orgId: 1
  },
  {
    id: 2, tenantId: 1042, deviceCode: 'NVR-HZ02', deviceName: '滨江天街店 NVR 网关',
    protocol: 'GB28181', ip: '10.12.1.10', port: 5060, username: 'admin', status: 1,
    lastOnlineAt: '2026-12-05 17:09:40', createdAt: '2026-02-03 10:30:00',
    updatedAt: '2026-12-05 17:09:40', orgId: 2
  },
  {
    id: 3, tenantId: 1042, deviceCode: 'NVR-HZ03', deviceName: '钱江新城店 NVR 网关',
    protocol: 'GB28181', ip: '10.13.1.10', port: 5060, username: 'admin', status: 1,
    lastOnlineAt: '2026-12-05 16:42:10', createdAt: '2026-03-21 14:15:00',
    updatedAt: '2026-12-05 16:42:10', orgId: 3
  }
]

// 总览页 KPI。原型的「6 家门店 · 48 路摄像机」是设定值，
// 而 channels 数组只保留 6 条代表性通道，故 total/online 单独给出。
export const onlineStats = { total: 48, online: 46, offline: 2 }
