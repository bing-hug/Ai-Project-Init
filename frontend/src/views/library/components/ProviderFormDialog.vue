<script setup lang="ts">
import type { AiProvider } from '@/types/annual'

const ARK_BASE = 'https://ark.cn-beijing.volces.com/api/v3'
const ARK_MODEL = 'doubao-seedream-5-5-261028'
const OPENAI_BASE = 'https://api.openai.com/v1'
const OPENAI_MODEL = 'gpt-image-1'

const props = defineProps<{
  open: boolean
  editing: AiProvider | null
  saving: boolean
}>()

const emit = defineEmits<{
  (event: 'update:open', value: boolean): void
  (
    event: 'submit',
    payload: {
      name: string
      protocol: string
      model: string
      baseUrl: string
      apiKey: string
    }
  ): void
}>()

const form = reactive({
  name: '',
  protocol: 'volcengine',
  model: '',
  baseUrl: '',
  apiKey: ''
})

watch(
  () => props.open,
  (open) => {
    if (!open) {
      return
    }
    form.name = props.editing?.name || ''
    form.protocol = props.editing?.protocol || 'volcengine'
    form.model = props.editing?.model || ''
    form.baseUrl = props.editing?.baseUrl || ''
    form.apiKey = ''
  }
)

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

function submit(): void {
  emit('submit', { ...form })
}
</script>

<template>
  <el-dialog
    :model-value="open"
    :title="editing ? '编辑供应商' : '添加供应商'"
    width="560px"
    append-to-body
    @update:model-value="emit('update:open', $event)"
  >
    <el-form :model="form" label-width="96">
      <el-form-item label="供应商名称">
        <el-input
          v-model="form.name"
          maxlength="24"
          placeholder="如 我的 DeepSeek 出图"
        />
      </el-form-item>
      <el-form-item label="接口类型">
        <el-select
          v-model="form.protocol"
          class="w-full"
          :disabled="Boolean(editing?.builtin)"
          @change="onProtocolChange"
        >
          <el-option value="volcengine" label="字节 · 火山方舟（Seedream）" />
          <el-option value="openai" label="OpenAI 兼容接口" />
          <el-option value="mock" label="本地演示（mock）" />
        </el-select>
      </el-form-item>
      <el-form-item label="模型">
        <el-input
          v-model="form.model"
          placeholder="如 doubao-seedream-5-5-261028"
        />
      </el-form-item>
      <el-form-item label="接口地址">
        <el-input
          v-model="form.baseUrl"
          placeholder="https://ark.cn-beijing.volces.com/api/v3"
        />
      </el-form-item>
      <el-form-item label="API Key">
        <el-input
          v-model="form.apiKey"
          type="password"
          show-password
          :placeholder="editing?.hasKey ? editing.apiKeyMasked : '未配置'"
        />
      </el-form-item>
      <div
        class="rounded-8 bg-surface px-12 py-10 font-12 leading-18 text-muted"
      >
        字节方舟使用 ARK_API_KEY；OpenAI 兼容接口填对应服务商的 Base URL
        与模型。留空 Key 会保留原密钥。
      </div>
    </el-form>
    <template #footer>
      <el-button @click="emit('update:open', false)">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit"
        >保存</el-button
      >
    </template>
  </el-dialog>
</template>
