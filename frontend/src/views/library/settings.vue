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

const ARK_BASE = 'https://ark.cn-beijing.volces.com/api/v3'
const ARK_MODEL = 'doubao-seedream-4-0-250828'
const OPENAI_BASE = 'https://api.openai.com/v1'
const OPENAI_MODEL = 'gpt-image-1'

const config = ref<AiConfig | null>(null)
const loading = ref(true)
const saving = ref(false)
const activating = ref('')
const dialogOpen = ref(false)
const editing = ref<AiProvider | null>(null)
const form = reactive({
  name: '',
  protocol: 'volcengine',
  model: '',
  baseUrl: '',
  apiKey: ''
})

const activeProvider = computed(
  () => config.value?.providers.find((item) => item.id === config.value?.activeProviderId) ?? null
)
const customCount = computed(
  () => config.value?.providers.filter((item) => !item.builtin).length ?? 0
)

const protocolLabel: Record<string, string> = {
  volcengine: '字节方舟',
  openai: 'OpenAI 兼容',
  mock: '本地演示'
}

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
  form.name = ''
  form.protocol = 'volcengine'
  form.model = ARK_MODEL
  form.baseUrl = ARK_BASE
  form.apiKey = ''
  dialogOpen.value = true
}

function openEdit(provider: AiProvider): void {
  editing.value = provider
  form.name = provider.name
  form.protocol = provider.protocol
  form.model = provider.model
  form.baseUrl = provider.baseUrl
  form.apiKey = ''
  dialogOpen.value = true
}

function onProtocolChange(): void {
  if (form.protocol === 'volcengine') {
    if (!form.model || form.model.startsWith('gpt-image')) {
      form.model = ARK_MODEL
    }
    if (!form.baseUrl || form.baseUrl.includes('api.openai.com')) {
      form.baseUrl = ARK_BASE
    }
  } else if (form.protocol === 'openai') {
    if (!form.model || form.model.startsWith('doubao-')) {
      form.model = OPENAI_MODEL
    }
    if (!form.baseUrl || form.baseUrl.includes('volces.com')) {
      form.baseUrl = OPENAI_BASE
    }
  }
}

async function submit(): Promise<void> {
  if (!form.name.trim()) {
    ElMessage.warning('请填写供应商名称')
    return
  }
  saving.value = true
  try {
    config.value = await saveAiProvider({
      id: editing.value?.id,
      name: form.name.trim(),
      protocol: form.protocol,
      model: form.model.trim(),
      baseUrl: form.baseUrl.trim(),
      apiKey: form.apiKey || undefined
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
        <div class="mt-4 font-28 font-semibold leading-36 text-ink">AI 服务</div>
        <div class="mt-4 font-14 leading-22 text-muted">
          管理出图供应商与密钥，当前使用的供应商即时生效
        </div>
      </div>
      <el-button type="primary" @click="openCreate">
        <span class="i-tabler-plus mr-4 font-16" />添加供应商
      </el-button>
    </div>

    <div v-loading="loading" class="mt-20">
      <div
        class="relative overflow-hidden rounded-16 bg-rail-gradient px-28 py-24 text-white shadow-[0_18px_40px_-24px_rgba(9,22,42,0.9)]"
      >
        <div class="pointer-events-none absolute -right-24 -top-32 h-200 w-200 rounded-full border border-white/10" />
        <div class="pointer-events-none absolute right-24 top-10 h-100 w-100 rounded-full bg-theme-color/20 blur-24" />
        <div class="relative flex items-start justify-between gap-24">
          <div>
            <div class="flex items-center gap-8 font-12 leading-18 text-white/55">
              <span class="h-6 w-6 rounded-full bg-emerald-400 shadow-[0_0_0_4px_rgba(52,211,153,0.15)]" />
              当前使用中
            </div>
            <div class="mt-10 font-24 font-semibold leading-32">
              {{ activeProvider?.name || '未选择供应商' }}
            </div>
            <div class="mt-6 flex flex-wrap items-center gap-8 font-12 text-white/65">
              <span class="rounded-full border border-white/15 px-8 py-2">
                {{ protocolLabel[activeProvider?.protocol || ''] || activeProvider?.protocol || '—' }}
              </span>
              <span class="rounded-full border border-white/15 px-8 py-2">
                {{ activeProvider?.model || '未配置模型' }}
              </span>
              <span
                class="rounded-full px-8 py-2"
                :class="activeProvider?.hasKey ? 'bg-emerald-400/15 text-emerald-200' : 'bg-amber-300/15 text-amber-200'"
              >
                {{ activeProvider?.hasKey ? 'API Key 已配置' : 'API Key 未配置' }}
              </span>
            </div>
          </div>
          <div class="hidden text-right md:block">
            <div class="font-10 tracking-2 text-white/35">PROVIDERS</div>
            <div class="mt-4 font-28 font-semibold tabular-nums text-white/90">
              {{ config?.providers.length || 0 }}
            </div>
            <div class="mt-2 font-12 text-white/45">自定义 {{ customCount }} 个</div>
          </div>
        </div>
      </div>

      <div class="mt-20 grid grid-cols-1 gap-16 lg:grid-cols-2 xl:grid-cols-3">
        <div
          v-for="provider in config?.providers || []"
          :key="provider.id"
          class="group flex flex-col rounded-12 border bg-white px-20 py-20 transition-all"
          :class="
            provider.id === config?.activeProviderId
              ? 'border-theme-color shadow-[0_14px_32px_-24px_rgba(58,180,236,0.9)]'
              : 'border-hairline/80 hover:-translate-y-2 hover:shadow-[0_16px_36px_-26px_rgba(16,35,58,0.45)]'
          "
        >
          <div class="flex items-start justify-between gap-12">
            <div class="flex min-w-0 items-center gap-12">
              <div
                class="flex h-40 w-40 shrink-0 items-center justify-center rounded-10 text-white"
                :class="provider.protocol === 'volcengine' ? 'bg-brand-gradient' : provider.protocol === 'openai' ? 'bg-[#101828]' : 'bg-[#8A94A6]'"
              >
                <span
                  class="font-16 font-semibold"
                  :class="provider.protocol === 'volcengine' ? 'i-tabler-bolt' : provider.protocol === 'openai' ? 'i-tabler-sparkles' : 'i-tabler-flask'"
                />
              </div>
              <div class="min-w-0">
                <div class="truncate font-16 font-semibold leading-24 text-ink">{{ provider.name }}</div>
                <div class="mt-2 flex items-center gap-6 font-11 text-muted">
                  <span>{{ protocolLabel[provider.protocol] || provider.protocol }}</span>
                  <span v-if="provider.builtin" class="rounded-full bg-surface-strong px-6 py-1">内置</span>
                  <span v-else class="rounded-full bg-theme-color/10 px-6 py-1 text-theme-color">自定义</span>
                </div>
              </div>
            </div>
            <span
              v-if="provider.id === config?.activeProviderId"
              class="shrink-0 rounded-full bg-emerald-50 px-8 py-3 font-10 text-emerald-600"
            >使用中</span>
          </div>

          <div class="mt-18 space-y-8 font-12 leading-20">
            <div class="flex items-center justify-between gap-12">
              <span class="shrink-0 text-muted">模型</span>
              <span class="truncate text-right text-ink">{{ provider.model || '未配置' }}</span>
            </div>
            <div class="flex items-center justify-between gap-12">
              <span class="shrink-0 text-muted">接口</span>
              <span class="truncate text-right text-ink/70">{{ provider.baseUrl || '—' }}</span>
            </div>
            <div class="flex items-center justify-between gap-12">
              <span class="shrink-0 text-muted">密钥</span>
              <span :class="provider.hasKey ? 'text-emerald-600' : 'text-amber-600'">
                {{ provider.hasKey ? provider.apiKeyMasked : '未配置' }}
              </span>
            </div>
          </div>

          <div class="mt-18 flex items-center justify-between border-t border-hairline/70 pt-14">
            <el-button
              v-if="provider.id !== config?.activeProviderId"
              text
              type="primary"
              :loading="activating === provider.id"
              @click="activate(provider)"
            >设为当前</el-button>
            <span v-else class="font-12 text-theme-color">正在使用</span>
            <div class="flex items-center gap-2">
              <el-button text @click="openEdit(provider)">编辑</el-button>
              <el-button
                v-if="!provider.builtin && provider.id !== config?.activeProviderId"
                text
                type="danger"
                @click="remove(provider)"
              >删除</el-button>
            </div>
          </div>
        </div>

        <button
          class="flex min-h-200 flex-col items-center justify-center rounded-12 border border-dashed border-theme-color/35 bg-theme-color/5 px-20 py-20 text-theme-color transition-colors hover:bg-theme-color/10"
          @click="openCreate"
        >
          <span class="flex h-40 w-40 items-center justify-center rounded-full bg-theme-color/12">
            <span class="i-tabler-plus font-20" />
          </span>
          <span class="mt-12 font-14 font-semibold">添加供应商</span>
          <span class="mt-4 font-11 text-theme-color/60">支持字节方舟与 OpenAI 兼容接口</span>
        </button>
      </div>
    </div>

    <el-dialog
      v-model="dialogOpen"
      :title="editing ? '编辑供应商' : '添加供应商'"
      width="560px"
      append-to-body
    >
      <el-form :model="form" label-width="96">
        <el-form-item label="供应商名称">
          <el-input v-model="form.name" maxlength="24" placeholder="如 我的 DeepSeek 出图" />
        </el-form-item>
        <el-form-item label="接口类型">
          <el-select v-model="form.protocol" class="w-full" :disabled="Boolean(editing?.builtin)" @change="onProtocolChange">
            <el-option value="volcengine" label="字节 · 火山方舟（Seedream）" />
            <el-option value="openai" label="OpenAI 兼容接口" />
            <el-option value="mock" label="本地演示（mock）" />
          </el-select>
        </el-form-item>
        <el-form-item label="模型">
          <el-input v-model="form.model" placeholder="如 doubao-seedream-4-0-250828" />
        </el-form-item>
        <el-form-item label="接口地址">
          <el-input v-model="form.baseUrl" placeholder="https://ark.cn-beijing.volces.com/api/v3" />
        </el-form-item>
        <el-form-item label="API Key">
          <el-input
            v-model="form.apiKey"
            type="password"
            show-password
            :placeholder="editing?.hasKey ? editing.apiKeyMasked : '未配置'"
          />
        </el-form-item>
        <div class="rounded-8 bg-surface-mist px-12 py-10 font-12 leading-18 text-muted">
          字节方舟使用 ARK_API_KEY；OpenAI 兼容接口填对应服务商的 Base URL 与模型。留空 Key 会保留原密钥。
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogOpen = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </AdminShell>
</template>
