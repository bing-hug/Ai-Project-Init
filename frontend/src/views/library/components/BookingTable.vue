<script setup lang="ts">
import type { BookingItem } from '@/types/annual'
import { formatDateTime } from '@/utils/datetime'

defineProps<{
  list: BookingItem[]
  loading: boolean
}>()

const emit = defineEmits<{
  (event: 'detail', row: BookingItem): void
  (event: 'remove', row: BookingItem): void
}>()
</script>

<template>
  <el-table v-loading="loading" :data="list" size="large" class="admin-table">
    <el-table-column prop="school" label="学校" min-width="92" show-overflow-tooltip />
    <el-table-column prop="name" label="姓名" width="76" />
    <el-table-column prop="phone" label="手机号" width="130">
      <template v-slot:default="{ row }">
        <span class="tabular-nums !whitespace-nowrap">{{ row.phone }}</span>
      </template>
    </el-table-column>
    <el-table-column prop="unit" label="单位" min-width="88" show-overflow-tooltip />
    <el-table-column label="状态" width="96">
      <template v-slot:default="{ row }">
        <el-tag :type="row.signed ? 'success' : 'info'">
          {{ row.signed ? '已签到' : '未签到' }}
        </el-tag>
      </template>
    </el-table-column>
    <el-table-column label="签到时间" width="155">
      <template v-slot:default="{ row }">
        <span class="tabular-nums !whitespace-nowrap text-12">{{
          row.signed ? formatDateTime(row.signedAt) : ''
        }}</span>
      </template>
    </el-table-column>
    <el-table-column label="预约时间" width="155">
      <template v-slot:default="{ row }">
        <span class="tabular-nums !whitespace-nowrap text-12">{{ formatDateTime(row.createdAt) }}</span>
      </template>
    </el-table-column>
    <el-table-column label="操作" width="160" align="right">
      <template v-slot:default="{ row }">
        <div class="flex min-w-max items-center justify-end gap-4 whitespace-nowrap">
          <el-button text class="shrink-0" @click="emit('detail', row)">详情</el-button>
          <el-button text type="danger" class="shrink-0" @click="emit('remove', row)">删除</el-button>
        </div>
      </template>
    </el-table-column>
    <template #empty>
      <div class="py-24 text-meta">暂无预约</div>
    </template>
  </el-table>
</template>
