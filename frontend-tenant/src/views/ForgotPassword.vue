<template>
  <div class="flex flex-col gap-gutter-lg">
    <RouterLink
      to="/login"
      class="inline-flex items-center gap-gutter-xs font-label text-label-lg text-light-primary hover:underline"
    >
      <span class="material-symbols-outlined text-title-lg">arrow_back</span>返回登录
    </RouterLink>

    <template v-if="!done">
      <div class="flex flex-col gap-gutter-xs">
        <UiTypography variant="headline-lg" as="h2">重置登录密码</UiTypography>
        <UiTypography variant="body-md" tone="on-surface-variant">
          通过绑定手机号验证身份后，即可设置新密码并恢复控制台访问。
        </UiTypography>
      </div>

      <div class="flex flex-col gap-gutter-md">
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">企业租户编码</span>
          <el-input v-model="form.tenantCode" placeholder="例如 TENANT-1042" />
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">绑定手机号</span>
          <el-input v-model="form.phone" placeholder="请输入绑定手机号" />
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">短信验证码</span>
          <div class="flex items-center gap-gutter-sm">
            <el-input v-model="form.smsCode" placeholder="6 位验证码" class="flex-1" />
            <UiButton variant="secondary" :disabled="cooldown > 0" :loading="sending" @click="sendCode">
              {{ cooldown > 0 ? `${cooldown}s 后重发` : '发送验证码' }}
            </UiButton>
          </div>
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg">设置新密码（10 位以上含字母与数字）</span>
          <el-input v-model="form.newPassword" type="password" show-password />
        </label>
      </div>

      <UiButton block icon="lock_reset" :loading="submitting" @click="submit">确认重置并重新登录</UiButton>
    </template>

    <template v-else>
      <div class="flex flex-col items-center gap-gutter-md py-gutter-xl">
        <span class="material-symbols-outlined text-[48px] text-success">check_circle</span>
        <UiTypography variant="headline-md">操作成功</UiTypography>
        <UiTypography variant="body-md" tone="on-surface-variant">密码已重置，正在返回登录页...</UiTypography>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, reactive, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import UiTypography from '../components/ui/UiTypography.vue'
import UiButton from '../components/ui/UiButton.vue'
import { sendSmsCode, resetPassword } from '../api'

// 找回与重置密码（原型 03）。
// 走真实后端：POST /api/auth/sms/send（purpose=reset）与 POST /api/auth/password/reset。
// 租户编码可选；手机号在多个租户下重复时后端会要求补填。

const router = useRouter()
const form = reactive({ tenantCode: '', phone: '', smsCode: '', newPassword: '' })
const sending = ref(false)
const submitting = ref(false)
const cooldown = ref(0)
const done = ref(false)
let timer = null

async function sendCode() {
  if (!form.phone) {
    ElMessage.warning('请先填写绑定手机号')
    return
  }
  sending.value = true
  try {
    await sendSmsCode({ phone: form.phone, purpose: 'reset' })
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
  if (!form.tenantCode || !form.phone || !form.smsCode || !form.newPassword) {
    ElMessage.warning('请填写完整信息')
    return
  }
  submitting.value = true
  try {
    await resetPassword({
      tenantCode: form.tenantCode,
      phone: form.phone,
      code: form.smsCode,
      newPassword: form.newPassword
    })
    done.value = true
    setTimeout(() => router.push('/login'), 1500)
  } catch (e) {
    ElMessage.error(e?.msg || '重置失败')
  } finally {
    submitting.value = false
  }
}

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>
