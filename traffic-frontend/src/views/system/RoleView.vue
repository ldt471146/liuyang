<template>
  <div class="page-shell role-page">
    <section class="role-hero panel-card">
      <div class="role-hero__copy">
        <span class="role-hero__eyebrow">授权治理</span>
        <h2>角色管理</h2>
        <p>先到用户管理创建账号，系统会自动生成专属角色。这里负责查看绑定账号，并给每个角色分配不同权限。</p>
      </div>

      <div class="role-hero__summary">
        <article>
          <span>角色总数</span>
          <strong>{{ tableData.total }}</strong>
        </article>
        <article>
          <span>当前页启用</span>
          <strong>{{ activeRoleCount }}</strong>
        </article>
        <article>
          <span>当前页绑定用户</span>
          <strong>{{ assignedUserCount }}</strong>
        </article>
        <article>
          <span>当前页权限项</span>
          <strong>{{ permissionTokenCount }}</strong>
        </article>
      </div>
    </section>

    <div class="role-layout">
      <PanelCard title="角色列表" description="左侧选择角色，右侧直接配置权限">
        <div class="table-toolbar">
          <div class="table-toolbar__actions">
            <el-input v-model="query.keyword" placeholder="搜索角色名称或编码" clearable @keyup.enter="loadRoles" />
            <el-button @click="loadRoles">查询</el-button>
          </div>
          <div class="table-toolbar__actions">
            <el-button @click="loadRoles">刷新</el-button>
          </div>
        </div>

        <div class="role-list">
          <button
            v-for="item in tableData.records"
            :key="item.id"
            type="button"
            class="role-card"
            :class="{ 'role-card--active': selectedRoleId === item.id }"
            @click="selectRole(item)"
          >
            <div class="role-card__head">
              <strong>{{ item.name }}</strong>
              <span class="status-pill" :class="item.status === 1 ? 'status-pill--active' : 'status-pill--inactive'">
                {{ item.status === 1 ? '启用' : '停用' }}
              </span>
            </div>
            <div class="role-card__code">
              {{ resolveRoleCodeLabel(item.code) }} · {{ item.code }}
            </div>
            <div class="role-card__users">绑定账号：{{ item.boundUsers || '-' }}</div>
            <div class="role-card__meta">
              <span>{{ item.userCount ?? 0 }} 人</span>
              <span>{{ item.permissionCount ?? 0 }} 项权限</span>
            </div>
          </button>
        </div>

        <div class="pagination-wrap">
          <el-pagination
            v-model:current-page="query.current"
            v-model:page-size="query.size"
            layout="total, prev, pager, next"
            :total="tableData.total"
            @current-change="loadRoles"
          />
        </div>
      </PanelCard>

      <PanelCard title="权限配置" description="按模块分组勾选权限，不需要横向拖动表格">
        <template v-if="selectedRole">
          <div class="config-shell">
            <div class="config-top">
              <div class="config-title">
                <strong>{{ form.name }}</strong>
                <span>{{ resolveRoleCodeLabel(form.code) }} · {{ form.code }}</span>
              </div>
              <div class="config-pills">
                <span class="metric-pill">绑定账号 {{ selectedRole.boundUsers || '-' }}</span>
                <span class="metric-pill">权限 {{ selectedPermissions.length + splitPermissions(extraPermissionText).length }} 项</span>
              </div>
            </div>

            <div class="config-grid">
              <el-form label-position="top">
                <el-form-item label="角色名称">
                  <el-input v-model="form.name" />
                </el-form-item>
                <el-form-item label="角色标识">
                  <el-input :model-value="form.code" disabled />
                </el-form-item>
                <el-form-item label="绑定账号">
                  <el-input :model-value="selectedRole.boundUsers || '-'" disabled />
                </el-form-item>
                <el-form-item label="备注">
                  <el-input v-model="form.remark" />
                </el-form-item>
                <el-form-item label="状态">
                  <el-select v-model="form.status" style="width: 100%">
                    <el-option label="启用" :value="1" />
                    <el-option label="停用" :value="0" />
                  </el-select>
                </el-form-item>
              </el-form>

              <div class="permission-shell">
                <div class="permission-toolbar">
                  <el-input v-model="permissionKeyword" placeholder="搜索权限项" clearable />
                </div>

                <div class="permission-groups">
                  <section v-for="group in filteredPermissionGroups" :key="group.label" class="permission-group">
                    <header>
                      <strong>{{ group.label }}</strong>
                      <span>{{ group.items.length }} 项</span>
                    </header>
                    <el-checkbox-group v-model="selectedPermissions" class="permission-options">
                      <el-checkbox v-for="item in group.items" :key="item.value" :value="item.value">
                        {{ item.label }}
                      </el-checkbox>
                    </el-checkbox-group>
                  </section>

                  <el-empty v-if="!filteredPermissionGroups.length" description="没有匹配的权限项" />
                </div>

                <div class="permission-extra">
                  <label>补充权限编码</label>
                  <el-input
                    v-model="extraPermissionText"
                    type="textarea"
                    :rows="3"
                    placeholder="如需保留自定义权限，可额外填写，多个编码用英文逗号分隔"
                  />
                </div>
              </div>
            </div>

            <div class="config-actions">
              <el-button @click="resetSelectedRole">重置</el-button>
              <el-button type="primary" @click="saveSelectedRole">保存权限</el-button>
            </div>
          </div>
        </template>

        <el-empty v-else description="左侧选择一个角色后再配置权限" />
      </PanelCard>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'

import {
  getRolesApi,
  updateRoleApi,
  type PageResponse,
  type RolePayload,
  type RoleRecord
} from '@/api/system'
import PanelCard from '@/components/PanelCard.vue'

type PermissionOption = { label: string; value: string }
type PermissionGroup = { label: string; items: PermissionOption[] }

const roleCodeLabelMap: Record<string, string> = {
  ADMIN: '系统管理员',
  OPERATOR: '调度员',
  MONITOR: '监控员',
  VIEWER: '访客'
}

const permissionGroups: PermissionGroup[] = [
  {
    label: '系统管理',
    items: [
      { label: '用户管理', value: 'system:user:manage' },
      { label: '角色管理', value: 'system:role:manage' },
      { label: '菜单管理', value: 'system:menu:manage' },
      { label: '运行记录查看', value: 'system:history:view' },
      { label: '系统参数管理', value: 'system:config:manage' }
    ]
  },
  {
    label: '监控总览',
    items: [{ label: '系统总览查看', value: 'dashboard:view' }]
  },
  {
    label: '调度中心',
    items: [
      { label: '信号调度', value: 'signal:manage' },
      { label: '公交调度', value: 'transit:manage' },
      { label: '预警中心', value: 'alert:manage' }
    ]
  }
]

const knownPermissionMap = permissionGroups
  .flatMap((group) => group.items)
  .reduce<Record<string, string>>((result, item) => {
    result[item.value] = item.label
    return result
  }, {})

const tableData = reactive<PageResponse<RoleRecord>>({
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

const selectedRoleId = ref<number>()
const permissionKeyword = ref('')
const selectedPermissions = ref<string[]>([])
const extraPermissionText = ref('')
const form = reactive<RolePayload & { id?: number }>({
  name: '',
  code: '',
  permissions: '',
  remark: '',
  status: 1
})

const selectedRole = computed(() => tableData.records.find((item) => item.id === selectedRoleId.value))
const activeRoleCount = computed(() => tableData.records.filter((item) => item.status === 1).length)
const assignedUserCount = computed(() => tableData.records.reduce((sum, item) => sum + (item.userCount ?? 0), 0))
const permissionTokenCount = computed(() => tableData.records.reduce((sum, item) => sum + (item.permissionCount ?? 0), 0))
const filteredPermissionGroups = computed(() => {
  const keyword = permissionKeyword.value.trim()
  if (!keyword) return permissionGroups
  return permissionGroups
    .map((group) => ({
      ...group,
      items: group.items.filter((item) => item.label.includes(keyword) || item.value.includes(keyword))
    }))
    .filter((group) => group.items.length > 0)
})

onMounted(loadRoles)

async function loadRoles() {
  Object.assign(tableData, await getRolesApi(query))
  if (!tableData.records.length) {
    selectedRoleId.value = undefined
    return
  }
  const nextRole = tableData.records.find((item) => item.id === selectedRoleId.value) ?? tableData.records[0]
  selectRole(nextRole)
}

function selectRole(role: RoleRecord) {
  selectedRoleId.value = role.id
  form.id = role.id
  form.name = role.name
  form.code = role.code
  form.permissions = role.permissions || ''
  form.remark = role.remark || ''
  form.status = role.status

  const permissions = splitPermissions(role.permissions)
  selectedPermissions.value = permissions.filter((item) => Boolean(knownPermissionMap[item]))
  extraPermissionText.value = permissions.filter((item) => !knownPermissionMap[item]).join(', ')
}

function resetSelectedRole() {
  if (selectedRole.value) {
    selectRole(selectedRole.value)
  }
}

async function saveSelectedRole() {
  if (!form.id) return
  const payload: RolePayload = {
    name: form.name,
    code: form.code,
    permissions: mergePermissions(selectedPermissions.value, extraPermissionText.value),
    remark: form.remark,
    status: form.status
  }
  await updateRoleApi(form.id, payload)
  await loadRoles()
}

function splitPermissions(value?: string) {
  if (!value) return []
  return value
    .split(/[,\n，；;|/]+/)
    .map((item) => item.trim())
    .filter(Boolean)
}

function mergePermissions(basePermissions: string[], extraPermissions: string) {
  const merged = [...basePermissions, ...splitPermissions(extraPermissions)]
  return Array.from(new Set(merged)).join(', ')
}

function resolveRoleCodeLabel(value: string) {
  if (roleCodeLabelMap[value]) return roleCodeLabelMap[value]
  if (value?.startsWith('USER_')) return '用户专属角色'
  return '自定义角色'
}
</script>

<style scoped>
.role-page {
  gap: 22px;
}

.role-hero {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(360px, 1fr);
  gap: 24px;
  padding: 28px;
  position: relative;
  overflow: hidden;
}

.role-hero::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    radial-gradient(circle at top left, rgba(99, 102, 241, 0.16), transparent 34%),
    radial-gradient(circle at bottom right, rgba(14, 165, 233, 0.12), transparent 28%);
  pointer-events: none;
}

.role-hero > * {
  position: relative;
}

.role-hero__eyebrow {
  display: inline-flex;
  padding: 6px 12px;
  border-radius: 999px;
  background: rgba(99, 102, 241, 0.1);
  color: #4338ca;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.role-hero__copy h2 {
  margin: 16px 0 10px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 40px;
  line-height: 0.96;
}

.role-hero__copy p {
  margin: 0;
  max-width: 720px;
  color: var(--text-secondary);
  line-height: 1.75;
}

.role-hero__summary {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.role-hero__summary article {
  padding: 18px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.86);
  border: 1px solid rgba(132, 146, 174, 0.14);
}

.role-hero__summary span {
  display: block;
  color: var(--text-secondary);
  font-size: 12px;
}

.role-hero__summary strong {
  display: block;
  margin-top: 10px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 28px;
  line-height: 1;
}

.role-layout {
  display: grid;
  grid-template-columns: minmax(320px, 0.82fr) minmax(0, 1.38fr);
  gap: 22px;
}

.role-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 520px;
}

.role-card {
  width: 100%;
  padding: 16px 18px;
  border: 1px solid rgba(148, 163, 184, 0.22);
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.82);
  text-align: left;
  transition:
    transform 0.18s ease,
    border-color 0.18s ease,
    box-shadow 0.18s ease;
  cursor: pointer;
}

.role-card:hover {
  transform: translateY(-1px);
  border-color: rgba(99, 102, 241, 0.36);
  box-shadow: 0 16px 30px rgba(15, 23, 42, 0.08);
}

.role-card--active {
  border-color: rgba(79, 70, 229, 0.52);
  background: linear-gradient(180deg, rgba(238, 242, 255, 0.92), rgba(255, 255, 255, 0.92));
  box-shadow: 0 20px 36px rgba(79, 70, 229, 0.12);
}

.role-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.role-card__head strong {
  font-size: 15px;
  color: var(--text-primary);
}

.role-card__code,
.role-card__users {
  margin-top: 8px;
  color: var(--text-secondary);
  font-size: 13px;
  line-height: 1.6;
}

.role-card__meta {
  display: flex;
  justify-content: space-between;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid rgba(226, 232, 240, 0.9);
  color: var(--text-tertiary);
  font-size: 12px;
}

.config-shell {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.config-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  padding: 18px 20px;
  border-radius: 20px;
  background: rgba(248, 250, 252, 0.92);
  border: 1px solid rgba(226, 232, 240, 0.92);
}

.config-title {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.config-title strong {
  font-size: 22px;
  line-height: 1;
}

.config-title span {
  color: var(--text-secondary);
}

.config-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.metric-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 8px 12px;
  border-radius: 999px;
  background: rgba(59, 130, 246, 0.1);
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 700;
}

.config-grid {
  display: grid;
  grid-template-columns: minmax(280px, 0.78fr) minmax(0, 1.22fr);
  gap: 20px;
  align-items: start;
}

.permission-shell {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.permission-groups {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.permission-group {
  padding: 16px 18px;
  border-radius: 18px;
  background: rgba(248, 250, 252, 0.94);
  border: 1px solid rgba(226, 232, 240, 0.92);
}

.permission-group header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.permission-group header strong {
  font-size: 15px;
}

.permission-group header span {
  color: var(--text-tertiary);
  font-size: 12px;
}

.permission-options {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px 14px;
}

.permission-extra {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.permission-extra label {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary);
}

.config-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

@media (max-width: 1320px) {
  .role-hero,
  .role-layout,
  .config-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .role-hero__summary,
  .permission-options {
    grid-template-columns: 1fr;
  }

  .role-hero {
    padding: 22px;
  }

  .role-hero__copy h2 {
    font-size: 34px;
  }

  .config-top {
    flex-direction: column;
  }
}
</style>
