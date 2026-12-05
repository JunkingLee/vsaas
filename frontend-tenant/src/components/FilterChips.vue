<template>
  <div class="flex items-center gap-gutter-sm overflow-x-auto">
    <button
      v-for="opt in options"
      :key="String(opt.value)"
      type="button"
      :class="[
        'inline-flex items-center gap-gutter-xs px-gutter-md py-gutter-sm rounded-full font-label text-label-lg shrink-0',
        'transition-colors duration-state-change ease-state-change',
        isActive(opt)
          ? 'bg-light-primary text-light-on-primary'
          : 'bg-light-surface-container-low text-light-on-surface-variant hover:bg-light-surface-container'
      ]"
      @click="toggle(opt)"
    >
      <span>{{ opt.label }}</span>
      <span v-if="opt.count != null" class="tabular-nums opacity-80">{{ opt.count }}</span>
    </button>
  </div>
</template>

<script setup>
// 筛选胶囊。原型 04 的门店筛选 + 「仅看异常」，原型 mobile/02 的「全部 / 在线 / 异常」。
// 规格：筛选胶囊使用全圆角（rounded-full）。
const props = defineProps({
  options: { type: Array, required: true }, // [{ label, value, count? }]
  modelValue: { type: [String, Number, Array], default: null },
  multiple: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue'])

const isActive = (opt) => (props.multiple
  ? (props.modelValue || []).includes(opt.value)
  : props.modelValue === opt.value)

function toggle(opt) {
  if (!props.multiple) {
    emit('update:modelValue', opt.value)
    return
  }
  const cur = [...(props.modelValue || [])]
  const i = cur.indexOf(opt.value)
  if (i >= 0) cur.splice(i, 1)
  else cur.push(opt.value)
  emit('update:modelValue', cur)
}
</script>
