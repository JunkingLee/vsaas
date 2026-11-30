<template>
  <div class="ops-card">
    <h3 style="margin:0 0 12px;font-size:15px">系统状态</h3>
    <el-descriptions :column="1" border>
      <el-descriptions-item label="API">请配置监控探针 /actuator/health</el-descriptions-item>
      <el-descriptions-item label="SRS">默认 :1935 / :8080 / :1985</el-descriptions-item>
      <el-descriptions-item label="PostgreSQL">:5432</el-descriptions-item>
      <el-descriptions-item label="MinIO">:9000</el-descriptions-item>
      <el-descriptions-item label="说明">完整中间件探活可后续接入 Prometheus</el-descriptions-item>
    </el-descriptions>
  </div>
</template>
