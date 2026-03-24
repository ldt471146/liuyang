<template>
  <div class="stat-tile" :class="`stat-tile--${tone}`">
    <div class="stat-tile__label">{{ label }}</div>
    <div class="stat-tile__value">{{ value }}</div>
    <div class="stat-tile__foot">{{ helper }}</div>
  </div>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    label: string
    value: string | number
    helper: string
    tone?: 'primary' | 'sky' | 'emerald'
  }>(),
  {
    tone: 'primary'
  }
)
</script>

<style scoped>
.stat-tile {
  padding: 18px 20px;
  border-radius: 18px;
  border: 1px solid rgba(132, 146, 174, 0.14);
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(247, 250, 255, 0.94));
}

.stat-tile__label {
  font-size: 13px;
  color: var(--text-secondary);
}

.stat-tile__value {
  margin-top: 12px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 38px;
  font-weight: 700;
  line-height: 1;
}

.stat-tile__foot {
  margin-top: 14px;
  font-size: 12px;
  color: var(--text-secondary);
}

.stat-tile--primary .stat-tile__value {
  color: #4f46e5;
}

.stat-tile--sky .stat-tile__value {
  color: #0284c7;
}

.stat-tile--emerald .stat-tile__value {
  color: #059669;
}
</style>
