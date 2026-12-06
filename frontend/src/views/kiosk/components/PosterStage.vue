<script setup lang="ts">
import '../photo.poster.css'

const props = defineProps<{
  posterUrl: string
  galleryQr: string
  outfitName: string
  backgroundName: string
  mobile: boolean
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
  (event: 'gallery'): void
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
        <p class="lead">
          {{
            mobile
              ? '长按海报保存到相册，也可以进入海报列表查看。'
              : '扫码进入海报列表，查看并保存高清海报。'
          }}
        </p>

        <template v-if="!mobile">
          <div class="qr-card">
            <img v-if="galleryQr" :src="galleryQr" alt="海报列表二维码" />
            <div v-else class="qr-loading">二维码生成中</div>
          </div>
          <div class="qr-hint">扫码进入海报列表</div>
        </template>
        <p v-else class="mobile-tip">长按上方海报可直接保存到相册</p>

        <div class="poster-actions" :class="{ 'two-actions': !mobile }">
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
            v-if="mobile"
            type="button"
            class="action-primary"
            @click="emit('gallery')"
          >
            查看我的海报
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
