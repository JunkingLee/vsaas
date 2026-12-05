<template>
  <div class="flex flex-col gap-gutter-lg">
    <PageHeader title="系统设置与安全" :subtitle="subtitle">
      <template #actions>
        <UiButton icon="save" :loading="saving" @click="save">保存设置更改</UiButton>
      </template>
    </PageHeader>

    <UiCard v-if="!settings" class="flex items-center gap-gutter-sm">
      <span class="material-symbols-outlined text-title-lg text-light-outline">info</span>
      <UiTypography variant="body-md" tone="on-surface-variant">
        系统设置接口后端尚未提供，当前仅可修改登录密码。
      </UiTypography>
    </UiCard>

    <!-- 账号与登录安全 -->
    <UiCard class="flex flex-col gap-gutter-md">
      <div class="flex items-center justify-between">
        <UiTypography variant="title-md">账号与登录安全</UiTypography>
        <StatusPill v-if="settings?.twoFactorEnabled" status="online" label="已开启双因素校验" />
      </div>
      <dl class="grid grid-cols-1 md:grid-cols-2 gap-gutter-md">
        <div class="flex flex-col gap-gutter-xs">
          <dt class="font-label text-label-sm text-light-on-surface-variant">管理员姓名</dt>
          <dd class="font-body text-body-md">{{ settings?.adminName || me?.realName || '—' }}</dd>
        </div>
        <div class="flex flex-col gap-gutter-xs">
          <dt class="font-label text-label-sm text-light-on-surface-variant">绑定手机号</dt>
          <dd class="font-body text-body-md">{{ settings?.phone || '—' }}</dd>
        </div>
      </dl>
      <div class="flex items-center justify-between pt-gutter-sm border-t border-light-outline-variant">
        <div class="flex flex-col">
          <UiTypography variant="body-md">微信小程序免密快捷登录</UiTypography>
          <UiTypography variant="label-sm" tone="outline">
            允许已授权微信账号一键登录门店巡检小程序
          </UiTypography>
        </div>
        <el-switch v-model="form.wechatQuickLogin" :disabled="!settings" />
      </div>
    </UiCard>

    <!-- 修改密码：唯一有真实后端接口的写操作 -->
    <UiCard class="flex flex-col gap-gutter-md">
      <UiTypography variant="title-md">修改登录密码</UiTypography>
      <div class="grid grid-cols-1 md:grid-cols-2 gap-gutter-md">
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">原密码</span>
          <el-input v-model="pwd.oldPassword" type="password" show-password />
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">新密码（10-72 位，含字母与数字）</span>
          <el-input v-model="pwd.newPassword" type="password" show-password />
        </label>
      </div>
      <div class="flex justify-end">
        <UiButton variant="secondary" icon="lock" :loading="changing" @click="changePwd">更新密码</UiButton>
      </div>
    </UiCard>

    <!-- GB28181 信令接入参数 -->
    <UiCard class="flex flex-col gap-gutter-md">
      <div class="flex items-center justify-between">
        <UiTypography variant="title-md">GB28181 信令接入参数</UiTypography>
        <UiButton variant="secondary" icon="key" :loading="rotating" @click="rotate">重置接入密钥</UiButton>
      </div>
      <dl class="grid grid-cols-1 md:grid-cols-3 gap-gutter-md">
        <div class="flex flex-col gap-gutter-xs">
          <dt class="font-label text-label-sm text-light-on-surface-variant">SIP 服务器域 ID</dt>
          <dd class="font-mono text-mono-md">{{ settings?.sip?.domainId || '—' }}</dd>
        </div>
        <div class="flex flex-col gap-gutter-xs">
          <dt class="font-label text-label-sm text-light-on-surface-variant">SIP 信令接入端口</dt>
          <dd class="font-mono text-mono-md">{{ settings?.sip?.endpoint || '—' }}</dd>
        </div>
        <div class="flex flex-col gap-gutter-xs">
          <dt class="font-label text-label-sm text-light-on-surface-variant">租户设备注册鉴权密钥</dt>
          <dd class="flex items-center gap-gutter-sm">
            <span class="font-mono text-mono-md">{{ settings?.sip?.secretMasked || '—' }}</span>
            <UiButton
              v-if="settings"
              variant="ghost"
              icon="content_copy"
              icon-only
              aria-label="复制密钥"
              @click="copySecret"
            />
          </dd>
        </div>
      </dl>
    </UiCard>

    <!-- 告警推送渠道 -->
    <UiCard class="flex flex-col gap-gutter-md">
      <UiTypography variant="title-md">异常告警推送渠道</UiTypography>
      <div class="flex items-center justify-between">
        <div class="flex flex-col">
          <UiTypography variant="body-md">WebSocket 实时弹窗提醒</UiTypography>
          <UiTypography variant="label-sm" tone="outline">
            Web 控制台在线时立即弹出离线或人形告警
          </UiTypography>
        </div>
        <el-switch v-model="form.wsPopup" :disabled="!settings" />
      </div>
      <div class="flex items-center justify-between">
        <div class="flex flex-col">
          <UiTypography variant="body-md">微信服务通知推送</UiTypography>
          <UiTypography variant="label-sm" tone="outline">
            设备离线超过 3 分钟自动向店长发送模板消息
          </UiTypography>
        </div>
        <el-switch v-model="form.wechatTemplate" :disabled="!settings" />
      </div>
    </UiCard>

    <!-- 云端录像与存储策略 -->
    <UiCard class="flex flex-col gap-gutter-md">
      <UiTypography variant="title-md">云端录像与存储策略</UiTypography>
      <div class="flex flex-col gap-gutter-sm">
        <UiTypography variant="label-lg" tone="on-surface-variant">默认录像模式</UiTypography>
        <el-radio-group v-model="form.recordMode" :disabled="!settings">
          <el-radio value="continuous">24 小时连续云端切片 (H.265)</el-radio>
          <el-radio value="motion">仅移动侦测 / 营业时段录像</el-radio>
        </el-radio-group>
      </div>
      <div class="flex items-center justify-between">
        <div class="flex flex-col">
          <UiTypography variant="body-md">空间满时自动循环覆盖</UiTypography>
          <UiTypography variant="label-sm" tone="outline">
            达到 {{ settings?.storage?.quotaTb ?? '—' }} TB 上限时自动清理最早日期切片
          </UiTypography>
        </div>
        <el-switch v-model="form.autoOverwrite" :disabled="!settings" />
      </div>
    </UiCard>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../components/PageHeader.vue'
import StatusPill from '../components/StatusPill.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiTypography from '../components/ui/UiTypography.vue'
import {
  getCurrentTenant, getMe, changePassword,
  getTenantSettings, updateTenantSettings, rotateGb28181Secret
} from '../api'

// 系统设置与安全（原型 10）。
// 四组中只有「修改登录密码」有真实后端接口（POST /api/auth/password）；
// GB28181 密钥、推送渠道、录像策略后端暂无接口，real 模式下 settings 为 null，
// 相关控件置灰并提示「系统设置接口后端尚未提供」。

const settings = ref(null)
const tenant = ref(null)
const me = ref(null)
const saving = ref(false)
const rotating = ref(false)
const changing = ref(false)
const pwd = reactive({ oldPassword: '', newPassword: '' })
const form = reactive({
  wechatQuickLogin: true,
  wsPopup: true,
  wechatTemplate: true,
  recordMode: 'continuous',
  autoOverwrite: true
})

const subtitle = computed(() =>
  `配置 ${tenant.value?.tenantName || '当前租户'}（${tenant.value?.tenantCode || '—'}）的账号安全、GB28181 接入密钥与实时告警推送偏好`)

async function load() {
  try {
    const [t, u] = await Promise.all([getCurrentTenant(), getMe()])
    tenant.value = t.data || null
    me.value = u.data || null
  } catch (e) {
    ElMessage.error(e?.msg || '加载租户信息失败')
  }
  try {
    const s = await getTenantSettings()
    settings.value = s.data || null
    if (settings.value) {
      form.wechatQuickLogin = settings.value.wechatQuickLogin
      form.wsPopup = settings.value.notify.wsPopup
      form.wechatTemplate = settings.value.notify.wechatTemplate
      form.recordMode = settings.value.storage.recordMode
      form.autoOverwrite = settings.value.storage.autoOverwrite
    }
  } catch {
    settings.value = null
  }
}

async function save() {
  saving.value = true
  try {
    await updateTenantSettings({ ...form })
    ElMessage.success('已保存账号安全、告警推送与云存策略')
  } catch (e) {
    ElMessage.warning(e?.msg || '保存失败')
  } finally {
    saving.value = false
  }
}

async function rotate() {
  rotating.value = true
  try {
    const r = await rotateGb28181Secret()
    if (settings.value) {
      settings.value.sip.secretMasked = r.data?.secretMasked || settings.value.sip.secretMasked
    }
    ElMessage.success('已生成新的 GB28181 设备注册鉴权密钥')
  } catch (e) {
    ElMessage.warning(e?.msg || '重置失败')
  } finally {
    rotating.value = false
  }
}

async function copySecret() {
  try {
    await navigator.clipboard.writeText(settings.value?.sip?.secretMasked || '')
    ElMessage.success('已复制租户接入密钥到剪贴板')
  } catch {
    ElMessage.warning('浏览器不支持剪贴板写入')
  }
}

async function changePwd() {
  if (!pwd.oldPassword || !pwd.newPassword) {
    ElMessage.warning('请填写原密码与新密码')
    return
  }
  changing.value = true
  try {
    await changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码已更新，请重新登录')
    // 后端改密会自增 token_version 并清空 refresh_jti，旧令牌立即失效
    localStorage.removeItem('token')
    location.href = '/login'
  } catch (e) {
    ElMessage.error(e?.msg || '修改失败')
  } finally {
    changing.value = false
  }
}

onMounted(load)
</script>
