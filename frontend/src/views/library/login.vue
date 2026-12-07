<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { login } from '@/api/annual'
import { saveSession } from '@/hooks/useAuth'

const router = useRouter()
const route = useRoute()
const form = reactive({ username: '', password: '' })
const loading = ref(false)

async function submit(): Promise<void> {
  if (loading.value) {
    return
  }
  if (!form.username.trim() || !form.password) {
    ElMessage.warning('请输入账号与密码')
    return
  }
  loading.value = true
  try {
    const result = await login(form.username.trim(), form.password)
    saveSession(result.token, { username: result.username, role: result.role })
    const redirect = String(route.query.redirect || '/admin')
    const target =
      redirect.startsWith('/') && redirect !== '/admin/login'
        ? redirect
        : '/admin'
    await router.replace(target)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="flex h-full items-center justify-center bg-admin-canvas px-24">
    <div
      class="flex w-880 overflow-hidden rounded-16 border border-line bg-card"
    >
      <div
        class="relative flex w-400 shrink-0 flex-col justify-between overflow-hidden bg-gradient-to-br from-wine to-theme-color px-36 py-40"
      >
        <div class="relative">
          <div class="flex items-center gap-10">
            <div
              class="flex h-36 w-36 items-center justify-center rounded-10 border border-gold"
            >
              <span class="i-tabler-calendar-heart font-16 text-gold" />
            </div>
            <span class="font-12 tracking-1 text-white/60">2026 年会</span>
          </div>
          <div class="mt-56 font-28 font-semibold leading-40 text-white">
            东莞松山湖未来学校
          </div>
          <div class="mt-8 font-14 leading-22 text-white/70">
            年会 · 后台管理
          </div>
        </div>

        <div class="relative">
          <div class="h-3 w-40 rounded-full bg-gold" />
          <div class="mt-12 font-12 leading-18 text-white/70">
            东莞 · 2026 年 12 月
          </div>
        </div>
      </div>

      <div class="flex-1 px-48 py-48">
        <div class="font-20 font-semibold leading-28 text-ink">登录后台</div>
        <div class="mt-4 font-12 leading-18 text-muted">使用管理员账号进入</div>

        <el-form
          class="mt-28"
          :model="form"
          label-position="top"
          size="large"
          @submit.prevent="submit"
        >
          <el-form-item label="账号">
            <el-input
              v-model="form.username"
              placeholder="请输入账号"
              autocomplete="username"
            />
          </el-form-item>
          <el-form-item label="密码">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              show-password
              autocomplete="current-password"
            />
          </el-form-item>
          <el-button
            class="mt-8 w-full"
            type="primary"
            size="large"
            native-type="submit"
            :loading="loading"
          >
            登录
          </el-button>
        </el-form>
      </div>
    </div>
  </div>
</template>
