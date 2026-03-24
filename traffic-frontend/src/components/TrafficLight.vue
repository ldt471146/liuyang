<template>
  <div class="traffic-light">
    <span class="traffic-light__lamp" :class="state === 'RED' ? 'is-active is-red' : 'is-red'"></span>
    <span class="traffic-light__lamp" :class="state === 'YELLOW' ? 'is-active is-yellow' : 'is-yellow'"></span>
    <span class="traffic-light__lamp" :class="state === 'GREEN' ? 'is-active is-green' : 'is-green'"></span>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  state: 'RED' | 'YELLOW' | 'GREEN'
}>()
</script>

<style scoped>
.traffic-light {
  display: inline-flex;
  gap: 8px;
  padding: 8px 10px;
  border-radius: 999px;
  background: #0f172a;
}

.traffic-light__lamp {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  opacity: 0.24;
}

.is-red {
  background: #ef4444;
}

.is-yellow {
  background: #f59e0b;
}

.is-green {
  background: #22c55e;
}

.is-active {
  opacity: 1;
  box-shadow: 0 0 12px currentColor;
}
</style>
