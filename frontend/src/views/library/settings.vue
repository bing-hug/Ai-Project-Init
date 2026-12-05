<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  activateAiProvider,
  deleteAiProvider,
  fetchAiConfig,
  saveAiProvider
} from '@/api/annual'
import type { AiConfig, AiProvider } from '@/types/annual'
import AdminShell from './components/AdminShell.vue'
import ProviderCard from './components/ProviderCard.vue'
import ProviderFormDialog from './components/ProviderFormDialog.vue'
import ProviderHero from './components/ProviderHero.vue'

const config = ref<AiConfig | null>(null)
const loading = ref(true)
const saving = ref(false)
const activating = ref('')
const dialogOpen = ref(false)
const editing = ref<AiProvider | null>(null)

const activeProvider = computed(
  () =>
    config.value?.providers.find(
      (item) => item.id === config.value?.activeProviderId
    ) ?? null
)
const customCount = computed(
  () => config.value?.providers.filter((item) => !item.builtin).length ?? 0
)

async function load(): Promise<void> {
  loading.value = true
  try {
    config.value = await fetchAiConfig()
  } finally {
    loading.value = false
  }
}

function openCreate(): void {
  editing.value = null
  dialogOpen.value = true
}

function openEdit(provider: AiProvider): void {
  editing.value = provider
  dialogOpen.value = true
}

async function submit(payload: {
  name: string
  protocol: string
  model: string
  baseUrl: string
  apiKey: string
}): Promise<void> {
  if (!payload.name.trim()) {
    ElMessage.warning('请填写供应商名称')
    return
  }
  saving.value = true
  try {
    config.value = await saveAiProvider({
      id: editing.value?.id,
      name: payload.name.trim(),
      protocol: payload.protocol,
      model: payload.model.trim(),
      baseUrl: payload.baseUrl.trim(),
      apiKey: payload.apiKey || undefined
    })
    dialogOpen.value = false
    ElMessage.success('已保存')
  } finally {
    saving.value = false
  }
}

async function activate(provider: AiProvider): Promise<void> {
  if (provider.id === config.value?.activeProviderId) {
    return
  }
  activating.value = provider.id
  try {
    config.value = await activateAiProvider(provider.id)
    ElMessage.success(`已切换到 ${provider.name}`)
  } finally {
    activating.value = ''
  }
}

async function remove(provider: AiProvider): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `删除后不可恢复，确定删除「${provider.name}」？`,
      '删除供应商',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  await deleteAiProvider(provider.id)
  await load()
  ElMessage.success('已删除')
}

onMounted(load)
</script>

<template>
  <AdminShell>
    <div class="flex items-end justify-between">
      <div>
        <div class="page-kicker">AI SERVICE</div>
        <div class="mt-4 font-28 font-semibold leading-36 text-ink">
          AI 服务
        </div>
        <div class="mt-4 font-14 leading-22 text-muted">
          管理出图供应商与密钥，当前使用的供应商即时生效
        </div>
      </div>
      <el-button type="primary" @click="openCreate">
        <span class="i-tabler-plus mr-4 font-16" />添加供应商
      </el-button>
    </div>

    <div v-loading="loading" class="mt-20">
      <ProviderHero
        :active-provider="activeProvider"
        :provider-count="config?.providers.length || 0"
        :custom-count="customCount"
      />

      <div class="mt-20 grid grid-cols-1 gap-16 lg:grid-cols-2 xl:grid-cols-3">
        <ProviderCard
          v-for="provider in config?.providers || []"
          :key="provider.id"
          :provider="provider"
          :active="provider.id === config?.activeProviderId"
          :activating="activating === provider.id"
          @activate="activate(provider)"
          @edit="openEdit(provider)"
          @remove="remove(provider)"
        />
        <button
          class="flex min-h-200 flex-col items-center justify-center rounded-12 border border-dashed border-theme-color/35 bg-theme-color/5 px-20 py-20 text-theme-color transition-colors hover:bg-theme-color/10"
          @click="openCreate"
        >
          <span
            class="flex h-40 w-40 items-center justify-center rounded-full bg-theme-color/12"
          >
            <span class="i-tabler-plus font-20" />
          </span>
          <span class="mt-12 font-14 font-semibold">添加供应商</span>
          <span class="mt-4 font-12 text-muted"
            >支持字节方舟与 OpenAI 兼容接口</span
          >
        </button>
      </div>
    </div>

    <ProviderFormDialog
      :open="dialogOpen"
      :editing="editing"
      :saving="saving"
      @update:open="dialogOpen = $event"
      @submit="submit"
    />
  </AdminShell>
</template>
