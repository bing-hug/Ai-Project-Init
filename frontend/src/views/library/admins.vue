<script setup lang="ts">
import { ElMessage } from 'element-plus'
import {
  createAdmin,
  fetchAdmins,
  resetAdminPassword,
  setAdminEnabled,
  updateAdminRole
} from '@/api/annual'
import type { AdminAccount, AdminRole } from '@/types/annual'
import { formatDateTime } from '@/utils/datetime'
import AdminShell from './components/AdminShell.vue'

const list = ref<AdminAccount[]>([])
const loading = ref(true)
const createOpen = ref(false)
const resetOpen = ref(false)
const target = ref<AdminAccount | null>(null)
const form = reactive({
  username: '',
  password: '',
  role: 'MANAGER' as AdminRole
})
const newPassword = ref('')

async function load(): Promise<void> {
  loading.value = true
  try {
    list.value = await fetchAdmins()
  } finally {
    loading.value = false
  }
}

function openCreate(): void {
  form.username = ''
  form.password = ''
  form.role = 'MANAGER'
  createOpen.value = true
}

async function submitCreate(): Promise<void> {
  if (!form.username.trim() || form.password.length < 6) {
    ElMessage.warning('账号至少 2 位，密码至少 6 位')
    return
  }
  await createAdmin({
    username: form.username.trim(),
    password: form.password,
    role: form.role
  })
  createOpen.value = false
  ElMessage.success('已新增')
  await load()
}

async function changeRole(row: AdminAccount, role: AdminRole): Promise<void> {
  try {
    await updateAdminRole(row.id, role)
    ElMessage.success('角色已更新')
  } finally {
    await load()
  }
}

async function toggle(row: AdminAccount): Promise<void> {
  try {
    await setAdminEnabled(row.id, !row.enabled)
    ElMessage.success(row.enabled ? '已停用' : '已启用')
  } finally {
    await load()
  }
}

function openReset(row: AdminAccount): void {
  target.value = row
  newPassword.value = ''
  resetOpen.value = true
}

async function submitReset(): Promise<void> {
  if (!target.value || newPassword.value.length < 6) {
    ElMessage.warning('新密码至少 6 位')
    return
  }
  await resetAdminPassword(target.value.id, newPassword.value)
  resetOpen.value = false
  ElMessage.success('密码已重置')
}

onMounted(load)
</script>

<template>
  <AdminShell>
    <div class="flex items-end justify-between">
      <div>
        <div class="page-kicker">ADMINS</div>
        <div class="mt-4 font-28 font-semibold leading-36 text-ink">管理员</div>
        <div class="mt-4 font-14 leading-22 text-muted">
          谁可以进后台、能看到哪些入口
        </div>
      </div>
      <el-button type="primary" @click="openCreate">新增管理员</el-button>
    </div>

    <div class="mt-24 card-base overflow-hidden pl-12 pr-12 pt-4">
      <el-table
        v-loading="loading"
        :data="list"
        size="large"
        class="admin-table"
      >
        <el-table-column prop="username" label="账号" min-width="200" />
        <el-table-column label="角色" width="200">
          <template v-slot:default="{ row }">
            <el-select
              :model-value="row.role"
              class="w-140"
              @change="(value: AdminRole) => changeRole(row, value)"
            >
              <el-option value="ADMIN" label="超级管理员" />
              <el-option value="MANAGER" label="管理员" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template v-slot:default="{ row }">
            <el-tag :type="row.enabled ? 'success' : 'info'">
              {{ row.enabled ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最近登录" min-width="200">
          <template v-slot:default="{ row }">
            <span class="tabular-nums">{{
              formatDateTime(row.lastLoginAt) || '—'
            }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" align="right">
          <template v-slot:default="{ row }">
            <el-button text @click="openReset(row)">重置密码</el-button>
            <el-button
              text
              :type="row.enabled ? 'danger' : 'primary'"
              @click="toggle(row)"
            >
              {{ row.enabled ? '停用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="createOpen" title="新增管理员" width="520">
      <el-form :model="form" label-width="96">
        <el-form-item label="账号">
          <el-input v-model="form.username" maxlength="20" />
        </el-form-item>
        <el-form-item label="初始密码">
          <el-input v-model="form.password" type="password" show-password />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.role" class="w-full">
            <el-option value="MANAGER" label="管理员" />
            <el-option value="ADMIN" label="超级管理员" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createOpen = false">取消</el-button>
        <el-button type="primary" @click="submitCreate">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resetOpen" title="重置密码" width="480">
      <el-form label-width="96">
        <el-form-item label="账号">
          <span class="text-ink">{{ target?.username }}</span>
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="newPassword" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetOpen = false">取消</el-button>
        <el-button type="primary" @click="submitReset">确认重置</el-button>
      </template>
    </el-dialog>
  </AdminShell>
</template>
