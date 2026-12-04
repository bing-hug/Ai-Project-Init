<script setup lang="ts">
import QRCode from 'qrcode'
import { ElMessage } from 'element-plus'
import { createPoster, fetchEvent, fetchTemplates } from '@/api/annual'
import type { EventItem, PosterTemplate } from '@/types/annual'

type Stage = 'style' | 'capture' | 'generating' | 'poster'

const PAGE_SIZE = 4
const STEPS = ['选风格', '拍照', '生成', '分享']

const route = useRoute()
const eventId = String(route.query.eventId || '')

const event = ref<EventItem | null>(null)
const templates = ref<PosterTemplate[]>([])
const selectedTemplateId = ref('')
const page = ref(0)
const stage = ref<Stage>('style')
const loading = ref(true)
const loadError = ref('')

const videoRef = ref<HTMLVideoElement>()
const fileRef = ref<HTMLInputElement>()
const posterUrl = ref('')
const posterQr = ref('')
const qrLink = ref('')
const shotUrl = ref('')
const shotFile = ref<File | null>(null)
const cameraError = ref('')
const generateError = ref('')
const shareOpen = ref(false)
const countdown = ref(0)
const countdownActive = ref(false)

let stream: MediaStream | null = null
let countdownTimer: number | undefined

const ended = computed(() => event.value?.status === 'ENDED')
const selectedTemplate = computed(
  () => templates.value.find((item) => item.id === selectedTemplateId.value) || null
)
const pageCount = computed(() => Math.max(1, Math.ceil(templates.value.length / PAGE_SIZE)))
const visibleTemplates = computed(() =>
  templates.value.slice(page.value * PAGE_SIZE, page.value * PAGE_SIZE + PAGE_SIZE)
)
const pageLabel = computed(
  () => `${String(page.value + 1).padStart(2, '0')} / ${String(pageCount.value).padStart(2, '0')}`
)
const stepIndex = computed(() => {
  if (stage.value === 'style') return 1
  if (stage.value === 'capture') return 2
  if (stage.value === 'generating') return 3
  return 4
})

function stopCamera(): void {
  stream?.getTracks().forEach((track) => track.stop())
  stream = null
}

function clearCountdown(): void {
  if (countdownTimer !== undefined) {
    window.clearInterval(countdownTimer)
    countdownTimer = undefined
  }
  countdownActive.value = false
  countdown.value = 0
}

async function load(): Promise<void> {
  loading.value = true
  loadError.value = ''
  if (!eventId) {
    loading.value = false
    loadError.value = '打卡链接缺少场次参数，请从后台重新复制打卡链接'
    return
  }
  try {
    const [detail, list] = await Promise.all([fetchEvent(eventId), fetchTemplates()])
    event.value = detail
    templates.value = list
    selectedTemplateId.value = list[0]?.id || ''
  } catch {
    loadError.value = '场次不存在或已经下线'
  } finally {
    loading.value = false
  }
}

async function chooseStyle(item: PosterTemplate): Promise<void> {
  selectedTemplateId.value = item.id
  await enterCapture()
}

function changePage(delta: number): void {
  page.value = (page.value + delta + pageCount.value) % pageCount.value
}

async function startCamera(): Promise<void> {
  cameraError.value = ''
  stopCamera()
  if (!navigator.mediaDevices?.getUserMedia) {
    cameraError.value = '浏览器没有提供摄像头接口'
    return
  }
  try {
    stream = await navigator.mediaDevices.getUserMedia({
      video: {
        facingMode: 'user',
        width: { ideal: 1080 },
        height: { ideal: 1440 },
        aspectRatio: { ideal: 3 / 4 }
      },
      audio: false
    })
    await nextTick()
    if (videoRef.value) {
      videoRef.value.srcObject = stream
      await videoRef.value.play()
    }
  } catch {
    cameraError.value = '摄像头未就绪，请允许浏览器使用摄像头'
  }
}

async function enterCapture(): Promise<void> {
  if (!selectedTemplate.value) {
    return
  }
  stage.value = 'capture'
  await nextTick()
  await startCamera()
}

function goStyle(): void {
  clearCountdown()
  stopCamera()
  shotFile.value = null
  if (shotUrl.value) {
    URL.revokeObjectURL(shotUrl.value)
    shotUrl.value = ''
  }
  posterUrl.value = ''
  posterQr.value = ''
  qrLink.value = ''
  generateError.value = ''
  shareOpen.value = false
  stage.value = 'style'
}

async function startCountdown(): Promise<void> {
  if (countdownActive.value || stage.value !== 'capture') {
    return
  }
  if (!stream) {
    await startCamera()
    if (!stream) {
      return
    }
  }
  countdownActive.value = true
  countdown.value = 5
  countdownTimer = window.setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0) {
      clearCountdown()
      void captureFrame()
    }
  }, 1000)
}

function cancelCountdown(): void {
  clearCountdown()
}

async function captureFrame(): Promise<void> {
  const video = videoRef.value
  if (!video || !video.videoWidth || !video.videoHeight) {
    cameraError.value = '摄像头画面还没准备好，请稍后重试'
    return
  }
  const canvas = document.createElement('canvas')
  canvas.width = video.videoWidth
  canvas.height = video.videoHeight
  const context = canvas.getContext('2d')
  if (!context) {
    cameraError.value = '无法读取摄像头画面'
    return
  }
  // 预览是镜像的，成片也按预览方向保存，避免拍完左右相反
  context.translate(canvas.width, 0)
  context.scale(-1, 1)
  context.drawImage(video, 0, 0, canvas.width, canvas.height)

  const blob = await new Promise<Blob | null>((resolve) =>
    canvas.toBlob(resolve, 'image/jpeg', 0.92)
  )
  if (!blob) {
    cameraError.value = '拍照失败，请再试一次'
    return
  }
  await handleShot(blob, 'camera.jpg')
}

async function handleShot(blob: Blob, filename: string): Promise<void> {
  clearCountdown()
  stopCamera()
  shotFile.value = new File([blob], filename, { type: blob.type || 'image/jpeg' })
  if (shotUrl.value) {
    URL.revokeObjectURL(shotUrl.value)
  }
  shotUrl.value = URL.createObjectURL(blob)
  stage.value = 'generating'
  generateError.value = ''
  await generatePoster()
}

function pickFile(): void {
  fileRef.value?.click()
}

function onFileChange(event: Event): void {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) {
    return
  }
  void handleShot(file, file.name)
}

function friendlyError(error: unknown): string {
  const err = error as { response?: { data?: { msg?: string } }; message?: string }
  const raw = err?.response?.data?.msg || err?.message || ''
  console.error('[kiosk] poster generate failed:', raw)
  if (/copyright|版权/i.test(raw)) {
    return '这张照片的生成内容触发了版权限制，换一张照片再试'
  }
  if (/timeout|超时/i.test(raw)) {
    return '生成超时了，请重新试一次'
  }
  if (/API Key|密钥/i.test(raw)) {
    return 'AI 服务还没有配置好，请联系现场工作人员'
  }
  return '这张照片没有生成成功，请重试或换一张照片'
}

async function generatePoster(): Promise<void> {
  if (!shotFile.value || !selectedTemplate.value) {
    stage.value = 'capture'
    return
  }
  stage.value = 'generating'
  generateError.value = ''
  const form = new FormData()
  form.append('eventId', eventId)
  form.append('templateId', selectedTemplate.value.id)
  form.append('file', shotFile.value)

  try {
    const result = await createPoster(form)
    posterUrl.value = result.posterUrl
    await buildQr()
    stage.value = 'poster'
  } catch (error) {
    generateError.value = friendlyError(error)
  }
}

async function buildQr(): Promise<void> {
  try {
    // 后台下发的 kioskUrl 带局域网地址；用它的 origin 拼海报地址，避免大屏用 localhost 打开时二维码手机打不开
    const origin = (() => {
      try {
        return new URL(event.value?.kioskUrl || window.location.href).origin
      } catch {
        return window.location.origin
      }
    })()
    const absolute = new URL(posterUrl.value, origin).href
    qrLink.value = absolute
    posterQr.value = await QRCode.toDataURL(absolute, {
      width: 520,
      margin: 1,
      color: { dark: '#07111f', light: '#ffffff' }
    })
  } catch {
    posterQr.value = ''
    qrLink.value = ''
  }
}

async function retryGenerate(): Promise<void> {
  if (!shotFile.value) {
    retake()
    return
  }
  await generatePoster()
}

async function retake(): Promise<void> {
  posterUrl.value = ''
  posterQr.value = ''
  qrLink.value = ''
  generateError.value = ''
  shareOpen.value = false
  shotFile.value = null
  if (shotUrl.value) {
    URL.revokeObjectURL(shotUrl.value)
    shotUrl.value = ''
  }
  stage.value = 'capture'
  await nextTick()
  await startCamera()
}

function showShare(): void {
  if (qrLink.value) {
    shareOpen.value = true
  }
}

async function copyLink(): Promise<void> {
  if (!qrLink.value) {
    return
  }
  try {
    await navigator.clipboard.writeText(qrLink.value)
    ElMessage.success('海报链接已复制')
  } catch {
    ElMessage.error('复制失败，请手动选中链接')
  }
}

onMounted(load)
onBeforeUnmount(() => {
  clearCountdown()
  stopCamera()
  if (shotUrl.value) {
    URL.revokeObjectURL(shotUrl.value)
  }
})
</script>

<template>
  <div class="kiosk">
    <header v-if="stage === 'generating' || stage === 'poster'" class="kiosk-header">
      <div class="brand">
        <div class="brand-mark">AI</div>
        <div>
          <div class="brand-kicker">AI PHOTO STUDIO · {{ event?.themeText || 'ANNUAL 2026' }}</div>
          <div class="brand-name">{{ event?.name || '校友年会' }}</div>
        </div>
      </div>

      <div class="steps" aria-label="流程">
        <div
          v-for="(label, index) in STEPS"
          :key="label"
          class="step"
          :class="{ active: stepIndex === index + 1, done: stepIndex > index + 1 }"
        >
          <span class="step-index">{{ String(index + 1).padStart(2, '0') }}</span>
          <span class="step-label">{{ label }}</span>
          <span v-if="index < STEPS.length - 1" class="step-line" />
        </div>
      </div>

      <div class="header-note">{{ stage === 'poster' ? '扫码保存海报' : 'AI 正在生成' }}</div>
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
        <div class="state-code">CLOSED</div>
        <div class="state-title">本场打卡已结束</div>
        <div class="state-text">感谢参与，期待下次再见</div>
      </div>

      <section v-else-if="stage === 'style'" class="stage style-stage">
        <div class="style-layout">
          <div v-if="visibleTemplates.length" class="style-grid">
            <button
              v-for="item in visibleTemplates"
              :key="item.id"
              type="button"
              class="style-card"
              @click="chooseStyle(item)"
            >
              <div class="style-image">
                <img v-if="item.thumbUrl" :src="item.thumbUrl" :alt="item.name" />
                <div v-else class="thumb-fallback">{{ item.name.slice(0, 1) }}</div>
              </div>
              <div class="style-meta">
                <span class="style-name">{{ item.name }}</span>
              </div>
            </button>
          </div>

          <div v-else class="empty-templates">后台还没有启用任何海报模板</div>

          <div v-if="pageCount > 1" class="style-pager">
            <button type="button" class="pager-button" aria-label="上一页" @click="changePage(-1)">
              ‹
            </button>
            <div class="pager-center">
              <span class="pager-label">{{ pageLabel }}</span>
              <span class="pager-dots">
                <i v-for="n in pageCount" :key="n" :class="{ active: page === n - 1 }" />
              </span>
            </div>
            <button type="button" class="pager-button" aria-label="下一页" @click="changePage(1)">
              ›
            </button>
          </div>
        </div>
      </section>

      <section v-else-if="stage === 'capture'" class="stage capture-stage">
        <div class="capture-layout">
          <div class="camera-card">
            <video ref="videoRef" class="camera-video" muted playsinline autoplay />
            <div class="camera-shade" />
            <span class="camera-corner tl" />
            <span class="camera-corner tr" />
            <span class="camera-corner bl" />
            <span class="camera-corner br" />

            <div v-if="cameraError" class="camera-error">
              <div class="camera-error-title">摄像头没有准备好</div>
              <div class="camera-error-text">{{ cameraError }}</div>
              <div class="camera-error-actions">
                <button type="button" class="ghost-small" @click="startCamera">重试摄像头</button>
                <button type="button" class="ghost-small" @click="pickFile">选择照片</button>
              </div>
            </div>

            <div v-if="countdownActive" class="countdown-layer">
              <div class="countdown-number">{{ countdown }}</div>
              <div class="countdown-text">保持微笑，马上就好</div>
              <button type="button" class="countdown-cancel" @click="cancelCountdown">取消</button>
            </div>
          </div>

          <div class="capture-actions">
            <button
              type="button"
              class="capture-action shot"
              :disabled="countdownActive"
              @click="startCountdown"
            >
              <span>拍照</span>
            </button>
            <button type="button" class="capture-action style" @click="goStyle">
              <span>风格</span>
            </button>
          </div>
        </div>
      </section>

      <section v-else-if="stage === 'generating'" class="stage generating-stage">
        <div class="generating-layout">
          <div class="gen-photo">
            <img v-if="shotUrl" :src="shotUrl" alt="刚拍的照片" />
            <div class="gen-tint" />
          </div>

          <div class="gen-copy">
            <div class="eyebrow">STEP 03 · AI IS DRAWING</div>
            <template v-if="!generateError">
              <h1>正在生成<br /><em>你的专属海报</em></h1>
              <p class="lead">
                {{ selectedTemplate?.name || '当前风格' }} · 大约需要 20 秒，请不要离开。
              </p>
              <div class="loader">
                <span class="loader-ring" />
                <div class="loader-copy">
                  <strong>正在把照片画成海报</strong>
                  <span>AI 正在处理细节，请稍等</span>
                </div>
              </div>
              <div class="progress-track"><span class="progress-bar" /></div>
            </template>
            <template v-else>
              <h1>还差一点<br /><em>再试一次</em></h1>
              <p class="lead">{{ generateError }}</p>
              <div class="error-actions">
                <button type="button" class="primary-cta compact" @click="retryGenerate">
                  重新生成
                </button>
                <button type="button" class="ghost-button inline" @click="retake">重拍一张</button>
              </div>
            </template>
          </div>
        </div>
      </section>

      <section v-else class="stage poster-stage">
        <div class="poster-layout">
          <div class="poster-frame">
            <img v-if="posterUrl" :src="posterUrl" alt="生成的年会海报" />
          </div>

          <div class="poster-copy">
            <div class="eyebrow">STEP 04 · YOUR POSTER</div>
            <h1>你的海报<br /><em>做好了</em></h1>
            <p class="lead">用手机扫一扫二维码，查看并保存高清海报。</p>

            <div class="qr-card">
              <img v-if="posterQr" :src="posterQr" alt="海报二维码" />
              <div v-else class="qr-loading">二维码生成中</div>
            </div>
            <div class="qr-hint">手机扫码 · 长按图片保存</div>

            <div class="poster-actions">
              <button type="button" class="action-secondary" @click="retake">重拍</button>
              <button type="button" class="action-secondary" @click="goStyle">模板</button>
              <button type="button" class="action-primary" :disabled="!qrLink" @click="showShare">
                分享
              </button>
            </div>

            <div class="selected-style">
              当前风格 <strong>{{ selectedTemplate?.name || '—' }}</strong>
            </div>
          </div>
        </div>
      </section>
    </main>

    <input ref="fileRef" type="file" accept="image/*" class="hidden-file" @change="onFileChange" />

    <Teleport to="body">
      <div v-if="shareOpen" class="share-mask" @click.self="shareOpen = false">
        <div class="share-modal" role="dialog" aria-modal="true" aria-label="扫码保存海报">
          <button type="button" class="share-close" aria-label="关闭" @click="shareOpen = false">
            ×
          </button>
          <div class="eyebrow">SCAN & SAVE</div>
          <h2>扫码带走你的海报</h2>
          <div class="share-qr">
            <img v-if="posterQr" :src="posterQr" alt="海报二维码" />
          </div>
          <p>用手机相机或微信扫一扫，打开后长按图片保存。</p>
          <div class="share-link">{{ qrLink }}</div>
          <div class="share-actions">
            <button type="button" class="ghost-button inline" @click="copyLink">复制链接</button>
            <button type="button" class="primary-cta compact" @click="shareOpen = false">关闭</button>
          </div>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<style scoped>
.kiosk {
  --gold: #e4b363;
  --cyan: #3ab4ec;
  --line: rgba(255, 255, 255, 0.12);
  --muted: rgba(231, 241, 251, 0.64);
  position: relative;
  display: flex;
  flex-direction: column;
  width: 100%;
  height: 100%;
  overflow: hidden;
  color: #f7fbff;
  background:
    radial-gradient(1100px 720px at 8% -16%, rgba(58, 180, 236, 0.26), transparent 64%),
    radial-gradient(900px 620px at 96% 112%, rgba(228, 179, 99, 0.18), transparent 62%),
    linear-gradient(135deg, #06101d 0%, #0a192a 52%, #102139 100%);
  font-family: system-ui, -apple-system, 'Segoe UI', 'PingFang SC', 'Microsoft YaHei', sans-serif;
}

.kiosk::before {
  position: absolute;
  inset: 0;
  pointer-events: none;
  content: '';
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.028) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.028) 1px, transparent 1px);
  background-size: 72px 72px;
  mask-image: linear-gradient(to bottom, black, transparent 78%);
}

.kiosk-header {
  position: relative;
  z-index: 2;
  display: flex;
  flex: 0 0 104px;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  padding: 0 64px;
  border-bottom: 1px solid var(--line);
  background: rgba(6, 16, 29, 0.24);
  backdrop-filter: blur(18px);
}

.brand {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 280px;
}

.brand-mark {
  display: grid;
  width: 44px;
  height: 44px;
  place-items: center;
  border: 1px solid rgba(228, 179, 99, 0.55);
  border-radius: 12px;
  color: #07111f;
  background: linear-gradient(135deg, #f2d39e, var(--gold));
  font-size: 14px;
  font-weight: 800;
  letter-spacing: 0.5px;
  box-shadow: 0 12px 30px -14px rgba(228, 179, 99, 0.9);
}

.brand-kicker {
  color: rgba(228, 179, 99, 0.88);
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 2.2px;
  text-transform: uppercase;
}

.brand-name {
  margin-top: 3px;
  font-size: 22px;
  font-weight: 650;
  letter-spacing: 0.5px;
}

.steps {
  display: flex;
  align-items: center;
  gap: 8px;
}

.step {
  display: flex;
  align-items: center;
  gap: 8px;
  color: rgba(231, 241, 251, 0.4);
  font-size: 13px;
  transition: color 0.25s ease;
}

.step-index {
  color: rgba(228, 179, 99, 0.48);
  font-size: 11px;
  font-variant-numeric: tabular-nums;
  letter-spacing: 1px;
}

.step-label {
  white-space: nowrap;
}

.step-line {
  width: 34px;
  height: 1px;
  margin: 0 10px;
  background: rgba(255, 255, 255, 0.14);
}

.step.active {
  color: #fff;
}

.step.active .step-index,
.step.done .step-index {
  color: var(--gold);
}

.step.done {
  color: rgba(231, 241, 251, 0.66);
}

.step.done .step-line {
  background: linear-gradient(90deg, rgba(58, 180, 236, 0.8), rgba(255, 255, 255, 0.14));
}

.header-note {
  min-width: 180px;
  color: rgba(231, 241, 251, 0.5);
  font-size: 12px;
  letter-spacing: 1px;
  text-align: right;
}

.kiosk-main {
  position: relative;
  z-index: 1;
  flex: 1;
  min-height: 0;
}

.stage {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  padding: 30px 64px 36px;
  overflow: hidden;
}

.style-layout {
  display: flex;
  flex-direction: column;
  gap: 20px;
  width: min(1180px, 100%);
  height: 100%;
  min-height: 0;
  justify-content: center;
}

.section-no {
  margin-bottom: 14px;
  color: transparent;
  font-size: 92px;
  font-weight: 800;
  letter-spacing: -7px;
  line-height: 0.78;
  -webkit-text-stroke: 1px rgba(228, 179, 99, 0.46);
}

.eyebrow {
  color: var(--gold);
  font-size: 11px;
  font-weight: 650;
  letter-spacing: 2.6px;
  text-transform: uppercase;
}

.style-copy h1,
.capture-copy h1,
.gen-copy h1,
.poster-copy h1 {
  margin: 18px 0 0;
  font-size: clamp(42px, 4.3vw, 68px);
  font-weight: 700;
  letter-spacing: -2.5px;
  line-height: 1.05;
}

.style-copy h1 em,
.capture-copy h1 em,
.gen-copy h1 em,
.poster-copy h1 em {
  color: var(--gold);
  font-style: normal;
}

.lead {
  max-width: 520px;
  margin: 22px 0 0;
  color: var(--muted);
  font-size: 15px;
  line-height: 1.85;
}

.selected-note {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-top: 26px;
  color: rgba(231, 241, 251, 0.56);
  font-size: 13px;
}

.selected-note strong {
  color: #fff;
  font-size: 18px;
  font-weight: 600;
}

.primary-cta {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 18px;
  min-width: 236px;
  margin-top: 28px;
  padding: 17px 26px;
  border: 0;
  border-radius: 14px;
  color: #06101d;
  background: linear-gradient(135deg, #f2d39e 0%, var(--gold) 100%);
  box-shadow: 0 18px 38px -18px rgba(228, 179, 99, 0.92);
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.5px;
  cursor: pointer;
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease;
}

.primary-cta:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 24px 46px -18px rgba(228, 179, 99, 1);
}

.primary-cta:disabled {
  cursor: not-allowed;
  opacity: 0.4;
}

.primary-cta.compact {
  min-width: 150px;
  margin-top: 0;
  padding: 14px 22px;
  font-size: 14px;
}

.cta-arrow {
  font-size: 22px;
  font-weight: 400;
  line-height: 0.7;
}

.style-hint {
  margin-top: 18px;
  color: rgba(231, 241, 251, 0.38);
  font-size: 12px;
  letter-spacing: 0.5px;
}

.style-browser {
  width: 100%;
  min-width: 0;
}

.style-grid {
  display: grid;
  flex: 1;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  grid-template-rows: repeat(2, minmax(0, 1fr));
  gap: 20px;
  min-height: 0;
}

.style-card {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 0;
  padding: 0;
  overflow: hidden;
  border: 2px solid transparent;
  border-radius: 18px;
  color: #0a0b0d;
  background: #fff;
  text-align: left;
  cursor: pointer;
  transition:
    transform 0.22s ease,
    border-color 0.22s ease,
    box-shadow 0.22s ease;
}

.style-card:hover {
  transform: translateY(-3px);
  border-color: var(--cyan);
  box-shadow:
    0 0 0 4px rgba(58, 180, 236, 0.14),
    0 24px 44px -26px rgba(0, 0, 0, 0.9);
}

.style-image {
  position: relative;
  flex: 1;
  min-height: 0;
  overflow: hidden;
  background: #dce6ef;
}

.style-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 30%;
  transition: transform 0.35s ease;
}

.style-card:hover .style-image img {
  transform: scale(1.035);
}

.thumb-fallback {
  display: grid;
  width: 100%;
  height: 100%;
  place-items: center;
  color: rgba(7, 17, 31, 0.7);
  background: linear-gradient(135deg, #e9f2f8, #cfdeea);
  font-size: 64px;
  font-weight: 800;
}

.style-shade {
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(7, 17, 31, 0.16), transparent 42%);
}

.style-check {
  position: absolute;
  top: 12px;
  right: 12px;
  display: grid;
  width: 28px;
  height: 28px;
  place-items: center;
  border-radius: 50%;
  color: #06101d;
  background: var(--cyan);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.24);
  font-size: 15px;
  font-weight: 800;
}

.style-meta {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: center;
  padding: 14px 18px 16px;
}

.style-name {
  overflow: hidden;
  color: #0a0b0d;
  font-size: 20px;
  font-weight: 650;
  letter-spacing: 0.5px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.empty-templates {
  display: grid;
  min-height: 280px;
  place-items: center;
  border: 1px dashed rgba(255, 255, 255, 0.18);
  border-radius: 18px;
  color: var(--muted);
  font-size: 14px;
}

.style-pager {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: space-between;
  width: 100%;
}

.pager-button {
  display: grid;
  width: 38px;
  height: 38px;
  place-items: center;
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: 50%;
  color: #fff;
  background: rgba(255, 255, 255, 0.04);
  font-size: 24px;
  line-height: 1;
  cursor: pointer;
  transition:
    border-color 0.2s ease,
    background 0.2s ease;
}

.pager-button:hover {
  border-color: rgba(58, 180, 236, 0.7);
  background: rgba(58, 180, 236, 0.12);
}

.pager-center {
  display: flex;
  align-items: center;
  gap: 16px;
}

.pager-label {
  color: rgba(231, 241, 251, 0.65);
  font-size: 12px;
  font-variant-numeric: tabular-nums;
  letter-spacing: 1.4px;
}

.pager-dots {
  display: flex;
  gap: 5px;
}

.pager-dots i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.2);
  transition:
    width 0.2s ease,
    background 0.2s ease;
}

.pager-dots i.active {
  width: 16px;
  border-radius: 4px;
  background: var(--gold);
}

.stage.capture-stage {
  padding: 0;
}

.capture-layout {
  position: relative;
  width: 100%;
  height: 100%;
  min-height: 0;
  overflow: hidden;
}

.camera-card {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  max-height: none;
  aspect-ratio: auto;
  overflow: hidden;
  border: 0;
  border-radius: 0;
  background: #040a13;
  box-shadow: none;
}

.capture-actions {
  position: absolute;
  top: 50%;
  right: clamp(40px, 6vw, 110px);
  z-index: 2;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 20px;
  width: min(320px, 28vw);
  transform: translateY(-50%);
}

.capture-action {
  display: grid;
  width: 100%;
  min-height: 150px;
  place-items: center;
  border-radius: 22px;
  font-size: 36px;
  font-weight: 700;
  letter-spacing: 4px;
  cursor: pointer;
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease,
    border-color 0.2s ease;
}

.capture-action:hover:not(:disabled) {
  transform: translateY(-3px);
}

.capture-action.shot {
  border: 0;
  color: #06101d;
  background: linear-gradient(135deg, #f2d39e 0%, var(--gold) 100%);
  box-shadow: 0 22px 44px -22px rgba(228, 179, 99, 0.96);
}

.capture-action.shot:hover:not(:disabled) {
  box-shadow: 0 28px 54px -22px rgba(228, 179, 99, 1);
}

.capture-action.shot:disabled {
  cursor: default;
  opacity: 0.5;
}

.capture-action.style {
  border: 1px solid rgba(255, 255, 255, 0.2);
  color: rgba(255, 255, 255, 0.9);
  background: rgba(255, 255, 255, 0.055);
  backdrop-filter: blur(16px);
}

.capture-action.style:hover {
  border-color: rgba(58, 180, 236, 0.66);
}

.capture-copy h1 {
  font-size: clamp(40px, 4vw, 62px);
}

.capture-notes {
  display: grid;
  gap: 12px;
  margin-top: 30px;
  color: var(--muted);
  font-size: 13px;
}

.capture-notes div {
  display: flex;
  align-items: center;
  gap: 12px;
}

.capture-notes span {
  color: var(--gold);
  font-size: 10px;
  font-variant-numeric: tabular-nums;
  letter-spacing: 1px;
}

.camera-video {
  width: 100%;
  height: 100%;
  object-fit: contain;
  transform: scaleX(-1);
}

.camera-shade {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background:
    linear-gradient(to right, rgba(4, 10, 19, 0.22), transparent 34%, rgba(4, 10, 19, 0.58)),
    linear-gradient(to top, rgba(4, 10, 19, 0.62), transparent 38%),
    linear-gradient(to bottom, rgba(4, 10, 19, 0.36), transparent 26%);
}

.camera-corner {
  position: absolute;
  width: 38px;
  height: 38px;
  border-color: rgba(255, 255, 255, 0.72);
  border-style: solid;
}

.camera-corner.tl {
  top: 18px;
  left: 18px;
  border-width: 2px 0 0 2px;
  border-radius: 8px 0 0;
}

.camera-corner.tr {
  top: 18px;
  right: 18px;
  border-width: 2px 2px 0 0;
  border-radius: 0 8px 0 0;
}

.camera-corner.bl {
  bottom: 18px;
  left: 18px;
  border-width: 0 0 2px 2px;
  border-radius: 0 0 0 8px;
}

.camera-corner.br {
  right: 18px;
  bottom: 18px;
  border-width: 0 2px 2px 0;
  border-radius: 0 0 8px;
}

.camera-controls {
  position: absolute;
  right: 0;
  bottom: 26px;
  left: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 9px;
}

.shutter {
  display: grid;
  width: clamp(92px, 8.5vw, 126px);
  height: clamp(92px, 8.5vw, 126px);
  padding: 0;
  place-items: center;
  border: 2px solid rgba(255, 255, 255, 0.9);
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.16);
  box-shadow:
    0 0 0 8px rgba(255, 255, 255, 0.08),
    0 18px 32px -16px rgba(0, 0, 0, 0.8);
  cursor: pointer;
  transition:
    transform 0.15s ease,
    background 0.2s ease;
}

.shutter:hover:not(:disabled) {
  transform: scale(1.04);
  background: rgba(255, 255, 255, 0.24);
}

.shutter:active:not(:disabled) {
  transform: scale(0.97);
}

.shutter:disabled {
  cursor: default;
  opacity: 0.5;
}

.shutter-inner {
  width: 72%;
  height: 72%;
  border-radius: 50%;
  background: linear-gradient(135deg, #fff, #dceaf4);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.22) inset;
}

.shutter-label {
  color: rgba(255, 255, 255, 0.82);
  font-size: 12px;
  letter-spacing: 1px;
}

.camera-style-chip {
  position: absolute;
  bottom: 28px;
  left: 24px;
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 8px 12px;
  border: 1px solid rgba(255, 255, 255, 0.16);
  border-radius: 999px;
  color: rgba(255, 255, 255, 0.78);
  background: rgba(4, 10, 19, 0.48);
  backdrop-filter: blur(10px);
  font-size: 11px;
}

.chip-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--gold);
}

.camera-error {
  position: absolute;
  inset: 0;
  z-index: 4;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 30px;
  background: rgba(4, 10, 19, 0.86);
  text-align: center;
}

.camera-error-title {
  font-size: 20px;
  font-weight: 650;
}

.camera-error-text {
  max-width: 280px;
  margin-top: 10px;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.7;
}

.camera-error-actions {
  display: flex;
  gap: 10px;
  margin-top: 22px;
}

.ghost-small {
  padding: 9px 14px;
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 9px;
  color: #fff;
  background: rgba(255, 255, 255, 0.06);
  font-size: 12px;
  cursor: pointer;
}

.countdown-layer {
  position: absolute;
  inset: 0;
  z-index: 3;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: rgba(4, 10, 19, 0.28);
  backdrop-filter: blur(2px);
}

.countdown-number {
  color: #fff;
  font-size: clamp(130px, 16vw, 220px);
  font-weight: 700;
  letter-spacing: -10px;
  line-height: 0.9;
  text-shadow: 0 10px 50px rgba(58, 180, 236, 0.5);
  animation: count-pop 0.9s ease both;
}

.countdown-text {
  margin-top: 20px;
  color: rgba(255, 255, 255, 0.82);
  font-size: 15px;
  letter-spacing: 2px;
}

.countdown-cancel {
  margin-top: 28px;
  padding: 7px 16px;
  border: 1px solid rgba(255, 255, 255, 0.22);
  border-radius: 999px;
  color: rgba(255, 255, 255, 0.7);
  background: transparent;
  font-size: 12px;
  cursor: pointer;
}

.capture-side {
  display: grid;
  gap: 14px;
}

.side-card {
  padding: 18px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.055);
  backdrop-filter: blur(16px);
}

.side-label {
  color: rgba(231, 241, 251, 0.42);
  font-size: 10px;
  letter-spacing: 1.6px;
  text-transform: uppercase;
}

.side-template {
  display: flex;
  align-items: center;
  gap: 13px;
  margin-top: 12px;
}

.side-template img {
  width: 72px;
  height: 96px;
  border-radius: 9px;
  object-fit: cover;
}

.side-template-info {
  display: grid;
  gap: 5px;
}

.side-template-info strong {
  font-size: 17px;
  font-weight: 650;
}

.side-template-info span {
  color: rgba(231, 241, 251, 0.42);
  font-size: 10px;
  letter-spacing: 1px;
  text-transform: uppercase;
}

.side-divider {
  height: 1px;
  margin: 18px 0;
  background: rgba(255, 255, 255, 0.1);
}

.side-tips {
  display: grid;
  gap: 9px;
  padding: 0;
  margin: 12px 0 0;
  color: var(--muted);
  font-size: 12px;
  list-style: none;
}

.side-tips li::before {
  margin-right: 8px;
  color: var(--gold);
  content: '·';
}

.ghost-button {
  width: 100%;
  padding: 13px 16px;
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: 12px;
  color: rgba(255, 255, 255, 0.76);
  background: rgba(255, 255, 255, 0.035);
  font-size: 13px;
  cursor: pointer;
  transition:
    border-color 0.2s ease,
    color 0.2s ease;
}

.ghost-button:hover {
  border-color: rgba(58, 180, 236, 0.64);
  color: #fff;
}

.ghost-button.inline {
  width: auto;
  padding: 14px 22px;
}

.generating-layout {
  display: grid;
  grid-template-columns: auto minmax(360px, 460px);
  gap: clamp(44px, 6vw, 90px);
  align-items: center;
  width: min(1280px, 100%);
}

.gen-photo {
  position: relative;
  height: min(70vh, 740px);
  aspect-ratio: 3 / 4;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 24px;
  background: #050b13;
  box-shadow: 0 40px 90px -50px rgba(0, 0, 0, 0.95);
}

.gen-photo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: saturate(0.82);
}

.gen-tint {
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, rgba(7, 17, 31, 0.42), rgba(58, 180, 236, 0.12));
  backdrop-filter: blur(1px);
}

.gen-copy h1 {
  font-size: clamp(42px, 4vw, 62px);
}

.loader {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 34px;
}

.loader-ring {
  width: 44px;
  height: 44px;
  border: 2px solid rgba(255, 255, 255, 0.12);
  border-top-color: var(--cyan);
  border-right-color: rgba(58, 180, 236, 0.4);
  border-radius: 50%;
  animation: spin 0.9s linear infinite;
}

.loader-copy {
  display: grid;
  gap: 4px;
}

.loader-copy strong {
  font-size: 14px;
  font-weight: 600;
}

.loader-copy span {
  color: var(--muted);
  font-size: 12px;
}

.progress-track {
  width: min(380px, 100%);
  height: 3px;
  margin-top: 28px;
  overflow: hidden;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.1);
}

.progress-bar {
  display: block;
  width: 44%;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, var(--cyan), var(--gold));
  animation: progress 2.4s ease-in-out infinite;
}

.error-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 30px;
}

.poster-layout {
  display: grid;
  grid-template-columns: auto minmax(340px, 440px);
  gap: clamp(48px, 6vw, 94px);
  align-items: center;
  width: min(1320px, 100%);
}

.poster-frame {
  height: min(78vh, 820px);
  aspect-ratio: 3 / 4;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.28);
  border-radius: 18px;
  background: #fff;
  box-shadow:
    0 48px 90px -44px rgba(0, 0, 0, 0.9),
    0 0 0 8px rgba(255, 255, 255, 0.04);
}

.poster-frame img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: contain;
  background: #fff;
}

.poster-copy h1 {
  font-size: clamp(42px, 4vw, 62px);
}

.qr-card {
  width: 190px;
  margin-top: 26px;
  padding: 13px;
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 18px 35px -24px rgba(0, 0, 0, 0.9);
}

.qr-card img {
  display: block;
  width: 100%;
  aspect-ratio: 1;
}

.qr-loading {
  display: grid;
  width: 100%;
  aspect-ratio: 1;
  place-items: center;
  color: #65707c;
  font-size: 12px;
}

.qr-hint {
  margin-top: 10px;
  color: rgba(231, 241, 251, 0.46);
  font-size: 11px;
  letter-spacing: 1px;
}

.poster-actions {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  margin-top: 24px;
}

.action-secondary,
.action-primary {
  padding: 13px 12px;
  border-radius: 11px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.action-secondary {
  border: 1px solid rgba(255, 255, 255, 0.18);
  color: rgba(255, 255, 255, 0.8);
  background: rgba(255, 255, 255, 0.04);
}

.action-secondary:hover {
  border-color: rgba(58, 180, 236, 0.6);
  color: #fff;
}

.action-primary {
  border: 0;
  color: #06101d;
  background: linear-gradient(135deg, #f2d39e, var(--gold));
  box-shadow: 0 12px 24px -16px rgba(228, 179, 99, 0.9);
}

.action-primary:disabled {
  cursor: not-allowed;
  opacity: 0.4;
}

.selected-style {
  margin-top: 18px;
  color: rgba(231, 241, 251, 0.4);
  font-size: 11px;
}

.selected-style strong {
  color: rgba(231, 241, 251, 0.72);
  font-weight: 600;
}

.kiosk-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  padding: 40px;
  text-align: center;
}

.state-ring {
  width: 48px;
  height: 48px;
  border: 2px solid rgba(255, 255, 255, 0.12);
  border-top-color: var(--cyan);
  border-radius: 50%;
  animation: spin 0.9s linear infinite;
}

.state-code {
  color: rgba(228, 179, 99, 0.5);
  font-size: 11px;
  font-weight: 650;
  letter-spacing: 4px;
}

.state-title {
  margin-top: 18px;
  font-size: 28px;
  font-weight: 650;
}

.state-text {
  max-width: 520px;
  margin-top: 10px;
  color: var(--muted);
  font-size: 14px;
  line-height: 1.7;
}

.hidden-file {
  display: none;
}

.share-mask {
  --gold: #e4b363;
  --cyan: #3ab4ec;
  --muted: rgba(231, 241, 251, 0.64);
  position: fixed;
  inset: 0;
  z-index: 50;
  display: grid;
  padding: 32px;
  place-items: center;
  color: #f7fbff;
  background: rgba(2, 7, 14, 0.76);
  backdrop-filter: blur(12px);
}

.share-modal {
  position: relative;
  width: min(520px, 100%);
  padding: 34px;
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 24px;
  background:
    radial-gradient(500px 320px at 50% -10%, rgba(58, 180, 236, 0.2), transparent 70%),
    #0d1b2d;
  box-shadow: 0 40px 90px -40px rgba(0, 0, 0, 0.9);
  text-align: center;
}

.share-modal h2 {
  margin: 14px 0 22px;
  color: #f7fbff;
  font-size: 28px;
  font-weight: 650;
  letter-spacing: -0.5px;
}

.share-close {
  position: absolute;
  top: 16px;
  right: 18px;
  width: 32px;
  height: 32px;
  border: 1px solid rgba(255, 255, 255, 0.16);
  border-radius: 50%;
  color: rgba(255, 255, 255, 0.7);
  background: transparent;
  font-size: 22px;
  line-height: 1;
  cursor: pointer;
}

.share-qr {
  width: 300px;
  max-width: 72vw;
  margin: 0 auto;
  padding: 16px;
  border-radius: 18px;
  background: #fff;
}

.share-qr img {
  display: block;
  width: 100%;
  aspect-ratio: 1;
}

.share-modal p {
  margin: 20px auto 0;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.7;
}

.share-link {
  overflow: hidden;
  margin-top: 14px;
  padding: 10px 12px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 8px;
  color: rgba(231, 241, 251, 0.44);
  font-family: ui-monospace, Consolas, monospace;
  font-size: 10px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.share-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 24px;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@keyframes count-pop {
  from {
    opacity: 0;
    transform: scale(1.35);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

@keyframes progress {
  0% {
    transform: translateX(-110%);
  }
  100% {
    transform: translateX(260%);
  }
}

@media (max-height: 820px) {
  .kiosk-header {
    flex-basis: 82px;
    padding: 0 40px;
  }

  .brand-mark {
    width: 38px;
    height: 38px;
  }

  .brand-name {
    font-size: 19px;
  }

  .stage {
    padding: 18px 40px 22px;
  }

  .section-no {
    font-size: 70px;
    margin-bottom: 8px;
  }

  .style-copy h1,
  .capture-copy h1,
  .gen-copy h1,
  .poster-copy h1 {
    margin-top: 12px;
    font-size: 42px;
  }

  .lead {
    margin-top: 14px;
    font-size: 13px;
    line-height: 1.7;
  }

  .selected-note {
    margin-top: 16px;
  }

  .primary-cta {
    margin-top: 18px;
    padding: 13px 20px;
  }

  .style-hint {
    margin-top: 10px;
  }

  .style-grid {
    gap: 14px;
  }

  .style-meta {
    padding: 10px 13px 11px;
  }

  .style-name {
    font-size: 17px;
  }

  .style-pager {
    margin-top: 0;
  }

  .camera-card {
    height: 100%;
  }

  .capture-actions {
    right: 36px;
    width: 260px;
  }

  .capture-action {
    min-height: 126px;
    font-size: 30px;
  }

  .poster-frame {
    height: min(74vh, 600px);
  }

  .qr-card {
    width: 150px;
    margin-top: 16px;
  }

  .poster-actions {
    margin-top: 16px;
  }

  .gen-photo {
    height: min(66vh, 560px);
  }
}
</style>
