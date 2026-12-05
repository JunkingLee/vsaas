<template>
  <div class="min-h-screen flex flex-col lg:flex-row bg-light-surface">
    <!-- 左侧品牌区 -->
    <section
      class="lg:w-[44%] bg-light-surface-container-lowest border-b lg:border-b-0 lg:border-r border-light-outline-variant p-gutter-xl flex flex-col justify-between gap-gutter-xl"
    >
      <div class="flex items-center gap-gutter-sm">
        <div class="w-8 h-8 rounded bg-light-primary text-light-on-primary flex items-center justify-center shrink-0">
          <span class="material-symbols-outlined text-title-lg">nest_cam_wired_stand</span>
        </div>
        <div class="flex flex-col">
          <span class="font-title text-title-lg text-light-on-surface leading-none">vSaaS</span>
          <span class="font-label text-label-sm text-light-on-surface-variant">连锁门店视频监控云平台</span>
        </div>
      </div>

      <div class="flex flex-col gap-gutter-lg">
        <UiTypography variant="display-lg-mobile" as="h1">让每一家门店的画面与告警触手可及</UiTypography>
        <UiTypography variant="body-lg" tone="on-surface-variant">
          基于 GB28181 与 SRS 低延迟流媒体架构，提供多租户设备集中管控、MinIO 云端录像回放与实时异常告警推送。
        </UiTypography>
        <div class="flex items-center gap-gutter-xl">
          <div class="flex flex-col">
            <span class="font-display text-headline-lg text-light-on-surface tabular-nums">&lt; 50 ms</span>
            <span class="font-label text-label-sm text-light-on-surface-variant">WebRTC 实时预览延迟</span>
          </div>
          <div class="flex flex-col">
            <span class="font-display text-headline-lg text-light-on-surface tabular-nums">99.95%</span>
            <span class="font-label text-label-sm text-light-on-surface-variant">云端录像切片高可用</span>
          </div>
        </div>
      </div>

      <UiTypography variant="label-sm" tone="outline">
        vSaaS Commercial Edition · 支持国标 GB28181 / ONVIF / RTSP
      </UiTypography>
    </section>

    <!-- 右侧表单区 -->
    <section class="flex-1 p-page-margin lg:p-gutter-xl flex items-center justify-center">
      <div class="w-full max-w-md flex flex-col gap-gutter-lg">
        <RouterView />
      </div>
    </section>
  </div>
</template>

<script setup>
import UiTypography from '../components/ui/UiTypography.vue'

// 认证页布局（原型 01 / 02 / 03 共用）：左品牌右表单。
</script>
