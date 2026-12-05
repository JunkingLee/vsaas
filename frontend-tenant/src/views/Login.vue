<template>
  <div class="flex flex-col gap-gutter-lg">
    <div class="flex flex-col gap-gutter-xs">
      <UiTypography variant="headline-lg" as="h2">登录工作台</UiTypography>
      <UiTypography variant="body-md" tone="on-surface-variant">
        输入租户账号与密码以进入视频监控管理后台
      </UiTypography>
    </div>

    <form class="flex flex-col gap-gutter-md" @submit.prevent="submit">
      <label class="flex flex-col gap-gutter-xs">
        <span class="font-label text-label-lg text-light-on-surface">租户企业编码（可选）</span>
        <el-input v-model="form.tenantCode" placeholder="例如 TENANT-1042" autocomplete="organization" />
      </label>

      <label class="flex flex-col gap-gutter-xs">
        <span class="font-label text-label-lg text-light-on-surface">账号或手机号</span>
        <el-input v-model="form.username" placeholder="请输入账号或手机号" autocomplete="username" />
      </label>

      <label class="flex flex-col gap-gutter-xs">
        <span class="font-label text-label-lg text-light-on-surface">登录密码</span>
        <el-input
          v-model="form.password"
          type="password"
          show-password
          placeholder="请输入登录密码"
          autocomplete="current-password"
        />
      </label>

      <div class="flex items-center justify-between">
        <el-checkbox v-model="form.remember">7 天内保持登录</el-checkbox>
        <RouterLink to="/forgot-password" class="font-label text-label-lg text-light-primary hover:underline">
          忘记密码？
        </RouterLink>
      </div>

      <UiButton type="submit" block :loading="loading" icon="login">登录管理控制台</UiButton>
    </form>

    <div class="flex flex-col gap-gutter-sm">
      <UiTypography variant="label-sm" tone="outline">其他登录方式</UiTypography>
      <div class="flex items-center gap-gutter-sm">
        <!-- 后端无微信扫码与企业 SSO 接口，置灰保留视觉 -->
        <UiButton variant="ghost" icon="qr_code_2" disabled>微信扫码</UiButton>
        <UiButton variant="ghost" icon="corporate_fare" disabled>企业 SSO</UiButton>
      </div>
      <UiTypography variant="body-md" tone="on-surface-variant">
        还没有企业工作区？
        <RouterLink to="/register" class="text-light-primary hover:underline">免费注册并订阅开通</RouterLink>
      </UiTypography>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import UiTypography from '../components/ui/UiTypography.vue'
import UiButton from '../components/ui/UiButton.vue'
import { login } from '../api'

const router = useRouter()
const loading = ref(false)
const form = reactive({ tenantCode: '', username: '', password: '', remember: true })

async function submit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请填写账号与密码')
    return
  }
  loading.value = true
  try {
    const res = await login({
      tenantCode: form.tenantCode || undefined,
      username: form.username,
      password: form.password
    })
    const d = res.data || {}
    // utils/request.js 的请求拦截器读取 token / tenantId / userId 三个键
    localStorage.setItem('token', d.accessToken || d.token || '')
    if (d.refreshToken) localStorage.setItem('refreshToken', d.refreshToken)
    localStorage.setItem('tenantId', String(d.tenantId ?? ''))
    localStorage.setItem('userId', String(d.userId ?? ''))
    localStorage.setItem('username', d.username || form.username)
    router.push('/home')
  } catch (e) {
    ElMessage.error(e?.msg || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>
