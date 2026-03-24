<template>
  <div class="login-page">
    <section class="login-page__intro">
      <div class="login-page__chip">Urban Mobility Control</div>
      <div class="login-page__hero">
        <div class="login-page__ribbon">城市级交通运行协同</div>
        <h1>城市交通协同运营平台</h1>
        <p>
          统一接入路口、公交、拥堵和告警数据，面向值守、调度与管理人员提供运行监测、联动处置、历史追溯和权限治理能力。
        </p>
      </div>

      <div class="login-page__metrics">
        <article>
          <span>运行监测</span>
          <strong>路口 / 公交 / 告警</strong>
          <p>全域态势统一汇聚，异常变化快速感知。</p>
        </article>
        <article>
          <span>协同调度</span>
          <strong>信号与公交联动</strong>
          <p>围绕拥堵节点与重点线路形成闭环处置。</p>
        </article>
        <article>
          <span>运行治理</span>
          <strong>参数、日志、权限</strong>
          <p>关键操作留痕，满足日常审计与追溯要求。</p>
        </article>
      </div>

      <div class="login-page__preview panel-card">
        <div class="login-page__preview-grid">
          <div>
            <span>运行场景</span>
            <strong>全域态势总览</strong>
          </div>
          <div>
            <span>联动能力</span>
            <strong>信号与公交协同</strong>
          </div>
          <div>
            <span>业务闭环</span>
            <strong>预警处置与追溯</strong>
          </div>
          <div>
            <span>访问安全</span>
            <strong>角色授权与审计</strong>
          </div>
        </div>
      </div>
    </section>

    <section class="login-panel panel-card">
      <div class="login-panel__header">
        <span class="login-panel__eyebrow">Platform Access</span>
        <h2>平台登录</h2>
        <p>使用已授权账号进入运营控制台，所有访问行为均纳入安全审计。</p>
      </div>
      <el-form :model="form" label-position="top" @submit.prevent="handleLogin">
        <el-form-item label="登录账号">
          <el-input v-model="form.username" placeholder="输入账号" autocomplete="username" />
        </el-form-item>
        <el-form-item label="登录密码">
          <el-input v-model="form.password" placeholder="输入密码" show-password autocomplete="current-password" />
        </el-form-item>
        <el-button type="primary" class="login-panel__submit" @click="handleLogin" :loading="submitting">
          进入运营控制台
        </el-button>
      </el-form>

      <div class="login-panel__trust">
        <span>角色授权</span>
        <span>操作审计</span>
        <span>运行留痕</span>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()
const submitting = ref(false)

const form = reactive({
  username: '',
  password: ''
})

async function handleLogin() {
  submitting.value = true
  try {
    await authStore.login(form)
    router.push('/dashboard')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) 460px;
  gap: 28px;
  padding: 28px;
  background:
    radial-gradient(circle at top left, rgba(14, 165, 233, 0.16), transparent 24%),
    radial-gradient(circle at bottom right, rgba(245, 158, 11, 0.12), transparent 24%);
}

.login-page__intro {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 26px;
  padding: 38px;
  border-radius: 32px;
  overflow: hidden;
  background:
    radial-gradient(circle at top left, rgba(56, 189, 248, 0.18), transparent 28%),
    radial-gradient(circle at 85% 18%, rgba(251, 191, 36, 0.18), transparent 22%),
    linear-gradient(155deg, rgba(8, 15, 33, 0.98), rgba(15, 27, 54, 0.96));
  color: white;
  box-shadow: 0 28px 60px rgba(8, 15, 33, 0.28);
}

.login-page__intro::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    linear-gradient(rgba(255, 255, 255, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.04) 1px, transparent 1px);
  background-size: 34px 34px;
  mask-image: linear-gradient(180deg, rgba(0, 0, 0, 0.72), transparent 92%);
  pointer-events: none;
}

.login-page__chip {
  display: inline-flex;
  align-self: flex-start;
  position: relative;
  z-index: 1;
  padding: 8px 14px;
  border-radius: 999px;
  border: 1px solid rgba(148, 163, 184, 0.22);
  background: rgba(255, 255, 255, 0.08);
  font-size: 12px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
}

.login-page__hero,
.login-page__metrics,
.login-page__preview {
  position: relative;
  z-index: 1;
}

.login-page__ribbon {
  display: inline-flex;
  align-self: flex-start;
  padding: 7px 12px;
  border-radius: 999px;
  background: rgba(14, 165, 233, 0.14);
  color: #7dd3fc;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
}

.login-page__hero h1 {
  margin: 0;
  font-family: 'Rajdhani', sans-serif;
  font-size: clamp(44px, 6vw, 72px);
  line-height: 0.92;
  max-width: 720px;
}

.login-page__hero {
  display: grid;
  gap: 18px;
}

.login-page__hero p {
  max-width: 720px;
  margin: 0;
  color: rgba(226, 232, 240, 0.86);
  font-size: 17px;
  line-height: 1.85;
}

.login-page__metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.login-page__metrics article {
  min-height: 156px;
  padding: 20px;
  border-radius: 22px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.08), rgba(148, 163, 184, 0.04));
  border: 1px solid rgba(148, 163, 184, 0.18);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.05);
}

.login-page__metrics span,
.login-page__preview-grid span {
  display: block;
  font-size: 12px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: rgba(191, 219, 254, 0.72);
}

.login-page__metrics strong {
  display: block;
  margin-top: 12px;
  font-size: 18px;
  line-height: 1.45;
}

.login-page__metrics p {
  margin: 10px 0 0;
  color: rgba(226, 232, 240, 0.74);
  font-size: 13px;
  line-height: 1.7;
}

.login-page__preview {
  padding: 24px;
  background: rgba(255, 255, 255, 0.08);
  border-color: rgba(148, 163, 184, 0.18);
  color: white;
  box-shadow: none;
}

.login-page__preview-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.login-page__preview-grid strong {
  display: block;
  margin-top: 10px;
  font-size: 18px;
  line-height: 1.5;
}

.login-panel {
  align-self: center;
  padding: 34px 32px;
  border-radius: 30px;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(245, 248, 253, 0.96));
  box-shadow: 0 26px 54px rgba(15, 23, 42, 0.12);
}

.login-panel__header {
  margin-bottom: 18px;
}

.login-panel__eyebrow {
  display: inline-flex;
  padding: 6px 11px;
  border-radius: 999px;
  background: rgba(14, 165, 233, 0.1);
  color: #0369a1;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.login-panel__header h2 {
  margin: 0;
  font-family: 'Rajdhani', sans-serif;
  font-size: 38px;
}

.login-panel__header p {
  margin: 12px 0 0;
  color: var(--text-secondary);
  line-height: 1.75;
}

.login-panel :deep(.el-form-item__label) {
  font-weight: 600;
  color: var(--text-primary);
}

.login-panel :deep(.el-input__wrapper) {
  min-height: 48px;
  padding-inline: 14px;
}

.login-panel__submit {
  width: 100%;
  margin-top: 10px;
  min-height: 50px;
}

.login-panel__trust {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 18px;
}

.login-panel__trust span {
  padding: 8px 12px;
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.04);
  color: var(--text-secondary);
  font-size: 12px;
  font-weight: 600;
}

@media (max-width: 980px) {
  .login-page {
    grid-template-columns: 1fr;
  }

  .login-page__metrics {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .login-page {
    padding: 18px;
  }

  .login-page__intro,
  .login-panel {
    padding: 24px;
  }

  .login-page__preview-grid {
    grid-template-columns: 1fr;
  }
}
</style>
