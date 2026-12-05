<script setup lang="ts">
import type { EventItem } from '@/types/annual'
import { formatTimeRange } from '@/utils/datetime'

defineProps<{
  current: EventItem
  statusText: string
  signedRate: number
}>()
</script>

<template>
  <div class="relative mt-24 overflow-hidden rounded-16 bg-wine px-28 py-24">
    <span
      class="absolute -right-40 -top-40 h-320 w-320 rounded-full border border-gold/15"
    />
    <span
      class="absolute -bottom-56 -left-24 h-280 w-280 rounded-full border border-gold/10"
    />
    <div class="relative flex items-end justify-between">
      <div>
        <div class="font-12 tracking-2 text-gold/70">2026 年会</div>
        <div class="mt-8 flex items-center gap-12">
          <span class="font-28 font-semibold leading-36 text-white">{{
            current.name
          }}</span>
          <span
            v-if="statusText"
            class="flex items-center gap-6 rounded-full border border-white/15 bg-white/10 px-10 py-3 font-12 text-white/70"
          >
            <span class="h-6 w-6 rounded-full bg-gold" />{{ statusText }}
          </span>
        </div>
        <div class="mt-6 font-14 leading-22 text-white/60">
          {{ formatTimeRange(current.startAt, current.endAt) }}
        </div>
      </div>
      <div class="text-right">
        <div class="font-12 tracking-1 text-white/60">核销率</div>
        <div
          class="mt-4 font-48 font-semibold leading-56 tabular-nums text-gold"
        >
          {{ signedRate }}%
        </div>
      </div>
    </div>

    <div class="relative mt-20 h-6 overflow-hidden rounded-full bg-white/10">
      <div
        class="h-full rounded-full bg-gold transition-all"
        :style="{ width: signedRate + '%' }"
      />
    </div>
  </div>
</template>
