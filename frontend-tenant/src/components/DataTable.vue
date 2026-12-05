<template>
  <div
    class="bg-light-surface-container-lowest border border-light-outline-variant rounded-md overflow-hidden shadow-[0_1px_3px_rgba(26,28,27,0.04)]"
  >
    <el-table
      v-loading="loading"
      :data="data"
      :row-key="rowKey"
      class="w-full"
      @row-click="$emit('row-click', $event)"
    >
      <el-table-column
        v-for="col in columns"
        :key="col.prop"
        :prop="col.prop"
        :label="col.label"
        :width="col.width"
        :align="col.align || 'left'"
      >
        <template #default="{ row }">
          <slot :name="col.prop" :row="row">{{ row[col.prop] }}</slot>
        </template>
      </el-table-column>
      <template #empty>
        <!-- 设计系统：空状态需明确给出原因与下一步建议 -->
        <div class="flex flex-col items-center gap-gutter-sm py-gutter-xl">
          <span class="material-symbols-outlined text-[32px] text-light-outline">{{ emptyIcon }}</span>
          <UiTypography variant="body-md" tone="on-surface-variant">{{ emptyText }}</UiTypography>
          <UiTypography v-if="emptyHint" variant="label-sm" tone="outline">{{ emptyHint }}</UiTypography>
        </div>
      </template>
    </el-table>
  </div>
</template>

<script setup>
import UiTypography from './ui/UiTypography.vue'

// el-table 封装：细分割线、16px 圆角卡片容器、带原因与建议的空状态。
// 表格主题由 styles/element.css 的 CSS 变量覆盖对齐设计系统。
defineProps({
  columns: { type: Array, required: true }, // [{ prop, label, width?, align? }]
  data: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  rowKey: { type: String, default: 'id' },
  emptyIcon: { type: String, default: 'inbox' },
  emptyText: { type: String, default: '暂无数据' },
  emptyHint: { type: String, default: '' }
})
defineEmits(['row-click'])
</script>
