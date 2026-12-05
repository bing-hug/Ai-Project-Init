<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { changePassword } from '@/api/annual'
import { clearSession, getSessionUser } from '@/hooks/useAuth'

const route = useRoute()
const router = useRouter()
const user = getSessionUser()
const pwdOpen = ref(false)
const pwdSaving = ref(false)
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const menus = computed(() => {
  const items = [
    {
      path: '/admin',
      label: '概览',
      icon: 'i-tabler-layout-dashboard',
      en: 'Overview'
    },
    {
      path: '/admin/events',
      label: '场次管理',
      icon: 'i-tabler-calendar-event',
      en: 'Events'
    },
    {
      path: '/admin/bookings',
      label: '预约名单',
      icon: 'i-tabler-users',
      en: 'Guests'
    },
    {
      path: '/admin/assets',
      label: '打卡素材',
      icon: 'i-tabler-shirt',
      en: 'Styles'
    },
    {
      path: '/admin/posters',
      label: '海报管理',
      icon: 'i-tabler-photo',
      en: 'Posters'
    },
    {
      path: '/admin/ai',
      label: 'AI 服务',
      icon: 'i-tabler-sparkles',
      en: 'AI Service'
    }
  ]
  if (user?.role === 'ADMIN') {
    items.push({
      path: '/admin/admins',
      label: '管理员',
      icon: 'i-tabler-shield-lock',
      en: 'Admins'
    })
  }
  return items
})

const activePath = computed(() => {
  const hit = menus.value
    .filter((item) => item.path !== '/admin')
    .find((item) => route.path.indexOf(item.path) === 0)
  return hit ? hit.path : '/admin'
})

const currentLabel = computed(
  () =>
    menus.value.find((item) => item.path === activePath.value)?.label ?? '概览'
)

async function savePassword(): Promise<void> {
  if (!pwd.oldPassword || pwd.newPassword.length < 6) {
    ElMessage.warning('新密码至少 6 位')
    return
  }
  if (pwd.newPassword !== pwd.confirm) {
    ElMessage.warning('两次输入不一致')
    return
  }
  pwdSaving.value = true
  try {
    await changePassword(pwd.oldPassword, pwd.newPassword)
    pwdOpen.value = false
    pwd.oldPassword = ''
    pwd.newPassword = ''
    pwd.confirm = ''
    ElMessage.success('密码已更新')
  } finally {
    pwdSaving.value = false
  }
}

function logout(): void {
  clearSession()
  router.push('/admin/login')
}
</script>

<template>
  <div class="admin-shell flex h-full bg-admin-canvas">
    <aside
      class="relative flex w-240 shrink-0 flex-col overflow-hidden border-r border-white/10 bg-wine-dark"
    >
      <div class="relative flex h-72 items-center gap-12 px-20">
        <div
          class="flex h-40 w-40 items-center justify-center rounded-10 border border-gold"
        >
          <span class="i-tabler-calendar-heart font-16 text-gold" />
        </div>
        <div class="leading-tight">
          <div class="font-16 font-semibold text-white">年会后台管理</div>
        </div>
      </div>

      <nav class="relative mt-8 flex-1 px-12">
        <router-link
          v-for="item in menus"
          :key="item.path"
          :to="item.path"
          class="group relative mb-4 flex h-44 items-center gap-12 rounded-8 px-12 font-14 transition-colors"
          :class="
            activePath === item.path
              ? 'bg-white/8 font-semibold text-white'
              : 'text-white/60 hover:bg-white/5 hover:text-white'
          "
        >
          <span
            class="absolute left-0 top-10 h-24 w-3 rounded-r-full"
            :class="activePath === item.path ? 'bg-gold' : 'opacity-0'"
          />
          <span :class="item.icon" class="font-16" />
          <span class="flex-1">{{ item.label }}</span>
        </router-link>
      </nav>
    </aside>

    <div class="flex min-w-0 flex-1 flex-col">
      <header
        class="flex h-64 shrink-0 items-center justify-between border-b border-line px-24"
      >
        <div class="flex items-center gap-8 font-14">
          <span class="text-muted">年会后台</span>
          <span class="text-muted">/</span>
          <span class="font-semibold text-ink">{{ currentLabel }}</span>
        </div>
        <div class="flex items-center gap-16">
          <button
            class="flex items-center gap-8 rounded-full border border-line bg-card px-12 py-4 transition-colors hover:border-theme-color/40"
            title="修改密码"
            @click="pwdOpen = true"
          >
            <span
              class="flex h-24 w-24 items-center justify-center rounded-full bg-theme-color font-12 font-semibold text-white"
            >
              {{ (user?.username || 'A').slice(0, 1).toUpperCase() }}
            </span>
            <span class="font-12 leading-18 text-ink">{{
              user?.username
            }}</span>
            <span
              class="rounded-full bg-theme-color/12 px-8 py-1 font-12 text-theme-color"
            >
              {{ user?.role === 'ADMIN' ? '超级管理员' : '管理员' }}
            </span>
            <span class="i-tabler-chevron-down font-12 text-muted" />
          </button>
          <el-button text @click="logout">
            <span class="i-tabler-logout mr-4 font-16" />退出
          </el-button>
        </div>
      </header>
      <main class="min-h-0 flex-1 overflow-y-auto px-28 py-24">
        <slot />
      </main>
    </div>

    <el-dialog v-model="pwdOpen" title="修改密码" width="440px" append-to-body>
      <el-form :model="pwd" label-width="88">
        <el-form-item label="原密码">
          <el-input v-model="pwd.oldPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input
            v-model="pwd.newPassword"
            type="password"
            show-password
            placeholder="至少 6 位"
          />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input v-model="pwd.confirm" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdOpen = false">取消</el-button>
        <el-button type="primary" :loading="pwdSaving" @click="savePassword"
          >更新密码</el-button
        >
      </template>
    </el-dialog>
  </div>
</template>
