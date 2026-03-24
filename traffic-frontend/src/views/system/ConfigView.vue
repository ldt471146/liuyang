<template>
  <div class="page-shell">
    <div class="board-grid">
      <PanelCard title="系统参数" description="维护前端刷新、预警阈值和导出控制等运行参数">
        <div class="table-toolbar">
          <div class="table-toolbar__actions">
            <el-input v-model="keyword" placeholder="搜索 Key / 名称 / 分类" class="config-search" clearable @keyup.enter="loadConfigs" />
            <el-button @click="loadConfigs">查询</el-button>
          </div>
          <div class="table-toolbar__actions">
            <el-button @click="loadConfigs">刷新</el-button>
            <el-button type="primary" @click="openCreate">新增参数</el-button>
          </div>
        </div>

        <el-table :data="configs.records" stripe class="config-table">
          <el-table-column prop="configKey" label="参数 Key" min-width="220" show-overflow-tooltip />
          <el-table-column prop="configName" label="参数名称" min-width="160" show-overflow-tooltip />
          <el-table-column prop="configValue" label="参数值" min-width="220" show-overflow-tooltip />
          <el-table-column prop="category" label="分类" width="120" align="center" />
          <el-table-column prop="remark" label="说明" min-width="220" show-overflow-tooltip />
          <el-table-column prop="updatedAt" label="更新时间" min-width="170" />
          <el-table-column label="操作" width="140">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" @click="handleDelete(row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </PanelCard>

      <PanelCard title="参数治理建议" description="上线后建议重点巡检的核心控制项" class="tip-panel">
        <div class="tip-stack">
          <article class="tip-card">
            <strong>实时刷新周期</strong>
            <p>控制首页与监测页的刷新节奏，建议兼顾实时性与浏览器负载。</p>
          </article>
          <article class="tip-card">
            <strong>预警阈值基线</strong>
            <p>用于生成新规则时的初始阈值，建议与道路等级和治理标准保持一致。</p>
          </article>
          <article class="tip-card">
            <strong>优先车辆期望速度</strong>
            <p>影响应急优先路径时长估算，应与车辆调度策略保持一致。</p>
          </article>
          <article class="tip-card">
            <strong>历史导出上限</strong>
            <p>限制单次导出规模，保障检索效率与前端稳定性。</p>
          </article>
        </div>
      </PanelCard>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑系统参数' : '新增系统参数'" width="620px">
      <el-form label-position="top">
        <el-form-item label="参数 Key">
          <el-input v-model="form.configKey" />
        </el-form-item>
        <el-form-item label="参数名称">
          <el-input v-model="form.configName" />
        </el-form-item>
        <el-form-item label="参数值">
          <el-input v-model="form.configValue" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="分类">
          <el-input v-model="form.category" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.remark" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ElMessageBox } from 'element-plus'
import { onMounted, reactive, ref } from 'vue'

import {
  createSystemConfigApi,
  deleteSystemConfigApi,
  getSystemConfigsApi,
  updateSystemConfigApi,
  type SysConfigPayload,
  type SysConfigRecord
} from '@/api/business'
import type { PageResponse } from '@/api/system'
import PanelCard from '@/components/PanelCard.vue'

const keyword = ref('')
const dialogVisible = ref(false)
const configs = reactive<PageResponse<SysConfigRecord>>({
  records: [],
  total: 0,
  current: 1,
  size: 20
})

const form = reactive<SysConfigPayload & { id?: number }>({
  configKey: '',
  configName: '',
  configValue: '',
  category: '',
  remark: ''
})

onMounted(loadConfigs)

async function loadConfigs() {
  Object.assign(configs, await getSystemConfigsApi({ current: 1, size: 50, keyword: keyword.value }))
}

function openCreate() {
  form.id = undefined
  form.configKey = ''
  form.configName = ''
  form.configValue = ''
  form.category = ''
  form.remark = ''
  dialogVisible.value = true
}

function openEdit(row: SysConfigRecord) {
  form.id = row.id
  form.configKey = row.configKey
  form.configName = row.configName
  form.configValue = row.configValue || ''
  form.category = row.category || ''
  form.remark = row.remark || ''
  dialogVisible.value = true
}

async function submit() {
  const payload: SysConfigPayload = {
    configKey: form.configKey,
    configName: form.configName,
    configValue: form.configValue,
    category: form.category,
    remark: form.remark
  }
  if (form.id) {
    await updateSystemConfigApi(form.id, payload)
  } else {
    await createSystemConfigApi(payload)
  }
  dialogVisible.value = false
  await loadConfigs()
}

async function handleDelete(id: number) {
  await ElMessageBox.confirm('删除参数后将从系统配置列表移除，是否继续？', '提示', { type: 'warning' })
  await deleteSystemConfigApi(id)
  await loadConfigs()
}
</script>

<style scoped>
.board-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.55fr) minmax(380px, 1.1fr);
  gap: 20px;
  align-items: start;
}

.config-search {
  width: 280px;
}

.config-table :deep(.el-table__cell) {
  padding-top: 16px;
  padding-bottom: 16px;
}

.config-table :deep(.cell) {
  line-height: 1.55;
}

.tip-stack {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.tip-panel {
  position: sticky;
  top: 18px;
}

.tip-card {
  min-height: 146px;
  padding: 18px 20px;
  border-radius: 18px;
  background: var(--surface-muted);
}

.tip-card strong {
  display: block;
  font-size: 15px;
}

.tip-card p {
  margin: 8px 0 0;
  color: var(--text-secondary);
  font-size: 13px;
  line-height: 1.6;
}

@media (max-width: 1280px) {
  .board-grid {
    grid-template-columns: 1fr;
  }

  .config-search {
    width: 100%;
  }

  .tip-stack {
    grid-template-columns: 1fr;
  }

  .tip-panel {
    position: static;
  }
}
</style>
