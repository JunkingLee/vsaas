<template>
  <div
    class="relative flex items-center w-64 bg-light-surface-container-lowest border border-light-outline-variant rounded overflow-hidden focus-within:ring-2 focus-within:ring-light-secondary"
  >
    <input
      :value="modelValue"
      type="search"
      :placeholder="placeholder"
      class="w-full bg-transparent border-0 py-2 pl-3 pr-9 font-body text-body-md text-light-on-surface placeholder:text-light-on-surface-variant focus:ring-0 focus:outline-none"
      @input="$emit('update:modelValue', $event.target.value)"
      @keydown.enter="$emit('submit', modelValue)"
    />
    <span class="absolute right-2 inline-flex items-center justify-center text-light-on-surface-variant pointer-events-none">
      <span class="material-symbols-outlined text-title-lg">search</span>
    </span>
    <ul
      v-if="suggestions.length && modelValue"
      class="absolute left-0 right-0 top-full z-20 mt-1 bg-light-surface-container-lowest border border-light-outline-variant rounded shadow-[0_4px_16px_rgba(26,28,27,0.08)] max-h-60 overflow-auto"
    >
      <li
        v-for="s in suggestions"
        :key="s"
        class="px-3 py-2 font-body text-body-md text-light-on-surface hover:bg-light-surface-container-low cursor-pointer"
        @mousedown.prevent="$emit('select', s)"
      >
        {{ s }}
      </li>
    </ul>
  </div>
</template>

<script setup>
// 设计系统 Components 一节的 Searchbar（searchbar-standard / searchbar-with-suggestions）。
// 规格：输入框使用 10px 圆角（rounded-DEFAULT），聚焦态 2px secondary 描边。
defineProps({
  modelValue: { type: String, default: '' },
  placeholder: { type: String, default: '搜索' },
  suggestions: { type: Array, default: () => [] }
})
defineEmits(['update:modelValue', 'submit', 'select'])
</script>
