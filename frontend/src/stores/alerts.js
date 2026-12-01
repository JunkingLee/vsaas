import { defineStore } from 'pinia'
import { ElNotification } from 'element-plus'
import { getAlarms, getWsTicket } from '../api'
import { alarmLabel } from '../utils/format'

let ws = null
let retry = 0
let timer = null
let stopped = true

export const useAlerts = defineStore('alerts', {
  state: () => ({ open: 0, live: false, lastEvent: null }),
  actions: {
    async refreshCount() {
      try {
        const res = await getAlarms({ status: 0, page: 1, size: 1 })
        this.open = res.data?.total ?? 0
      } catch (e) { /* 静默：告警角标失败不应打断使用 */ }
    },
    async connect() {
      stopped = false
      await this.refreshCount()
      this.open_ws()
    },
    async open_ws() {
      if (stopped || ws) return
      try {
        // 浏览器 WebSocket 不能带 Authorization 头，先换取 60 秒有效的一次性票据
        const res = await getWsTicket()
        if (stopped) return
        const proto = location.protocol === 'https:' ? 'wss:' : 'ws:'
        ws = new WebSocket(`${proto}//${location.host}/ws/alarm?ticket=${encodeURIComponent(res.data.ticket)}`)
        ws.onopen = () => { retry = 0; this.live = true }
        ws.onmessage = (m) => this.onMessage(m.data)
        ws.onclose = () => { ws = null; this.live = false; this.scheduleReconnect() }
        ws.onerror = () => ws && ws.close()
      } catch (e) {
        this.scheduleReconnect()
      }
    },
    scheduleReconnect() {
      if (stopped || timer) return
      const delay = Math.min(30000, 1000 * 2 ** retry++)
      timer = setTimeout(() => { timer = null; this.open_ws() }, delay)
    },
    onMessage(raw) {
      try {
        const ev = JSON.parse(raw)
        if (ev.type === 'alarm.created') {
          this.open += 1
          this.lastEvent = ev
          ElNotification({
            title: '新告警',
            message: alarmLabel(ev.payload?.alarmType) + (ev.payload?.channelId ? `（通道 ${ev.payload.channelId}）` : ''),
            type: 'error', duration: 6000
          })
        }
      } catch (e) { /* 忽略非 JSON 消息 */ }
    },
    disconnect() {
      stopped = true
      clearTimeout(timer); timer = null
      if (ws) { ws.onclose = null; ws.close(); ws = null }
      this.live = false
    }
  }
})
