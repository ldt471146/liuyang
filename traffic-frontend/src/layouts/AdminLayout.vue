<template>
  <div class="admin-layout">
    <aside class="admin-layout__sidebar panel-card">
      <div class="brand-block">
        <div class="brand-block__badge">Mobility Cloud</div>
        <h2>城市交通协同运营平台</h2>
        <p>覆盖运行监测、协同调度、告警处置、历史追溯与权限治理的统一工作入口。</p>
      </div>

      <div class="brand-metrics">
        <div>
          <span>访问治理</span>
          <strong>角色授权与审计</strong>
        </div>
        <div>
          <span>运行状态</span>
          <strong>实时联动中</strong>
        </div>
      </div>

      <SidebarNav class="admin-layout__nav" />

      <div class="admin-layout__footer">
        <span>平台治理</span>
        <strong>参数、日志、权限闭环</strong>
      </div>
    </aside>

    <section class="admin-layout__main">
      <HeaderBar />
      <div class="admin-layout__content">
        <router-view />
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import HeaderBar from '@/components/HeaderBar.vue'
import SidebarNav from '@/components/SidebarNav.vue'
</script>

<style scoped>
.admin-layout {
  display: grid;
  grid-template-columns: 288px minmax(0, 1fr);
  min-height: 100vh;
  gap: 18px;
  padding: 18px;
  align-items: start;
}

.admin-layout__sidebar {
  display: flex;
  flex-direction: column;
  gap: 22px;
  padding: 24px 18px;
  align-self: start;
  position: sticky;
  top: 18px;
  max-height: calc(100vh - 36px);
  overflow: auto;
}

.brand-block h2 {
  margin: 14px 0 10px;
  font-family: 'Rajdhani', sans-serif;
  font-size: 30px;
  line-height: 1.05;
}

.brand-block p {
  margin: 0;
  color: var(--text-secondary);
  font-size: 13px;
  line-height: 1.6;
}

.brand-block__badge {
  display: inline-flex;
  padding: 6px 12px;
  border-radius: 999px;
  background: rgba(99, 102, 241, 0.12);
  color: var(--accent);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
}

.brand-metrics {
  display: grid;
  gap: 10px;
}

.brand-metrics > div,
.admin-layout__footer {
  padding: 14px 16px;
  border-radius: 18px;
  background: var(--surface-muted);
  border: 1px solid rgba(132, 146, 174, 0.14);
}

.brand-metrics span,
.admin-layout__footer span {
  display: block;
  color: var(--text-secondary);
  font-size: 12px;
}

.brand-metrics strong,
.admin-layout__footer strong {
  display: block;
  margin-top: 6px;
  font-size: 15px;
}

.admin-layout__nav {
  flex: initial;
}

.admin-layout__main {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.admin-layout__content {
  padding-bottom: 12px;
}

@media (max-width: 1100px) {
  .admin-layout {
    grid-template-columns: 1fr;
  }
}
</style>
