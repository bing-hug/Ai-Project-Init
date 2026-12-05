<script setup lang="ts">
defineProps<{
  label: string
  value: number | string
  tone?: 'default' | 'theme'
  icon?: string
  hint?: string
}>()
</script>

<template>
  <div class="card-base relative overflow-hidden px-24 py-20">
    <div class="relative flex items-center justify-between">
      <span class="font-12 tracking-1 text-muted">{{ label }}</span>
      <span v-if="icon" :class="icon" class="font-16 text-theme-color/60" />
    </div>
    <div
      class="relative mt-8 font-28 font-semibold leading-36 tabular-nums"
      :class="tone === 'theme' ? 'text-theme-color' : 'text-ink'"
    >
      {{ value }}
    </div>
    <div class="relative mt-10 flex items-center gap-8">
      <span
        class="h-3 w-24 rounded-full"
        :class="tone === 'theme' ? 'bg-theme-color' : 'bg-line'"
      />
      <span v-if="hint" class="font-12 leading-18 text-muted">{{ hint }}</span>
    </div>
  </div>
</template>
