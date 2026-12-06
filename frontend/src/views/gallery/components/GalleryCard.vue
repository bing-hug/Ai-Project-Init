<script setup lang="ts">
import type { GalleryItem } from '@/types/annual'
import { formatDateTime } from '@/utils/datetime'

defineProps<{
  item: GalleryItem
}>()
</script>

<template>
  <article class="gallery-card card-base overflow-hidden">
    <el-image
      :src="item.url"
      :preview-src-list="[item.url]"
      fit="cover"
      class="gallery-card__image bg-surface"
      preview-teleported
      hide-on-click-modal
    />
    <span v-if="item.mine" class="gallery-card__mine bg-theme-color text-white"
      >我的</span
    >
    <div class="gallery-card__meta">
      <div class="gallery-card__name text-ink">
        {{ item.outfitName || '年会海报' }}
      </div>
      <div class="gallery-card__time text-muted">
        {{ formatDateTime(item.createdAt) }}
      </div>
    </div>
  </article>
</template>

<style scoped>
.gallery-card {
  position: relative;
}

.gallery-card__image {
  display: block;
  width: 100%;
  aspect-ratio: 3 / 4;
}

.gallery-card__mine {
  position: absolute;
  top: 8px;
  right: 8px;
  z-index: 1;
  padding: 0 6px;
  border-radius: 999px;
  font-size: 12px;
  line-height: 18px;
}

.gallery-card__meta {
  padding: 10px 12px 12px;
}

.gallery-card__name {
  overflow: hidden;
  font-size: 14px;
  font-weight: 600;
  line-height: 20px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.gallery-card__time {
  margin-top: 2px;
  font-size: 12px;
  line-height: 18px;
  font-variant-numeric: tabular-nums;
}
</style>
