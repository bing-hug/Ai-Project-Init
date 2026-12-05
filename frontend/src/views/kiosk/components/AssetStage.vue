<script setup lang="ts">
import type { KioskAsset } from '@/types/annual'
import '../photo.style.css'

defineProps<{
  title: string
  hint: string
  emptyText: string
  assets: KioskAsset[]
  selectedId: string
  pageCount: number
  page: number
  pageLabel: string
}>()

const emit = defineEmits<{
  (event: 'choose', item: KioskAsset): void
  (event: 'changePage', delta: number): void
}>()
</script>

<template>
  <section class="stage style-stage">
    <div class="style-layout">
      <header class="asset-heading">
        <div class="asset-kicker">AI 照相馆 · 造型准备</div>
        <h1 class="asset-title">{{ title }}</h1>
        <p class="asset-hint">{{ hint }}</p>
      </header>

      <div v-if="assets.length" class="style-grid asset-grid">
        <button
          v-for="item in assets"
          :key="item.id"
          type="button"
          class="style-card"
          :class="{ selected: item.id === selectedId }"
          @click="emit('choose', item)"
        >
          <div class="style-image">
            <img v-if="item.imageUrl" :src="item.imageUrl" :alt="item.name" />
            <div v-else class="thumb-fallback">{{ item.name.slice(0, 1) }}</div>
          </div>
          <div class="style-meta">
            <span class="style-name">{{ item.name }}</span>
            <span v-if="item.id === selectedId" class="asset-check">已选</span>
          </div>
        </button>
      </div>

      <div v-else class="empty-templates">{{ emptyText }}</div>

      <div v-if="pageCount > 1" class="style-pager">
        <button
          type="button"
          class="pager-button"
          aria-label="上一页"
          @click="emit('changePage', -1)"
        >
          ‹
        </button>
        <div class="pager-center">
          <span class="pager-label">{{ pageLabel }}</span>
          <span class="pager-dots">
            <i
              v-for="n in pageCount"
              :key="n"
              :class="{ active: page === n - 1 }"
            />
          </span>
        </div>
        <button
          type="button"
          class="pager-button"
          aria-label="下一页"
          @click="emit('changePage', 1)"
        >
          ›
        </button>
      </div>
    </div>
  </section>
</template>
