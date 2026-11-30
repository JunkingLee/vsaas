<template>
  <div>
    <div class="page-hd"><div><h2>账号设置</h2><p>当前登录信息</p></div></div>
    <div class="page-card" style="max-width:480px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="用户名">{{ username }}</el-descriptions-item>
        <el-descriptions-item label="用户 ID">{{ userId }}</el-descriptions-item>
        <el-descriptions-item label="租户 ID">{{ tenantId }}</el-descriptions-item>
      </el-descriptions>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
const username = computed(() => localStorage.getItem('username') || '-')
const userId = computed(() => localStorage.getItem('userId') || '-')
const tenantId = computed(() => localStorage.getItem('tenantId') || '-')
</script>
