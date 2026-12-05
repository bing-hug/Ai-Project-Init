<script setup lang="ts">
import '../photo.capture.css'
import '../photo.capture-error.css'
import '../photo.countdown.css'

defineProps<{
  registerVideo: (el: unknown) => void
  cameraError: string
  countdownActive: boolean
  countdown: number
  outfitName: string
  backgroundName: string
}>()

const emit = defineEmits<{
  (event: 'retryCamera'): void
  (event: 'pick'): void
  (event: 'cancel'): void
  (event: 'shoot'): void
  (event: 'outfit'): void
  (event: 'background'): void
}>()
</script>

<template>
  <section class="stage capture-stage">
    <div class="capture-layout">
      <div class="camera-card">
        <video
          :ref="registerVideo"
          class="camera-video"
          muted
          playsinline
          autoplay
        />
        <div class="camera-shade" />
        <span class="camera-corner tl" />
        <span class="camera-corner tr" />
        <span class="camera-corner bl" />
        <span class="camera-corner br" />

        <div class="capture-selection">
          <span>服装 · {{ outfitName }}</span>
          <span>背景 · {{ backgroundName }}</span>
        </div>

        <div v-if="cameraError" class="camera-error">
          <div class="camera-error-title">摄像头没有准备好</div>
          <div class="camera-error-text">{{ cameraError }}</div>
          <div class="camera-error-actions">
            <button
              type="button"
              class="ghost-small"
              @click="emit('retryCamera')"
            >
              重试摄像头
            </button>
            <button type="button" class="ghost-small" @click="emit('pick')">
              选择照片
            </button>
          </div>
        </div>

        <div v-if="countdownActive" class="countdown-layer">
          <div class="countdown-number">{{ countdown }}</div>
          <div class="countdown-text">保持微笑，马上就好</div>
          <button
            type="button"
            class="countdown-cancel"
            @click="emit('cancel')"
          >
            取消
          </button>
        </div>
      </div>

      <div class="capture-actions">
        <button
          type="button"
          class="capture-action shot"
          :disabled="countdownActive"
          @click="emit('shoot')"
        >
          <span>拍照</span>
        </button>
        <button
          type="button"
          class="capture-action style"
          @click="emit('outfit')"
        >
          <span>换服装</span>
        </button>
        <button
          type="button"
          class="capture-action style"
          @click="emit('background')"
        >
          <span>换背景</span>
        </button>
      </div>
    </div>
  </section>
</template>
