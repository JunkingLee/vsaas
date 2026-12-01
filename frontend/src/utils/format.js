export const ALARM_TYPES = {
  motion: '移动侦测',
  stream_offline: '视频流中断',
  device_offline: '设备离线',
  intrusion: '区域入侵',
  tamper: '遮挡/破坏'
}
export const alarmLabel = (t) => ALARM_TYPES[t] || t || '未知告警'

const pad = (n) => String(n).padStart(2, '0')
export const fmtDateTime = (v) => {
  if (!v) return '—'
  const d = new Date(typeof v === 'string' ? v.replace(' ', 'T') : v)
  if (isNaN(d)) return String(v)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}
export const fmtTime = (d) => `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
export const fmtDay = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
export const fmtMoney = (v) => '¥' + Number(v || 0).toFixed(2)
export const fmtSize = (b) => {
  if (!b) return '—'
  const u = ['B', 'KB', 'MB', 'GB', 'TB']
  let i = 0, n = Number(b)
  while (n >= 1024 && i < u.length - 1) { n /= 1024; i++ }
  return n.toFixed(i ? 1 : 0) + ' ' + u[i]
}
export const relTime = (v) => {
  const t = new Date(typeof v === 'string' ? v.replace(' ', 'T') : v).getTime()
  if (!t) return '—'
  const s = Math.max(0, Math.floor((Date.now() - t) / 1000))
  if (s < 60) return '刚刚'
  if (s < 3600) return Math.floor(s / 60) + ' 分钟前'
  if (s < 86400) return Math.floor(s / 3600) + ' 小时前'
  return Math.floor(s / 86400) + ' 天前'
}
