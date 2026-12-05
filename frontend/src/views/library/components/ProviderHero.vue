<script setup lang="ts">
import type { AiProvider } from '@/types/annual'

defineProps<{
  activeProvider: AiProvider | null
  providerCount: number
  customCount: number
}>()

const protocolLabel: Record<string, string> = {
  volcengine: '字节方舟',
  openai: 'OpenAI 兼容',
  mock: '本地演示'
}
</script>

<template>
  <div class="relative overflow-hidden rounded-16 bg-wine px-28 py-24">
    <span
      class="absolute -right-32 -top-32 h-280 w-280 rounded-full border border-gold/15"
    />
    <div class="relative flex items-start justify-between gap-24">
      <div>
        <div class="flex items-center gap-8 font-12 leading-18 text-white/70">
          <span class="h-6 w-6 rounded-full bg-gold" />
          当前使用中
        </div>
        <div class="mt-10 font-20 font-semibold leading-28 text-white">
          {{ activeProvider?.name || '未选择供应商' }}
        </div>
        <div
          class="mt-6 flex flex-wrap items-center gap-8 font-12 text-white/70"
        >
          <span class="rounded-full border border-white/15 px-8 py-2">
            {{
              protocolLabel[activeProvider?.protocol || ''] ||
              activeProvider?.protocol ||
              '—'
            }}
          </span>
          <span class="rounded-full border border-white/15 px-8 py-2">
            {{ activeProvider?.model || '未配置模型' }}
          </span>
          <span
            class="rounded-full px-8 py-2"
            :class="
              activeProvider?.hasKey
                ? 'bg-gold/15 text-gold'
                : 'bg-white/10 text-white/60'
            "
          >
            {{ activeProvider?.hasKey ? 'API Key 已配置' : 'API Key 未配置' }}
          </span>
        </div>
      </div>
      <div class="hidden text-right md:block">
        <div class="font-12 tracking-2 text-gold/70">PROVIDERS</div>
        <div class="mt-4 font-28 font-semibold tabular-nums text-white">
          {{ providerCount }}
        </div>
        <div class="mt-2 font-12 text-white/60">
          自定义 {{ customCount }} 个
        </div>
      </div>
    </div>
  </div>
</template>
