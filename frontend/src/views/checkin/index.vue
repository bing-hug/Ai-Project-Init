<script setup lang="ts">
import CheckinResult from './components/CheckinResult.vue'
import { useCheckinScanner } from '@/hooks/useCheckinScanner'
import './scan-overlay.css'

const {
  event,
  loading,
  linkInvalid,
  result,
  cameraFailed,
  cameraRetryable,
  photoBusy,
  cameraStatus,
  cameraTitle,
  cameraHint,
  blocked,
  blockedDetail,
  timeRange,
  setFileRef,
  startCamera,
  pickPhoto,
  onPhotoPicked,
  resume
} = useCheckinScanner()
</script>

<template>
  <div class="min-h-full page-bg-color">
    <div
      class="relative overflow-hidden bg-gradient-to-br from-wine to-theme-color px-20 pt-24 pb-28 text-white"
    >
      <div class="h-3 w-40 rounded-full bg-gold" />
      <div class="mt-12 font-12 leading-18 text-gold/70">核销</div>
      <div class="mt-8 font-20 font-semibold leading-28">
        {{ event?.name || ' ' }}
      </div>
      <div v-if="event" class="mt-8 font-14 leading-22 text-white/60">
        {{ timeRange }}
      </div>
    </div>

    <div v-if="loading" class="px-16 py-24 text-center text-meta">加载中</div>

    <div v-else-if="linkInvalid" class="px-24 py-80 text-center">
      <div class="font-28 font-semibold text-ink">核销链接无效</div>
    </div>

    <div v-else-if="blocked" class="px-24 py-80 text-center">
      <div class="font-28 font-semibold text-ink">{{ blocked }}</div>
      <div class="mt-12 font-14 leading-22 text-muted">{{ blockedDetail }}</div>
    </div>

    <template v-else>
      <div class="px-16 pt-16">
        <input
          :ref="setFileRef"
          type="file"
          accept="image/*"
          capture="environment"
          class="hidden"
          @change="onPhotoPicked"
        />
        <div
          id="checkin-file-reader"
          aria-hidden="true"
          style="
            position: fixed;
            left: -10000px;
            top: 0;
            width: 1px;
            height: 1px;
            overflow: hidden;
          "
        />
        <div class="card-base overflow-hidden">
          <div class="relative aspect-square bg-card">
            <div id="checkin-reader" class="h-full w-full" />
          <div class="scan-overlay" aria-hidden="true" />
            <div
              v-if="cameraFailed"
              class="absolute inset-0 z-10 flex-col-center px-24 text-center text-white"
            >
              <div class="i-tabler-camera-off font-20 opacity-45" />
              <div class="mt-12 font-16 font-semibold leading-24">
                {{ cameraTitle }}
              </div>
              <div class="mt-8 max-w-280 font-12 leading-18 opacity-75">
                {{ cameraHint }}
              </div>
              <div class="mt-16 flex items-center justify-center gap-8">
                <el-button
                  v-if="cameraRetryable"
                  size="small"
                  round
                  @click="startCamera"
                >
                  重新启用
                </el-button>
                <el-button
                  type="primary"
                  :size="cameraRetryable ? 'small' : 'large'"
                  round
                  :loading="photoBusy"
                  @click="pickPhoto"
                >
                  拍照扫码
                </el-button>
              </div>
            </div>
          </div>
          <div class="px-16 py-12 text-center font-12 leading-18 text-muted">
            {{ cameraStatus }}
          </div>
        </div>
      </div>
    </template>

    <CheckinResult v-if="result" :result="result" @resume="resume" />
  </div>
</template>

<style scoped>
:deep(#checkin-reader) {
  position: absolute;
  inset: 0;
}

:deep(#checkin-reader video) {
  width: 100% !important;
  height: 100% !important;
  object-fit: cover;
}

:deep(#checkin-reader canvas) {
  max-width: 100%;
}
</style>
