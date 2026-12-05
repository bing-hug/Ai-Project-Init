<script setup lang="ts">
import type { PosterItem } from '@/types/annual'
import { formatDateTime } from '@/utils/datetime'

defineProps<{
  item: PosterItem
  tab: 'POSTER' | 'PHOTO' | 'GROUP'
}>()

const emit = defineEmits<{
  (event: 'remove', item: PosterItem): void
  (event: 'openAi', item: PosterItem): void
}>()
</script>

<template>
  <div class="card-base overflow-hidden">
    <img
      v-if="tab === 'GROUP'"
      :src="item.url"
      alt="大合照"
      class="block h-auto w-full bg-card"
    />
    <el-image
      v-else
      :src="tab === 'PHOTO' ? item.photoUrl || item.url : item.url"
      :preview-src-list="[
        tab === 'PHOTO' ? item.photoUrl || item.url : item.url
      ]"
      fit="contain"
      class="h-260 w-full bg-surface"
      preview-teleported
    />
    <div class="px-12 py-8">
      <div class="flex items-center justify-between">
        <span class="font-12 tabular-nums text-muted">{{
          formatDateTime(item.createdAt)
        }}</span>
        <el-button text type="danger" size="small" @click="emit('remove', item)"
          >删除</el-button
        >
      </div>
      <el-button
        v-if="item.aiInput"
        text
        type="primary"
        size="small"
        class="!px-0"
        @click="emit('openAi', item)"
      >
        查看 AI 入参
      </el-button>
    </div>
  </div>
</template>
