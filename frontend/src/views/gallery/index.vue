<script setup lang="ts">
import { usePosterGallery } from '@/hooks/usePosterGallery'
import GalleryCard from './components/GalleryCard.vue'
import './gallery.css'

const {
  eventName,
  tab,
  list,
  loading,
  loadingMore,
  hasMore,
  error,
  redirecting,
  switchTab,
  onScroll,
  retry,
  goPhoto
} = usePosterGallery()
</script>

<template>
  <div class="gallery-page page-bg-color" @scroll.passive="onScroll">
    <header class="gallery-hero bg-gradient-to-br from-wine to-theme-color">
      <div class="gallery-kicker font-12 font-semibold text-gold">
        AI 照相馆
      </div>
      <h1 class="gallery-title text-white">{{ eventName || '海报列表' }}</h1>
      <p class="font-12 leading-18 text-white/60">看看大家今年的样子</p>
    </header>

    <div class="gallery-tabs page-bg-color">
      <button
        type="button"
        class="gallery-tab"
        :class="
          tab === 'mine'
            ? 'bg-theme-color text-white'
            : 'bg-card text-muted border-line'
        "
        @click="switchTab('mine')"
      >
        个人
      </button>
      <button
        type="button"
        class="gallery-tab"
        :class="
          tab === 'all'
            ? 'bg-theme-color text-white'
            : 'bg-card text-muted border-line'
        "
        @click="switchTab('all')"
      >
        全部
      </button>
    </div>

    <div v-if="redirecting" class="gallery-state text-muted">
      正在打开微信授权
    </div>
    <div v-else-if="loading" class="gallery-state text-muted">加载中</div>
    <div v-else-if="error" class="gallery-state">
      <span class="text-muted">{{ error }}</span>
      <button
        type="button"
        class="gallery-action bg-theme-color text-white"
        @click="retry"
      >
        重试
      </button>
    </div>
    <div v-else-if="!list.length" class="gallery-state">
      <span class="text-muted">{{
        tab === 'mine' ? '还没有你的海报' : '本场还没有海报'
      }}</span>
      <button
        v-if="tab === 'mine'"
        type="button"
        class="gallery-action bg-theme-color text-white"
        @click="goPhoto"
      >
        去拍一张
      </button>
    </div>
    <div v-else class="gallery-grid">
      <GalleryCard v-for="item in list" :key="item.id" :item="item" />
    </div>

    <div v-if="list.length" class="gallery-more text-muted">
      {{ loadingMore ? '加载中' : hasMore ? '上拉加载更多' : '没有更多了' }}
    </div>
  </div>
</template>
