<template>
  <div>
    <div class="page-hd"><div><h2>我的账单</h2><p>本租户计费账单</p></div></div>
    <div class="page-card">
      <el-table :data="list" v-loading="loading">
        <el-table-column prop="billMonth" label="账期" />
        <el-table-column prop="amount" label="金额" />
        <el-table-column label="状态">
          <template #default="{ row }">
            <el-tag size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getBillList } from '../api'
const list = ref([])
const loading = ref(false)
onMounted(async () => {
  loading.value = true
  try {
    const res = await getBillList({ page: 1, size: 20 })
    const d = res.data || {}
    list.value = d.records || d.list || []
  } catch (e) { list.value = [] }
  finally { loading.value = false }
})
</script>
