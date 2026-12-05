<script setup lang="ts">
import type { AiProvider } from '@/types/annual'

const props = defineProps<{
  provider: AiProvider
  active: boolean
  activating: boolean
}>()
const emit = defineEmits<{
  (event: 'activate'): void
  (event: 'edit'): void
  (event: 'remove'): void
}>()

const protocolLabel: Record<string, string> = {
  volcengine: '字节方舟',
  openai: 'OpenAI 兼容',
  mock: '本地演示'
}

const iconBoxClass = computed(() => {
  if (props.provider.protocol === 'volcengine') {
    return 'bg-theme-color text-white'
  }
  if (props.provider.protocol === 'openai') {
    return 'bg-surface text-ink'
  }
  return 'bg-line text-muted'
})

const iconClass = computed(() => {
  if (props.provider.protocol === 'volcengine') {
    return 'i-tabler-bolt'
  }
  if (props.provider.protocol === 'openai') {
    return 'i-tabler-sparkles'
  }
  return 'i-tabler-flask'
})
</script>

<template>
  <div
    class="group flex flex-col rounded-12 border bg-card px-20 py-20 transition-colors"
    :class="active ? 'border-theme-color' : 'border-line hover:border-surface'"
  >
    <div class="flex items-start justify-between gap-12">
      <div class="flex min-w-0 items-center gap-12">
        <div
          class="flex h-40 w-40 shrink-0 items-center justify-center rounded-10"
          :class="iconBoxClass"
        >
          <span :class="iconClass" class="font-16 font-semibold" />
        </div>
        <div class="min-w-0">
          <div class="truncate font-16 font-semibold leading-24 text-ink">
            {{ provider.name }}
          </div>
          <div class="mt-2 flex items-center gap-6 font-12 text-muted">
            <span>{{
              protocolLabel[provider.protocol] || provider.protocol
            }}</span>
            <span
              v-if="provider.builtin"
              class="rounded-full bg-surface px-6 py-1"
              >内置</span
            >
            <span
              v-else
              class="rounded-full bg-theme-color/12 px-6 py-1 text-theme-color"
              >自定义</span
            >
          </div>
        </div>
      </div>
      <span
        v-if="active"
        class="shrink-0 rounded-full bg-theme-color/12 px-8 py-3 font-12 text-theme-color"
        >使用中</span
      >
    </div>

    <div class="mt-18 space-y-8 font-12 leading-20">
      <div class="flex items-center justify-between gap-12">
        <span class="shrink-0 text-muted">模型</span>
        <span class="truncate text-right text-ink">{{
          provider.model || '未配置'
        }}</span>
      </div>
      <div class="flex items-center justify-between gap-12">
        <span class="shrink-0 text-muted">接口</span>
        <span class="truncate text-right text-muted">{{
          provider.baseUrl || '—'
        }}</span>
      </div>
      <div class="flex items-center justify-between gap-12">
        <span class="shrink-0 text-muted">密钥</span>
        <span :class="provider.hasKey ? 'text-ink' : 'text-muted'">
          {{ provider.hasKey ? provider.apiKeyMasked : '未配置' }}
        </span>
      </div>
    </div>

    <div
      class="mt-18 flex items-center justify-between border-t border-line pt-14"
    >
      <el-button
        v-if="!active"
        text
        type="primary"
        :loading="activating"
        @click="emit('activate')"
        >设为当前</el-button
      >
      <span v-else class="font-12 text-theme-color">正在使用</span>
      <div class="flex items-center gap-2">
        <el-button text @click="emit('edit')">编辑</el-button>
        <el-button
          v-if="!provider.builtin && !active"
          text
          type="danger"
          @click="emit('remove')"
          >删除</el-button
        >
      </div>
    </div>
  </div>
</template>
