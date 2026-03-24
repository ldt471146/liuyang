<template>
  <header class="header-bar panel-card">
    <div>
      <div class="header-bar__eyebrow">城市交通协同运营平台</div>
      <h1 class="header-bar__title">{{ pageTitle }}</h1>
    </div>
    <div class="header-bar__tools">
      <div class="header-bar__time">{{ nowLabel }}</div>
      <div class="header-bar__user">
        <span class="header-bar__name">{{ authStore.nickname }}</span>
        <span class="header-bar__role">{{ authStore.profile?.roleName ?? '未登录' }}</span>
      </div>
      <el-button plain @click="handleLogout">退出登录</el-button>
    </div>
  </header>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const pageTitle = computed(() => String(route.meta.title ?? '控制台'))
const nowLabel = computed(() =>
  new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  }).format(new Date())
)

async function handleLogout() {
  await authStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.header-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 20px 24px;
}

.header-bar__eyebrow {
  font-size: 12px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: var(--text-secondary);
}

.header-bar__title {
  margin: 8px 0 0;
  font-family: 'Rajdhani', sans-serif;
  font-size: 34px;
  line-height: 1;
}

.header-bar__tools {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.header-bar__time,
.header-bar__user {
  padding: 10px 14px;
  border-radius: 14px;
  background: var(--surface-muted);
  border: 1px solid rgba(132, 146, 174, 0.14);
}

.header-bar__user {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.header-bar__name {
  font-weight: 600;
}

.header-bar__role,
.header-bar__time {
  color: var(--text-secondary);
  font-size: 12px;
}

@media (max-width: 960px) {
  .header-bar {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
