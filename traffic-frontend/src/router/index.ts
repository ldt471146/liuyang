import { createRouter, createWebHistory } from 'vue-router'

import { useAuthStore } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { title: '登录' }
    },
    {
      path: '/',
      component: () => import('@/layouts/AdminLayout.vue'),
      children: [
        {
          path: '',
          redirect: '/dashboard'
        },
        {
          path: '/dashboard',
          name: 'dashboard',
          component: () => import('@/views/dashboard/HomeView.vue'),
          meta: { title: '系统总览' }
        },
        {
          path: '/system/users',
          name: 'system-users',
          component: () => import('@/views/system/UserView.vue'),
          meta: { title: '用户管理' }
        },
        {
          path: '/system/roles',
          name: 'system-roles',
          component: () => import('@/views/system/RoleView.vue'),
          meta: { title: '角色管理' }
        },
        {
          path: '/system/menus',
          name: 'system-menus',
          component: () => import('@/views/system/MenuView.vue'),
          meta: { title: '菜单管理' }
        },
        {
          path: '/system/history',
          name: 'system-history',
          component: () => import('@/views/system/HistoryView.vue'),
          meta: { title: '运行记录' }
        },
        {
          path: '/system/configs',
          name: 'system-configs',
          component: () => import('@/views/system/ConfigView.vue'),
          meta: { title: '系统参数' }
        },
        {
          path: '/system/diagnostics',
          name: 'system-diagnostics',
          component: () => import('@/views/system/DiagnosticsView.vue'),
          meta: { title: '系统验证' }
        },
        {
          path: '/signal',
          name: 'signal',
          component: () => import('@/views/signal/SignalView.vue'),
          meta: { title: '信号调度' }
        },
        {
          path: '/transit',
          name: 'transit',
          component: () => import('@/views/transit/TransitView.vue'),
          meta: { title: '公交调度' }
        },
        {
          path: '/alert',
          name: 'alert',
          component: () => import('@/views/alert/AlertView.vue'),
          meta: { title: '预警中心' }
        }
      ]
    }
  ]
})

router.beforeEach(async (to) => {
  const authStore = useAuthStore()
  authStore.restore()

  if (!authStore.token && to.path !== '/login') {
    return '/login'
  }

  if (authStore.token && !authStore.profile && to.path !== '/login') {
    try {
      await authStore.fetchProfile()
    } catch {
      authStore.clear()
      return '/login'
    }
  }

  if (authStore.token && to.path === '/login') {
    return '/dashboard'
  }

  return true
})

export default router
