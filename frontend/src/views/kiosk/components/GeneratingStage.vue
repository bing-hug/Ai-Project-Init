<script setup lang="ts">
import '../photo.generating.css'

defineProps<{
  shotUrl: string
  outfitName: string
  backgroundName: string
  generateError: string
}>()

const emit = defineEmits<{
  (event: 'retry'): void
  (event: 'retake'): void
  (event: 'reselect'): void
}>()
</script>

<template>
  <section class="stage generating-stage">
    <div class="generating-layout">
      <div class="gen-photo">
        <img v-if="shotUrl" :src="shotUrl" alt="刚拍的照片" />
      </div>

      <div class="gen-copy">
        <template v-if="!generateError">
          <h1>正在生成<br /><em>你的专属海报</em></h1>
          <p class="lead">
            {{ outfitName || '已选服装' }} · {{ backgroundName || '已选背景' }}
            · 大约需要 20 秒，请不要离开。
          </p>
          <div class="loader">
            <span class="loader-ring" />
            <div class="loader-copy">
              <strong>正在换上服装、布置背景</strong>
              <span>AI 正在处理细节，请稍等</span>
            </div>
          </div>
          <div class="progress-track"><span class="progress-bar" /></div>
        </template>
        <template v-else>
          <h1>还差一点<br /><em>再试一次</em></h1>
          <p class="lead">{{ generateError }}</p>
          <div class="error-actions">
            <button
              type="button"
              class="primary-cta compact"
              @click="emit('retry')"
            >
              重新生成
            </button>
            <button
              type="button"
              class="ghost-button inline"
              @click="emit('retake')"
            >
              重拍一张
            </button>
            <button
              type="button"
              class="ghost-button inline"
              @click="emit('reselect')"
            >
              重选造型
            </button>
          </div>
        </template>
      </div>
    </div>
  </section>
</template>
