import { createRouter, createWebHashHistory } from 'vue-router'

/**
 * 全站 11 个页面：4 个手机端（375 稿）+ 后台（library 目录，1920 稿）。
 * 后台除登录外都需要令牌，缺令牌直接跳登录。
 */
export const staticRoutes = [
  { path: '/', redirect: '/admin' },
  {
    path: '/booking',
    name: 'BookingPage',
    component: () => import('@/views/booking/index.vue')
  },
  {
    path: '/booking/qr',
    name: 'BookingQrPage',
    component: () => import('@/views/booking/qr.vue')
  },
  {
    path: '/gallery',
    name: 'GalleryPage',
    component: () => import('@/views/gallery/index.vue')
  },
  {
    path: '/checkin',
    name: 'CheckinPage',
    component: () => import('@/views/checkin/index.vue')
  },
  {
    path: '/kiosk/photo',
    name: 'KioskPhotoPage',
    component: () => import('@/views/kiosk/photo.vue')
  },
  {
    path: '/admin/login',
    name: 'AdminLoginPage',
    component: () => import('@/views/library/login.vue')
  },
  {
    path: '/admin',
    name: 'AdminOverviewPage',
    component: () => import('@/views/library/overview.vue')
  },
  {
    path: '/admin/events',
    name: 'AdminEventsPage',
    component: () => import('@/views/library/events.vue')
  },
  {
    path: '/admin/bookings',
    name: 'AdminBookingsPage',
    component: () => import('@/views/library/bookings.vue')
  },
  {
    path: '/admin/assets',
    name: 'AdminAssetsPage',
    component: () => import('@/views/library/assets.vue')
  },
  {
    path: '/admin/posters',
    name: 'AdminPostersPage',
    component: () => import('@/views/library/posters.vue')
  },
  {
    path: '/admin/ai',
    name: 'AdminAiPage',
    component: () => import('@/views/library/settings.vue')
  },
  {
    path: '/admin/settings',
    redirect: '/admin/ai'
  },
  {
    path: '/admin/admins',
    name: 'AdminAccountsPage',
    component: () => import('@/views/library/admins.vue')
  }
]

const router = createRouter({
  routes: staticRoutes,
  history: createWebHashHistory()
})

router.beforeEach((to) => {
  if (to.path.indexOf('/admin') === 0 && to.path !== '/admin/login') {
    if (!localStorage.getItem('annual-meeting-token')) {
      return { path: '/admin/login', query: { redirect: to.fullPath } }
    }
  }
  return true
})

export default router
