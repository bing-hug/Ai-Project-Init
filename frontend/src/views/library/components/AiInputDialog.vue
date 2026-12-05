<script setup lang="ts">
import type { PosterItem } from '@/types/annual'

const props = defineProps<{ modelValue: boolean; item: PosterItem | null }>()
const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'copyPrompt'): void
  (event: 'copyJson'): void
  (event: 'downloadSource'): void
}>()

const visible = computed({
  get: () => props.modelValue,
  set: (value: boolean) => emit('update:modelValue', value)
})

const aiJson = computed(() => {
  const input = props.item?.aiInput
  if (!input) {
    return ''
  }
  const placeholder = 'data:image/jpeg;base64,<已内嵌>'
  const asPayload = (value?: string) =>
    value && value.startsWith('data:image/') ? value : placeholder
  return JSON.stringify(
    {
      prompt: input.prompt,
      imageEncoding: input.imageEncoding || 'base64',
      image: asPayload(input.image),
      outfit: { name: input.outfit, image: asPayload(input.outfitImagePayload) },
      background: { name: input.background, image: asPayload(input.backgroundImagePayload) }
    },
    null,
    2
  )
})
</script>

<template>
  <el-dialog
    v-model="visible"
    title="发给 AI 的数据"
    width="760px"
    append-to-body
  >
    <div class="font-12 leading-18 text-muted">
      这张海报生成时交给 AI 的提示词与三张参考图。图片在请求体中以 base64 内嵌，界面为避免卡顿只展示截断标记。
    </div>

    <div class="mt-16 flex items-center justify-between">
      <span class="font-12 font-semibold text-ink">提示词</span>
      <el-button text type="primary" size="small" @click="emit('copyPrompt')"
        >复制提示词</el-button
      >
    </div>
    <el-input
      :model-value="item?.aiInput?.prompt || ''"
      type="textarea"
      :rows="8"
      readonly
    />

    <div class="mt-16 flex items-center justify-between">
      <span class="font-12 font-semibold text-ink">参考图</span>
      <span class="font-12 text-muted">人物原图 + 服装 + 背景</span>
    </div>
    <div class="mt-8 grid grid-cols-3 gap-8">
      <div class="rounded-8 border border-line bg-surface p-8 text-center">
        <img
          v-if="item?.photoUrl"
          :src="item.photoUrl"
          class="h-160 w-full rounded-4 object-contain"
          alt="人物原图"
        />
        <div class="mt-4 font-12 text-muted">人物原图</div>
      </div>
      <div class="rounded-8 border border-line bg-surface p-8 text-center">
        <img
          v-if="item?.aiInput?.outfitImage"
          :src="item.aiInput.outfitImage"
          class="h-160 w-full rounded-4 object-cover"
          :alt="item.aiInput.outfit"
        />
        <div class="mt-4 font-12 text-muted">
          {{ item?.aiInput?.outfit || '服装' }}
        </div>
      </div>
      <div class="rounded-8 border border-line bg-surface p-8 text-center">
        <img
          v-if="item?.aiInput?.backgroundImage"
          :src="item.aiInput.backgroundImage"
          class="h-160 w-full rounded-4 object-cover"
          :alt="item.aiInput.background"
        />
        <div class="mt-4 font-12 text-muted">
          {{ item?.aiInput?.background || '背景' }}
        </div>
      </div>
    </div>

    <div class="mt-16 flex items-center justify-between">
      <span class="font-12 font-semibold text-ink">完整 JSON</span>
      <el-button text type="primary" size="small" @click="emit('copyJson')"
        >复制 JSON</el-button
      >
    </div>
    <el-input
      :model-value="aiJson"
      type="textarea"
      :rows="10"
      readonly
      :input-style="{
        fontFamily: 'ui-monospace, Consolas, monospace',
        fontSize: '12px'
      }"
    />

    <template #footer>
      <el-button v-if="item?.aiInput?.image" @click="emit('downloadSource')"
        >下载原图</el-button
      >
      <el-button @click="visible = false">关闭</el-button>
      <el-button type="primary" @click="emit('copyJson')">复制 JSON</el-button>
    </template>
  </el-dialog>
</template>
