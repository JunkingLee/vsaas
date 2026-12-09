<template>
  <div class="flex flex-col gap-gutter-lg">
    <!-- 步骤指示 -->
    <ol class="flex items-center gap-gutter-sm">
      <li v-for="(s, i) in steps" :key="s" class="flex items-center gap-gutter-sm">
        <span
          :class="[
            'w-6 h-6 rounded-full flex items-center justify-center font-label text-label-sm tabular-nums',
            step > i ? 'bg-light-primary text-light-on-primary' : 'bg-light-surface-container text-light-on-surface-variant'
          ]"
        >
          {{ i + 1 }}
        </span>
        <span
          class="font-label text-label-lg"
          :class="step > i ? 'text-light-on-surface' : 'text-light-on-surface-variant'"
        >
          {{ s }}
        </span>
        <span v-if="i < steps.length - 1" class="w-6 h-px bg-light-outline-variant" />
      </li>
    </ol>

    <!-- 第 1 步：注册企业账号 -->
    <template v-if="step === 1">
      <div class="flex flex-col gap-gutter-xs">
        <UiTypography variant="headline-lg" as="h2">创建您的企业视频云工作区</UiTypography>
        <UiTypography variant="body-md" tone="on-surface-variant">
          无需等待人工审核，注册后即可分配独立租户编码并接入门店摄像机。
        </UiTypography>
      </div>

      <div class="flex flex-col gap-gutter-md">
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">企业 / 连锁品牌名称</span>
          <el-input v-model="form.companyName" placeholder="例如 青柠鲜茶连锁集团" />
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">管理员手机号</span>
          <el-input v-model="form.phone" placeholder="请输入手机号" />
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">短信验证码</span>
          <div class="flex items-center gap-gutter-sm">
            <el-input v-model="form.smsCode" placeholder="6 位验证码" class="flex-1" />
            <UiButton variant="secondary" :disabled="cooldown > 0" :loading="sending" @click="sendCode">
              {{ cooldown > 0 ? `${cooldown}s 后重发` : '获取验证码' }}
            </UiButton>
          </div>
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">设置登录密码</span>
          <el-input
            v-model="form.password"
            type="password"
            show-password
            placeholder="至少 10 位，同时包含字母和数字"
          />
          <UiTypography variant="label-sm" tone="outline">
            后端要求 10-72 位，同时包含字母和数字
          </UiTypography>
        </label>
      </div>

      <UiCard class="flex flex-col gap-gutter-xs">
        <UiTypography variant="title-md">自动预分配资源</UiTypography>
        <ul class="flex flex-col gap-gutter-xs pl-4 list-disc">
          <li class="font-body text-body-md text-light-on-surface-variant">
            专属租户编码：<span class="font-mono text-mono-md">{{ preview.tenantCode }}</span>
          </li>
          <li class="font-body text-body-md text-light-on-surface-variant">独立 MinIO 云端录像存储桶</li>
          <li class="font-body text-body-md text-light-on-surface-variant">GB28181 信令域与接入鉴权密钥</li>
          <li class="font-body text-body-md text-light-on-surface-variant">Web 控制台 + 微信小程序双端权限</li>
        </ul>
        <UiTypography variant="label-sm" tone="outline">新企业首次注册支持 7 天免费体验 8 路通道</UiTypography>
      </UiCard>

      <UiButton block icon="arrow_forward" @click="goStep2">下一步：选择订阅套餐</UiButton>
    </template>

    <!-- 第 2 步：选择订阅套餐 -->
    <template v-else-if="step === 2">
      <div class="flex flex-col gap-gutter-xs">
        <UiTypography variant="headline-lg" as="h2">选择适合门店规模的订阅套餐</UiTypography>
        <UiTypography variant="body-md" tone="on-surface-variant">
          支持按摄像机路数弹性增减，开通后随时可在控制台升级。
        </UiTypography>
      </div>

      <div class="flex items-center gap-gutter-sm">
        <UiTypography variant="label-lg" tone="on-surface-variant">接入路数：</UiTypography>
        <UiButton
          variant="ghost"
          icon="remove"
          icon-only
          aria-label="减少路数"
          @click="channels = Math.max(1, channels - 1)"
        />
        <span class="font-mono text-mono-md tabular-nums w-12 text-center">{{ channels }}</span>
        <UiButton variant="ghost" icon="add" icon-only aria-label="增加路数" @click="channels += 1" />
        <span class="font-label text-label-sm text-light-on-surface-variant">路</span>
      </div>

      <div class="flex flex-col gap-gutter-sm">
        <UiCard
          v-for="p in plans"
          :key="p.key"
          variant="interactive"
          :class="selected === p.key ? '!border-light-primary ring-1 ring-light-primary' : ''"
          @click="selected = p.key"
        >
          <div class="flex items-start justify-between gap-gutter-md">
            <div class="flex flex-col gap-gutter-xs">
              <div class="flex items-center gap-gutter-sm">
                <UiTypography variant="title-md">{{ p.name }}</UiTypography>
                <UiBadge v-if="p.recommended" tone="primary">推荐</UiBadge>
              </div>
              <UiTypography variant="body-md" tone="on-surface-variant">{{ p.features }}</UiTypography>
            </div>
            <div class="flex flex-col items-end shrink-0">
              <span class="font-display text-headline-md text-light-on-surface tabular-nums">¥{{ p.price }}</span>
              <span class="font-label text-label-sm text-light-on-surface-variant">{{ p.unit }}</span>
            </div>
          </div>
        </UiCard>
      </div>

      <UiCard class="flex items-center justify-between">
        <UiTypography variant="body-md" tone="on-surface-variant">首月预估费用：</UiTypography>
        <span class="font-display text-headline-md text-light-on-surface tabular-nums">¥{{ estimate }} / 月</span>
      </UiCard>

      <div class="flex items-center gap-gutter-sm">
        <UiButton variant="ghost" icon="arrow_back" @click="step = 1">上一步</UiButton>
        <UiButton block icon="arrow_forward" @click="step = 3">下一步：确认支付</UiButton>
      </div>
    </template>

    <!-- 第 3 步：支付与初始化 -->
    <template v-else>
      <div class="flex flex-col gap-gutter-xs">
        <UiTypography variant="headline-lg" as="h2">确认订单并开通工作区</UiTypography>
        <UiTypography variant="body-md" tone="on-surface-variant">
          支付完成后系统将秒级自动创建企业工作区并下发接入密钥。
        </UiTypography>
      </div>

      <UiCard class="flex flex-col gap-gutter-sm">
        <UiTypography variant="title-md">订阅订单摘要</UiTypography>
        <dl class="flex flex-col gap-gutter-xs">
          <div class="flex justify-between gap-gutter-md">
            <dt class="font-body text-body-md text-light-on-surface-variant">企业名称</dt>
            <dd class="font-body text-body-md">{{ form.companyName }}</dd>
          </div>
          <div class="flex justify-between gap-gutter-md">
            <dt class="font-body text-body-md text-light-on-surface-variant">租户编码</dt>
            <dd class="font-mono text-mono-md">{{ preview.tenantCode }}</dd>
          </div>
          <div class="flex justify-between gap-gutter-md">
            <dt class="font-body text-body-md text-light-on-surface-variant">接入路数</dt>
            <dd class="font-mono text-mono-md tabular-nums">{{ channels }} 路</dd>
          </div>
          <div class="flex justify-between gap-gutter-md">
            <dt class="font-body text-body-md text-light-on-surface-variant">首月预估费用</dt>
            <dd class="font-mono text-mono-md tabular-nums">¥{{ estimate }}</dd>
          </div>
        </dl>
      </UiCard>

      <UiButton block icon="check_circle" :loading="submitting" @click="submit">确认支付并开通</UiButton>
      <UiButton variant="ghost" icon="arrow_back" @click="step = 2">上一步</UiButton>
    </template>

    <UiTypography variant="body-md" tone="on-surface-variant">
      已有租户账号？<RouterLink to="/login" class="text-light-primary hover:underline">直接登录</RouterLink>
    </UiTypography>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import UiTypography from '../components/ui/UiTypography.vue'
import UiButton from '../components/ui/UiButton.vue'
import UiCard from '../components/ui/UiCard.vue'
import UiBadge from '../components/ui/UiBadge.vue'
import { register, sendSmsCode, getRegisterPlans } from '../api'
import { registerPreview } from '../mock/settings.js'

// 企业自助注册与订阅开通（原型 02）。
// register / sendSmsCode 走真实后端（POST /api/auth/register、/api/auth/sms/send）。
// 后端当前是「注册即开通 7 天试用」，不接支付：第 2 步选中的套餐与估价仅作展示，
// 实际绑定的是 basic 套餐（10 路 / 100GB / 7 天）。

const router = useRouter()
const steps = ['注册企业账号', '选择订阅套餐', '支付与初始化']
const step = ref(1)
const form = reactive({ companyName: '', phone: '', smsCode: '', password: '' })
const channels = ref(registerPreview.channels)
const selected = ref('pro')
const plans = ref([])
const preview = registerPreview
const sending = ref(false)
const submitting = ref(false)
const cooldown = ref(0)
let timer = null

const selectedPlan = computed(() => plans.value.find((p) => p.key === selected.value))
const estimate = computed(() => (selectedPlan.value ? selectedPlan.value.price * channels.value : 0))

getRegisterPlans()
  .then((r) => { plans.value = r.data || [] })
  .catch(() => { plans.value = [] })

function goStep2() {
  if (!form.companyName || !form.phone || !form.smsCode || !form.password) {
    ElMessage.warning('请填写完整的企业名称、手机号、验证码与密码')
    return
  }
  step.value = 2
}

async function sendCode() {
  if (!form.phone) {
    ElMessage.warning('请先填写管理员手机号')
    return
  }
  sending.value = true
  try {
    await sendSmsCode({ phone: form.phone, purpose: 'register' })
    ElMessage.success(`验证码已发送至 ${form.phone}`)
    cooldown.value = 60
    timer = setInterval(() => {
      cooldown.value -= 1
      if (cooldown.value <= 0) clearInterval(timer)
    }, 1000)
  } catch (e) {
    ElMessage.error(e?.msg || '发送失败')
  } finally {
    sending.value = false
  }
}

async function submit() {
  submitting.value = true
  try {
    await register({
      tenantName: form.companyName,
      adminPhone: form.phone,
      code: form.smsCode,
      adminPassword: form.password,
      channels: channels.value
    })
    ElMessage.success('工作区已开通，请登录')
    router.push('/login')
  } catch (e) {
    ElMessage.error(e?.msg || '开通失败')
  } finally {
    submitting.value = false
  }
}

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>
