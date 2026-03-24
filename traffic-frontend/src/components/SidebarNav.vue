<template>
  <el-menu
    class="sidebar-menu"
    :default-active="route.path"
    router
    unique-opened
  >
    <template v-for="item in menus" :key="item.id">
      <el-sub-menu v-if="item.children?.length" :index="item.path || String(item.id)">
        <template #title>
          <component :is="resolveIcon(item.icon)" class="sidebar-menu__icon" />
          <span>{{ item.name }}</span>
        </template>
        <el-menu-item v-for="child in item.children" :key="child.id" :index="child.path">
          <component :is="resolveIcon(child.icon)" class="sidebar-menu__icon" />
          <span>{{ child.name }}</span>
        </el-menu-item>
      </el-sub-menu>
      <el-menu-item v-else :index="item.path">
        <component :is="resolveIcon(item.icon)" class="sidebar-menu__icon" />
        <span>{{ item.name }}</span>
      </el-menu-item>
    </template>
  </el-menu>
</template>

<script setup lang="ts">
import { Bell, CollectionTag, Connection, Menu, Monitor, Setting, User, Van } from '@element-plus/icons-vue'
import { computed } from 'vue'
import { useRoute } from 'vue-router'

import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const authStore = useAuthStore()

const iconMap = {
  Monitor,
  Setting,
  User,
  CollectionTag,
  Menu,
  Connection,
  Van,
  Bell
}

const menus = computed(() => authStore.menus.filter((item) => item.visible === 1))

function resolveIcon(icon?: string) {
  if (!icon) return Monitor
  return iconMap[icon as keyof typeof iconMap] ?? Monitor
}
</script>

<style scoped>
.sidebar-menu {
  border-right: none;
  background: transparent;
}

.sidebar-menu :deep(.el-menu-item),
.sidebar-menu :deep(.el-sub-menu__title) {
  margin-bottom: 6px;
  border-radius: 16px;
  color: var(--text-primary);
}

.sidebar-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(135deg, rgba(99, 102, 241, 0.14), rgba(14, 165, 233, 0.1));
  color: var(--accent);
  font-weight: 600;
}

.sidebar-menu :deep(.el-menu-item:hover),
.sidebar-menu :deep(.el-sub-menu__title:hover) {
  background: rgba(99, 102, 241, 0.08);
}

.sidebar-menu__icon {
  width: 16px;
  margin-right: 10px;
}
</style>
