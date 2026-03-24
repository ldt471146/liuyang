<template>
  <div class="page-shell governance-page">
    <section class="governance-hero panel-card">
      <div class="governance-hero__copy">
        <span class="governance-hero__eyebrow">导航治理</span>
        <h2>菜单管理</h2>
        <p>维护平台导航树、页面路由与权限编码，确保不同角色能够进入正确页面并看到正确功能。</p>
      </div>

      <div class="governance-hero__summary">
        <article>
          <span>节点总数</span>
          <strong>{{ totalMenuCount }}</strong>
        </article>
        <article>
          <span>一级目录</span>
          <strong>{{ rootMenuCount }}</strong>
        </article>
        <article>
          <span>隐藏节点</span>
          <strong>{{ hiddenMenuCount }}</strong>
        </article>
        <article>
          <span>结构模式</span>
          <strong>树形导航</strong>
        </article>
      </div>
    </section>

    <PanelCard title="导航结构" description="维护菜单层级、页面路由、权限编码与显示状态">
      <div class="table-toolbar">
        <div class="table-toolbar__actions">
          <el-button @click="loadMenus">刷新</el-button>
        </div>
        <div class="table-toolbar__actions">
          <el-button type="primary" @click="openCreate">新增菜单</el-button>
        </div>
      </div>

      <el-table
        :data="menuTree"
        row-key="id"
        default-expand-all
        stripe
        class="menu-table"
        :tree-props="{ children: 'children' }"
      >
        <el-table-column prop="name" label="菜单名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="path" label="路由路径" min-width="220" show-overflow-tooltip />
        <el-table-column prop="component" label="组件路径" min-width="220" show-overflow-tooltip />
        <el-table-column prop="permissionCode" label="权限编码" min-width="200" show-overflow-tooltip />
        <el-table-column prop="menuType" label="类型" width="120" />
        <el-table-column label="显示" width="100">
          <template #default="{ row }">
            <span class="status-pill" :class="row.visible === 1 ? 'status-pill--active' : 'status-pill--inactive'">
              {{ row.visible === 1 ? '显示' : '隐藏' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </PanelCard>
  </div>

  <el-dialog v-model="dialogVisible" :title="form.id ? '编辑菜单' : '新增菜单'" width="620px">
    <el-form label-position="top">
      <el-form-item label="上级菜单">
        <el-tree-select
          v-model="form.parentId"
          :data="treeSelectData"
          :props="{ label: 'name', value: 'id', children: 'children' }"
          node-key="id"
          check-strictly
          default-expand-all
        />
      </el-form-item>
      <el-form-item label="菜单名称">
        <el-input v-model="form.name" />
      </el-form-item>
      <el-form-item label="路由路径">
        <el-input v-model="form.path" />
      </el-form-item>
      <el-form-item label="组件路径">
        <el-input v-model="form.component" />
      </el-form-item>
      <el-form-item label="图标">
        <el-input v-model="form.icon" placeholder="例如：Monitor、User、Menu" />
      </el-form-item>
      <el-form-item label="权限编码">
        <el-input v-model="form.permissionCode" />
      </el-form-item>
      <el-form-item label="菜单类型">
        <el-select v-model="form.menuType">
          <el-option label="目录" value="DIRECTORY" />
          <el-option label="菜单" value="MENU" />
        </el-select>
      </el-form-item>
      <el-form-item label="排序">
        <el-input-number v-model="form.sortOrder" :min="1" />
      </el-form-item>
      <el-form-item label="显示状态">
        <el-select v-model="form.visible">
          <el-option label="显示" :value="1" />
          <el-option label="隐藏" :value="0" />
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="submitForm">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import { computed, onMounted, ref } from 'vue'

import {
  createMenuApi,
  deleteMenuApi,
  getMenuTreeApi,
  updateMenuApi,
  type MenuPayload
} from '@/api/system'
import type { MenuNode } from '@/api/auth'
import PanelCard from '@/components/PanelCard.vue'

const menuTree = ref<MenuNode[]>([])
const dialogVisible = ref(false)
const form = ref<MenuPayload & { id?: number }>({
  parentId: 0,
  name: '',
  path: '',
  component: '',
  icon: '',
  sortOrder: 1,
  permissionCode: '',
  menuType: 'MENU',
  visible: 1
})

const treeSelectData = computed(() => [
  {
    id: 0,
    name: '顶级菜单',
    children: menuTree.value
  }
])

const flatMenus = computed(() => flattenMenus(menuTree.value))
const totalMenuCount = computed(() => flatMenus.value.length)
const rootMenuCount = computed(() => menuTree.value.length)
const hiddenMenuCount = computed(() => flatMenus.value.filter((item) => item.visible !== 1).length)

onMounted(loadMenus)

async function loadMenus() {
  menuTree.value = await getMenuTreeApi()
}

function openCreate() {
  form.value = {
    parentId: 0,
    name: '',
    path: '',
    component: '',
    icon: '',
    sortOrder: 1,
    permissionCode: '',
    menuType: 'MENU',
    visible: 1
  }
  dialogVisible.value = true
}

function openEdit(row: MenuNode) {
  form.value = {
    id: row.id,
    parentId: row.parentId,
    name: row.name,
    path: row.path,
    component: row.component || '',
    icon: row.icon || '',
    sortOrder: row.sortOrder,
    permissionCode: row.permissionCode || '',
    menuType: row.menuType,
    visible: row.visible
  }
  dialogVisible.value = true
}

async function submitForm() {
  const payload: MenuPayload = {
    parentId: form.value.parentId,
    name: form.value.name,
    path: form.value.path,
    component: form.value.component,
    icon: form.value.icon,
    sortOrder: form.value.sortOrder,
    permissionCode: form.value.permissionCode,
    menuType: form.value.menuType,
    visible: form.value.visible
  }
  if (form.value.id) {
    await updateMenuApi(form.value.id, payload)
  } else {
    await createMenuApi(payload)
  }
  dialogVisible.value = false
  await loadMenus()
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('删除前请确认已清理子菜单及关联权限配置。', '风险提示', {
    type: 'warning'
  })
  await deleteMenuApi(id)
  await loadMenus()
}

function flattenMenus(nodes: MenuNode[]): MenuNode[] {
  return nodes.flatMap((item) => [item, ...flattenMenus(item.children || [])])
}
</script>

<style scoped>
.governance-page {
  gap: 22px;
}

.governance-hero {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(360px, 1fr);
  gap: 24px;
  padding: 28px;
  position: relative;
  overflow: hidden;
}

.governance-hero::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    radial-gradient(circle at top left, rgba(245, 158, 11, 0.16), transparent 34%),
    radial-gradient(circle at bottom right, rgba(14, 165, 233, 0.12), transparent 28%);
  pointer-events: none;
}

.governance-hero > * {
  position: relative;
}

.governance-hero__eyebrow {
  display: inline-flex;
  padding: 6px 12px;
  border-radius: 999px;
  background: rgba(245, 158, 11, 0.12);
  color: #b45309;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.governance-hero__copy h2 {
  margin: 16px 0 10px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 40px;
  line-height: 0.96;
}

.governance-hero__copy p {
  margin: 0;
  max-width: 720px;
  color: var(--text-secondary);
  line-height: 1.75;
}

.governance-hero__summary {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.governance-hero__summary article {
  padding: 18px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.86);
  border: 1px solid rgba(132, 146, 174, 0.14);
}

.governance-hero__summary span {
  display: block;
  color: var(--text-secondary);
  font-size: 12px;
}

.governance-hero__summary strong {
  display: block;
  margin-top: 10px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 28px;
  line-height: 1;
}

.menu-table :deep(.el-table__cell) {
  padding-top: 14px;
  padding-bottom: 14px;
}

.menu-table :deep(.cell) {
  line-height: 1.55;
}

@media (max-width: 1280px) {
  .governance-hero {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .governance-hero__summary {
    grid-template-columns: 1fr;
  }

  .governance-hero {
    padding: 22px;
  }

  .governance-hero__copy h2 {
    font-size: 34px;
  }
}
</style>
