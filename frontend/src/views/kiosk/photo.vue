<script setup lang="ts">
import { useKioskPhoto } from '@/hooks/useKioskPhoto'
import './photo.base.css'
import './photo.chrome.css'
import './photo.share.css'
import AssetStage from './components/AssetStage.vue'
import CaptureStage from './components/CaptureStage.vue'
import GeneratingStage from './components/GeneratingStage.vue'
import PosterStage from './components/PosterStage.vue'

const STEPS = ['选服装', '选背景', '拍照', '生成中', '生成海报']

const {
  event,
  stage,
  loading,
  loadError,
  ended,
  stepIndex,
  headerNote,
  visibleAssets,
  chooseAsset,
  pageCount,
  page,
  pageLabel,
  changePage,
  setVideoRef,
  cameraError,
  startCamera,
  pickFile,
  countdownActive,
  countdown,
  cancelCountdown,
  startCountdown,
  goOutfit,
  goBackground,
  shotUrl,
  selectedOutfit,
  selectedBackground,
  generateError,
  retryGenerate,
  retake,
  posterUrl,
  posterQr,
  qrLink,
  showShare,
  shareOpen,
  setFileRef,
  onFileChange,
  copyLink
} = useKioskPhoto()
</script>

<template>
  <div class="kiosk">
    <header
      v-if="!loading && !loadError && !ended"
      class="kiosk-header"
    >
      <div class="brand">
        <div class="brand-mark">AI</div>
        <div>
          <div class="brand-kicker">
            AI 照相馆{{ event?.themeText ? ' · ' + event.themeText : '' }}
          </div>
          <div class="brand-name">{{ event?.name || '校友年会' }}</div>
        </div>
      </div>

      <div class="steps" aria-label="流程">
        <div
          v-for="(label, index) in STEPS"
          :key="label"
          class="step"
          :class="{
            active: stepIndex === index + 1,
            done: stepIndex > index + 1
          }"
        >
          <span class="step-index">{{
            String(index + 1).padStart(2, '0')
          }}</span>
          <span class="step-label">{{ label }}</span>
          <span v-if="index < STEPS.length - 1" class="step-line" />
        </div>
      </div>

      <div class="header-note">{{ headerNote }}</div>
    </header>

    <main class="kiosk-main">
      <div v-if="loading" class="kiosk-state">
        <div class="state-ring" />
        <div class="state-title">正在准备照相馆</div>
        <div class="state-text">马上就好</div>
      </div>

      <div v-else-if="loadError" class="kiosk-state">
        <div class="state-code">404</div>
        <div class="state-title">无法打开打卡页</div>
        <div class="state-text">{{ loadError }}</div>
      </div>

      <div v-else-if="ended" class="kiosk-state">
        <div class="state-code">已结束</div>
        <div class="state-title">本场打卡已结束</div>
        <div class="state-text">感谢参与，期待下次再见</div>
      </div>

      <AssetStage
        v-else-if="stage === 'outfit'"
        title="先选一套服装"
        hint="选好服装后，下一步再挑背景"
        empty-text="后台还没有启用任何服装素材"
        :assets="visibleAssets"
        :selected-id="selectedOutfit?.id || ''"
        :page-count="pageCount"
        :page="page"
        :page-label="pageLabel"
        @choose="chooseAsset"
        @change-page="changePage"
      />

      <AssetStage
        v-else-if="stage === 'background'"
        title="再挑一个背景"
        hint="已选服装会在拍照时一起交给 AI"
        empty-text="后台还没有启用任何背景素材"
        :assets="visibleAssets"
        :selected-id="selectedBackground?.id || ''"
        :page-count="pageCount"
        :page="page"
        :page-label="pageLabel"
        @choose="chooseAsset"
        @change-page="changePage"
      />

      <CaptureStage
        v-else-if="stage === 'capture'"
        :register-video="setVideoRef"
        :camera-error="cameraError"
        :countdown-active="countdownActive"
        :countdown="countdown"
        :outfit-name="selectedOutfit?.name || ''"
        :background-name="selectedBackground?.name || ''"
        @retry-camera="startCamera"
        @pick="pickFile"
        @cancel="cancelCountdown"
        @shoot="startCountdown"
        @outfit="goOutfit"
        @background="goBackground"
      />

      <GeneratingStage
        v-else-if="stage === 'generating'"
        :shot-url="shotUrl"
        :outfit-name="selectedOutfit?.name || ''"
        :background-name="selectedBackground?.name || ''"
        :generate-error="generateError"
        @retry="retryGenerate"
        @retake="retake"
        @reselect="goOutfit"
      />

      <PosterStage
        v-else
        :poster-url="posterUrl"
        :poster-qr="posterQr"
        :qr-link="qrLink"
        :outfit-name="selectedOutfit?.name || ''"
        :background-name="selectedBackground?.name || ''"
        @retake="retake"
        @reselect="goOutfit"
        @share="showShare"
      />
    </main>

    <input
      :ref="setFileRef"
      type="file"
      accept="image/*"
      class="hidden-file"
      @change="onFileChange"
    />

    <Teleport to="body">
      <div v-if="shareOpen" class="share-mask" @click.self="shareOpen = false">
        <div
          class="share-modal"
          role="dialog"
          aria-modal="true"
          aria-label="扫码保存海报"
        >
          <button
            type="button"
            class="share-close"
            aria-label="关闭"
            @click="shareOpen = false"
          >
            ×
          </button>
          <h2>扫码带走你的海报</h2>
          <div class="share-qr">
            <img v-if="posterQr" :src="posterQr" alt="海报二维码" />
          </div>
          <p>用手机相机或微信扫一扫，打开后长按图片保存。</p>
          <div class="share-link">{{ qrLink }}</div>
          <div class="share-actions">
            <button type="button" class="ghost-button inline" @click="copyLink">
              复制链接
            </button>
            <button
              type="button"
              class="primary-cta compact"
              @click="shareOpen = false"
            >
              关闭
            </button>
          </div>
        </div>
      </div>
    </Teleport>
  </div>
</template>
