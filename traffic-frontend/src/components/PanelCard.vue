<template>
  <section class="panel-card panel-card-wrap">
    <header v-if="title || description || $slots.header" class="panel-card__header">
      <div>
        <h3 v-if="title" class="panel-card__title">{{ title }}</h3>
        <p v-if="description" class="panel-card__desc">{{ description }}</p>
      </div>
      <slot name="header" />
    </header>
    <div>
      <slot />
    </div>
  </section>
</template>

<script setup lang="ts">
defineProps<{
  title?: string
  description?: string
}>()
</script>

<style scoped>
.panel-card-wrap {
  padding: 24px;
}
</style>
