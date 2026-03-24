<template>
  <div class="page-shell account-page">
    <section class="account-hero panel-card">
      <div class="account-hero__copy">
        <span class="account-hero__eyebrow">账户治理</span>
        <h2>用户管理</h2>
        <p>这里先创建账号和密码，系统会自动生成该用户的专属角色，并默认开通总览和系统管理权限。更细的权限仍然在角色管理里调整。</p>
      </div>

      <div class="account-hero__summary">
        <article>
          <span>账户总数</span>
          <strong>{{ tableData.total }}</strong>
        </article>
        <article>
          <span>当前页启用</span>
          <strong>{{ activeUserCount }}</strong>
        </article>
        <article>
          <span>当前页角色数</span>
          <strong>{{ currentRoleCount }}</strong>
        </article>
        <article>
          <span>当前页最近登录</span>
          <strong>{{ latestLoginLabel }}</strong>
        </article>
      </div>
    </section>

    <PanelCard title="账户列表" description="新增账号后系统自动创建专属角色，并默认开通系统管理权限；后续请到角色管理里继续细化">
      <div class="table-toolbar">
        <div class="table-toolbar__actions">
          <el-input v-model="query.keyword" placeholder="搜索账号或姓名" clearable @keyup.enter="loadUsers" />
          <el-button @click="loadUsers">查询</el-button>
        </div>
        <div class="table-toolbar__actions">
          <el-button @click="loadUsers">刷新</el-button>
          <el-button type="primary" @click="openCreate">新增账户</el-button>
        </div>
      </div>

      <el-table :data="tableData.records" stripe>
        <el-table-column prop="username" label="登录账号" min-width="160" />
        <el-table-column prop="nickname" label="姓名" min-width="140" />
        <el-table-column label="专属角色" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            <div class="role-brief">
              <strong>{{ row.roleName }}</strong>
              <span>去角色管理配置权限</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <span class="status-pill" :class="row.status === 1 ? 'status-pill--active' : 'status-pill--inactive'">
              {{ row.status === 1 ? '启用' : '停用' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="lastLoginAt" label="最近登录" min-width="180" />
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="query.current"
          v-model:page-size="query.size"
          layout="total, prev, pager, next"
          :total="tableData.total"
          @current-change="loadUsers"
        />
      </div>
    </PanelCard>
  </div>

  <el-dialog v-model="dialogVisible" :title="form.id ? '编辑账户' : '新增账户'" width="520px">
    <el-form label-position="top">
      <div class="auto-role-tip">
        <strong>专属角色自动创建</strong>
        <span>新增账户后，系统会自动为该用户生成专属角色，并默认开通总览和系统管理权限。其他权限请到“角色管理”里继续配置。</span>
      </div>

      <el-form-item label="登录账号">
        <el-input v-model="form.username" />
      </el-form-item>
      <el-form-item label="姓名">
        <el-input v-model="form.nickname" />
      </el-form-item>
      <el-form-item v-if="form.id" label="当前角色">
        <el-input :model-value="form.roleName" disabled />
      </el-form-item>
      <el-form-item label="登录密码">
        <el-input v-model="form.password" type="password" show-password placeholder="新增时建议填写，编辑时留空表示不修改" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="form.status" style="width: 100%">
          <el-option label="启用" :value="1" />
          <el-option label="停用" :value="0" />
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
import { computed, onMounted, reactive, ref } from 'vue'

import {
  createUserApi,
  deleteUserApi,
  getUsersApi,
  updateUserApi,
  type PageResponse,
  type UserPayload,
  type UserRecord
} from '@/api/system'
import PanelCard from '@/components/PanelCard.vue'

const tableData = reactive<PageResponse<UserRecord>>({
  records: [],
  total: 0,
  current: 1,
  size: 10
})

const query = reactive({
  current: 1,
  size: 10,
  keyword: ''
})

const dialogVisible = ref(false)
const form = reactive<UserPayload & { id?: number; roleName?: string }>({
  username: '',
  password: '',
  nickname: '',
  roleId: undefined,
  roleName: '',
  status: 1
})

const activeUserCount = computed(() => tableData.records.filter((item) => item.status === 1).length)
const currentRoleCount = computed(() => new Set(tableData.records.map((item) => item.roleName).filter(Boolean)).size)
const latestLoginLabel = computed(() => {
  const values = tableData.records
    .map((item) => item.lastLoginAt)
    .filter((item): item is string => Boolean(item))
    .sort((left, right) => new Date(right).getTime() - new Date(left).getTime())

  if (!values.length) return '--'
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  }).format(new Date(values[0]))
})

onMounted(loadUsers)

async function loadUsers() {
  Object.assign(tableData, await getUsersApi(query))
}

function resetForm() {
  form.id = undefined
  form.username = ''
  form.password = ''
  form.nickname = ''
  form.roleId = undefined
  form.roleName = ''
  form.status = 1
}

function openCreate() {
  resetForm()
  dialogVisible.value = true
}

function openEdit(row: UserRecord) {
  form.id = row.id
  form.username = row.username
  form.password = ''
  form.nickname = row.nickname
  form.roleId = row.roleId
  form.roleName = row.roleName
  form.status = row.status
  dialogVisible.value = true
}

async function submitForm() {
  const payload: UserPayload = {
    username: form.username,
    password: form.password,
    nickname: form.nickname,
    roleId: form.id ? form.roleId : undefined,
    status: form.status
  }
  if (form.id) {
    await updateUserApi(form.id, payload)
  } else {
    await createUserApi(payload)
  }
  dialogVisible.value = false
  await loadUsers()
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('删除账户后，其专属角色也可能一并移除。确认继续吗？', '风险提示', {
    type: 'warning'
  })
  await deleteUserApi(id)
  await loadUsers()
}
</script>

<style scoped>
.account-page {
  gap: 22px;
}

.account-hero {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(360px, 1fr);
  gap: 24px;
  padding: 28px;
  position: relative;
  overflow: hidden;
}

.account-hero::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    radial-gradient(circle at top left, rgba(14, 165, 233, 0.16), transparent 34%),
    radial-gradient(circle at bottom right, rgba(59, 130, 246, 0.12), transparent 28%);
  pointer-events: none;
}

.account-hero > * {
  position: relative;
}

.account-hero__eyebrow {
  display: inline-flex;
  padding: 6px 12px;
  border-radius: 999px;
  background: rgba(14, 165, 233, 0.1);
  color: #0369a1;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.account-hero__copy h2 {
  margin: 16px 0 10px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 40px;
  line-height: 0.96;
}

.account-hero__copy p {
  margin: 0;
  max-width: 720px;
  color: var(--text-secondary);
  line-height: 1.75;
}

.account-hero__summary {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.account-hero__summary article {
  padding: 18px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.86);
  border: 1px solid rgba(132, 146, 174, 0.14);
}

.account-hero__summary span {
  display: block;
  color: var(--text-secondary);
  font-size: 12px;
}

.account-hero__summary strong {
  display: block;
  margin-top: 10px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 28px;
  line-height: 1;
}

.role-brief {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.role-brief strong {
  color: var(--text-primary);
}

.role-brief span {
  font-size: 12px;
  color: var(--text-tertiary);
}

.auto-role-tip {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 16px;
  padding: 14px 16px;
  border-radius: 16px;
  background: rgba(59, 130, 246, 0.08);
  color: #1d4ed8;
}

.auto-role-tip strong {
  font-size: 14px;
}

.auto-role-tip span {
  font-size: 12px;
  line-height: 1.6;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

@media (max-width: 1280px) {
  .account-hero {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .account-hero__summary {
    grid-template-columns: 1fr;
  }

  .account-hero {
    padding: 22px;
  }

  .account-hero__copy h2 {
    font-size: 34px;
  }
}
</style>
