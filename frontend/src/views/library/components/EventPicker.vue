<script setup lang="ts">
import type { EventItem } from '@/types/annual'

const props = defineProps<{ events: EventItem[]; modelValue: string }>()
const emit = defineEmits<{
  (event: 'update:modelValue', value: string): void
}>()

const selected = computed({
  get: () => props.modelValue,
  set: (value: string) => emit('update:modelValue', value)
})
</script>

<template>
  <el-select v-model="selected" class="w-320" placeholder="选择场次">
    <el-option
      v-for="item in events"
      :key="item.id"
      :value="item.id"
      :label="item.name"
    />
  </el-select>
</template>
