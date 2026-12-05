<template>
  <div class="min-h-screen flex flex-col lg:flex-row bg-light-surface">
    <!-- 窄屏顶栏 -->
    <div
      class="flex lg:hidden items-center justify-between p-gutter-md bg-light-surface-container-lowest border-b border-light-outline-variant"
    >
      <button
        type="button"
        class="p-gutter-xs rounded hover:bg-light-surface-container-low"
        aria-label="打开导航"
        @click="drawerOpen = true"
      >
        <span class="material-symbols-outlined text-title-lg text-light-on-surface">menu</span>
      </button>
      <span class="font-title text-title-lg text-light-on-surface">vSaaS</span>
      <span class="w-6" />
    </div>

    <!-- 侧栏：224px（w-56）固定宽度，窄屏收成抽屉 -->
    <aside
      :class="[
        'w-56 shrink-0 bg-light-surface-container-lowest border-r border-light-outline-variant',
        'flex flex-col justify-between p-gutter-lg gap-gutter-xl',
        'fixed inset-y-0 left-0 z-30 transition-transform duration-surface-enter ease-surface-enter',
        'lg:static lg:translate-x-0',
        drawerOpen ? 'translate-x-0' : '-translate-x-full'
      ]"
    >
      <div class="flex flex-col gap-gutter-xl">
        <div class="flex items-center gap-gutter-sm px-gutter-sm">
          <div class="w-8 h-8 rounded bg-light-primary text-light-on-primary flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-title-lg">nest_cam_wired_stand</span>
          </div>
          <div class="flex flex-col">
            <span class="font-title text-title-lg text-light-on-surface leading-none">vSaaS</span>
            <span class="font-label text-label-sm text-light-on-surface-variant">连锁门店视频云</span>
          </div>
        </div>

        <nav class="flex flex-col gap-gutter-xs">
          <RouterLink
            v-for="item in navItems"
            :key="item.to"
            :to="item.to"
            :class="[
              'flex items-center gap-gutter-sm px-gutter-md py-gutter-sm rounded font-label text-label-lg',
              'transition-colors duration-state-change ease-state-change',
              isActive(item)
                ? 'bg-light-surface-variant text-light-primary'
                : 'text-light-on-surface-variant hover:bg-light-surface-container-low'
            ]"
            @click="drawerOpen = false"
          >
            <span class="material-symbols-outlined text-title-lg">{{ item.icon }}</span>
            <span>{{ item.label }}</span>
            <UiBadge v-if="item.badge" :count="item.badge" class="ml-auto" />
          </RouterLink>
        </nav>
      </div>

      <div class="flex items-center gap-gutter-sm pt-gutter-lg border-t border-light-outline-variant px-gutter-xs">
        <div
          class="w-8 h-8 rounded-full bg-light-surface-container text-light-on-surface flex items-center justify-center shrink-0 font-label text-label-lg"
        >
          {{ profile.initial }}
        </div>
        <div class="flex flex-col min-w-0">
          <span class="font-title text-title-md text-light-on-surface truncate">{{ profile.displayName }}</span>
          <span class="font-label text-label-sm text-light-on-surface-variant truncate">{{ profile.roleLabel }}</span>
        </div>
      </div>
    </aside>

    <div v-if="drawerOpen" class="fixed inset-0 z-20 bg-light-scrim/40 lg:hidden" @click="drawerOpen = false" />

    <!-- 主工作区：12 列流式网格，页面边距 20px -->
    <main class="flex-1 min-w-0 p-page-margin flex flex-col gap-gutter-lg">
      <RouterView />
    </main>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import UiBadge from '../components/ui/UiBadge.vue'
import { profile } from '../mock/auth.js'
import { alarmSummary } from '../mock/alarms.js'

const route = useRoute()
const drawerOpen = ref(false)

// 侧栏 6 项，与原型 04/07/08/09/10 完全一致。
// 「设备与监控」下挂 /home、/devices、/live 三个子路由，共用同一激活态。
const navItems = [
  { to: '/home', label: '设备与监控', icon: 'grid_view', match: ['/home', '/devices', '/live'] },
  { to: '/playback', label: '录像回放', icon: 'history', match: ['/playback'] },
  { to: '/alarms', label: '异常告警', icon: 'notifications_active', match: ['/alarms'], badge: alarmSummary.pending },
  { to: '/billing', label: '云存与配额', icon: 'cloud_done', match: ['/billing'] },
  { to: '/stores', label: '门店管理', icon: 'storefront', match: ['/stores'] },
  { to: '/settings', label: '系统设置', icon: 'settings', match: ['/settings'] }
]

const isActive = (item) => item.match.some((p) => route.path.startsWith(p))
</script>
