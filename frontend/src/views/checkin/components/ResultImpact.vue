<script setup lang="ts">
import type { ScanResult } from '@/types/annual'
import './result-impact.css'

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
    class="result-shell result-impact"
    :class="success ? 'is-success' : 'is-danger'"
  >
    <div class="impact-orbit orbit-one" />
    <div class="impact-orbit orbit-two" />
    <div class="impact-orbit orbit-three" />

    <div class="impact-body">
      <div class="impact-kicker">{{ kicker }}</div>
      <div class="result-mark">
        <svg
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          stroke-width="2.2"
          stroke-linecap="round"
          stroke-linejoin="round"
        >
          <path v-if="success" d="M5 12.5 10 17.5 19 7.5" />
          <path v-else d="M7 7l10 10M17 7 7 17" />
        </svg>
      </div>
      <h1 :class="{ 'is-long': title.length > 4 }">{{ title }}</h1>
      <div v-if="person" class="impact-person">{{ person }}</div>
      <div v-if="meta" class="impact-meta">{{ meta }}</div>
    </div>

    <button
      class="result-action impact-action"
      :class="success ? 'impact-action--solid' : 'impact-action--outline'"
      @click="emit('resume')"
    >
      <span>继续扫码</span>
      <span class="action-arrow">→</span>
    </button>
  </div>
</template>
