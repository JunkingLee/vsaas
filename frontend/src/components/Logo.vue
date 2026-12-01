<template>
  <svg :width="size" :height="size" viewBox="0 0 32 32" role="img" aria-label="VSaaS">
    <rect width="32" height="32" rx="7" fill="#223140" />
    <circle cx="16" cy="16" r="8" fill="none" stroke="#3fb8c2" stroke-width="2.5" />
    <circle cx="16" cy="16" r="3" fill="#e0372a" />
  </svg>
</template>
<script setup>
defineProps({ size: { type: Number, default: 28 } })
</script>
