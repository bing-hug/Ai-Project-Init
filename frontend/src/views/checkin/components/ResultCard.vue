<script setup lang="ts">
import type { ScanResult } from '@/types/annual'
import './result-card.css'

defineProps<{
  result: ScanResult
  success: boolean
  title: string
  person: string
  meta: string
  kicker: string
}>()

const emit = defineEmits<{ (event: 'resume'): void }>()
</script>

<template>
  <div
    class="result-shell result-card"
    :class="success ? 'is-success' : 'is-danger'"
  >
    <div class="card-panel">
      <div class="card-mark">
        <svg
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="2.1"
          stroke-linecap="round"
          stroke-linejoin="round"
        >
          <path v-if="success" d="M5 12.5 10 17.5 19 7.5" />
          <path v-else d="M7 7l10 10M17 7 7 17" />
        </svg>
      </div>
      <div class="card-kicker">
        <span>{{ result.eventName || '签到核销' }}</span>
        <span>{{ kicker }}</span>
      </div>
      <h1>{{ title }}</h1>
      <div v-if="person" class="card-person">{{ person }}</div>
      <div v-if="meta" class="card-meta">{{ meta }}</div>

      <button
        class="result-action card-action"
        :class="success ? 'card-action--solid' : 'card-action--outline'"
        @click="emit('resume')"
      >
        继续扫码
      </button>
    </div>
  </div>
</template>
