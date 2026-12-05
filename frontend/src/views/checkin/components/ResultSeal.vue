<script setup lang="ts">
import type { ScanResult } from '@/types/annual'
import './result-seal.css'

defineProps<{
  result: ScanResult
  success: boolean
  title: string
  person: string
  meta: string
}>()

const emit = defineEmits<{ (event: 'resume'): void }>()
</script>

<template>
  <div
    class="result-shell result-seal"
    :class="success ? 'is-success' : 'is-danger'"
  >
    <div class="seal-watermark">
      {{ result.eventName?.match(/\d{4}/)?.[0] || '签到' }}
    </div>
    <div class="seal-head">
      <div class="seal-emblem">
        <span class="seal-emblem-ring" />
        <span class="seal-emblem-inner">
          <svg
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="2"
            stroke-linecap="round"
            stroke-linejoin="round"
          >
            <path v-if="success" d="M5 12.5 10 17.5 19 7.5" />
            <path v-else d="M7 7l10 10M17 7 7 17" />
          </svg>
        </span>
      </div>
      <div class="seal-copy">
        <div class="seal-kicker">年度签到</div>
        <h1>{{ title }}</h1>
        <div v-if="person" class="seal-person">{{ person }}</div>
      </div>
    </div>

    <div class="seal-body">
      <div class="seal-row">
        <span>场次</span>
        <strong>{{ result.eventName || '—' }}</strong>
      </div>
      <div class="seal-row">
        <span>状态</span>
        <strong>{{ success ? '已核销' : '未通过' }}</strong>
      </div>
      <div v-if="meta" class="seal-note">{{ meta }}</div>
    </div>

    <button
      class="result-action seal-action"
      :class="success ? 'seal-action--solid' : 'seal-action--outline'"
      @click="emit('resume')"
    >
      继续扫码
    </button>
  </div>
</template>
