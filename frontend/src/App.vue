<script setup lang="ts">
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import { useSessionHeartbeat } from '@/hooks/useAuth'
import AdminShell from '@/views/library/components/AdminShell.vue'

useSessionHeartbeat()

const route = useRoute()
const showAdminShell = computed(
  () => route.path.startsWith('/admin') && route.path !== '/admin/login'
)
</script>

<template>
  <el-config-provider :locale="zhCn">
    <AdminShell v-if="showAdminShell">
      <router-view />
    </AdminShell>
    <router-view v-else />
  </el-config-provider>
</template>

<style scoped></style>
