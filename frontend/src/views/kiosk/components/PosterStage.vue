<script setup lang="ts">
import '../photo.poster.css'

const props = defineProps<{
  posterUrl: string
  posterQr: string
  qrLink: string
  outfitName: string
  backgroundName: string
}>()

const posterLandscape = ref(false)

watch(
  () => props.posterUrl,
  () => {
    posterLandscape.value = false
  }
)

function onPosterLoad(event: Event): void {
  const image = event.target as HTMLImageElement
  posterLandscape.value = image.naturalWidth > image.naturalHeight * 1.05
}

const emit = defineEmits<{
  (event: 'retake'): void
  (event: 'reselect'): void
  (event: 'share'): void
}>()
</script>

<template>
  <section class="stage poster-stage">
    <div class="poster-layout">
      <div class="poster-frame" :class="{ 'is-landscape': posterLandscape }">
        <img
          v-if="posterUrl"
          :src="posterUrl"
          alt="生成的年会海报"
          @load="onPosterLoad"
        />
      </div>

      <div class="poster-copy">
        <h1>你的海报<br /><em>做好了</em></h1>
        <p class="lead">用手机扫一扫二维码，查看并保存高清海报。</p>

        <div class="qr-card">
          <img v-if="posterQr" :src="posterQr" alt="海报二维码" />
          <div v-else class="qr-loading">二维码生成中</div>
        </div>
        <div class="qr-hint">手机扫码 · 长按图片保存</div>

        <div class="poster-actions">
          <button
            type="button"
            class="action-secondary"
            @click="emit('retake')"
          >
            重拍
          </button>
          <button
            type="button"
            class="action-secondary"
            @click="emit('reselect')"
          >
            重选造型
          </button>
          <button
            type="button"
            class="action-primary"
            :disabled="!qrLink"
            @click="emit('share')"
          >
            分享
          </button>
        </div>

        <div class="selected-style">
          服装 <strong>{{ outfitName || '—' }}</strong> · 背景
          <strong>{{ backgroundName || '—' }}</strong>
        </div>
      </div>
    </div>
  </section>
</template>
