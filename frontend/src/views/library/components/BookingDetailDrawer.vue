<script setup lang="ts">
import type { BookingItem } from '@/types/annual'
import { formatDateTime } from '@/utils/datetime'

defineProps<{ open: boolean; detail: BookingItem | null }>()

const emit = defineEmits<{ (event: 'update:open', value: boolean): void }>()
</script>

<template>
  <el-drawer
    :model-value="open"
    title="预约详情"
    size="420"
    @update:model-value="emit('update:open', $event)"
  >
    <div v-if="detail" class="flex flex-col gap-16">
      <div class="flex justify-between gap-16">
        <span class="text-meta">学校</span>
        <span class="text-right font-16 text-ink">{{ detail.school }}</span>
      </div>
      <div class="flex justify-between gap-16">
        <span class="text-meta">姓名</span>
        <span class="font-16 text-ink">{{ detail.name }}</span>
      </div>
      <div class="flex justify-between gap-16">
        <span class="text-meta">手机号</span>
        <span class="font-16 tabular-nums text-ink">{{ detail.phone }}</span>
      </div>
      <div class="flex justify-between gap-16">
        <span class="text-meta">单位</span>
        <span class="text-right font-16 text-ink">{{ detail.unit }}</span>
      </div>
      <div class="flex justify-between">
        <span class="text-meta">状态</span>
        <el-tag :type="detail.signed ? 'success' : 'info'">
          {{ detail.signed ? '已签到' : '未签到' }}
        </el-tag>
      </div>
      <div class="flex justify-between">
        <span class="text-meta">签到时间</span>
        <span class="tabular-nums text-ink">{{
          formatDateTime(detail.signedAt) || '—'
        }}</span>
      </div>
      <div class="flex justify-between">
        <span class="text-meta">预约时间</span>
        <span class="tabular-nums text-ink">{{
          formatDateTime(detail.createdAt)
        }}</span>
      </div>
      <div class="flex justify-between">
        <span class="text-meta">预约编号</span>
        <span class="font-12 text-muted">{{ detail.id }}</span>
      </div>
    </div>
  </el-drawer>
</template>
