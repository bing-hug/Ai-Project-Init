<script setup lang="ts">
import { Html5Qrcode, Html5QrcodeSupportedFormats } from 'html5-qrcode'
import { ElMessage } from 'element-plus'
import { fetchEvent, scanCode } from '@/api/annual'
import type { EventItem, ScanResult } from '@/types/annual'
import { formatTimeRange } from '@/utils/datetime'
import CheckinResult from './components/CheckinResult.vue'

const READER_ID = 'checkin-reader'
const FILE_READER_ID = 'checkin-file-reader'

const route = useRoute()
const eventId = String(route.query.eventId || '')

const event = ref<EventItem | null>(null)
const loading = ref(true)
const linkInvalid = ref(false)
const result = ref<ScanResult | null>(null)
const busy = ref(false)
const cameraReady = ref(false)
const cameraFailed = ref(false)
const cameraError = ref('')
const cameraRetryable = ref(true)
const photoBusy = ref(false)
const fileInput = ref<HTMLInputElement>()
let scanner: Html5Qrcode | null = null
let fileScanner: Html5Qrcode | null = null
let starting = false
let pausedForResult = false
let lastScannedCode = ''
let lastScannedAt = 0
let timer: number | null = null

const cameraStatus = computed(() => {
  if (photoBusy.value) {
    return '正在识别照片'
  }
  if (cameraReady.value) {
    return '对准二维码'
  }
  if (cameraFailed.value) {
    return '可拍照扫码'
  }
  return '正在启动摄像头'
})

const cameraTitle = computed(() =>
  cameraRetryable.value ? '摄像头未能启动' : '拍照扫码核销'
)

const cameraHint = computed(() =>
  cameraRetryable.value ? cameraError.value : '直接拍二维码，识别后自动核销'
)

const blocked = computed(() => {
  if (!event.value) {
    return ''
  }
  if (event.value.status === 'NOT_STARTED') {
    return '活动未开始'
  }
  if (event.value.status === 'ENDED') {
    return '活动已结束'
  }
  return ''
})

const blockedDetail = computed(() => {
  if (!event.value) {
    return ''
  }
  if (event.value.status === 'NOT_STARTED') {
    return formatTimeRange(event.value.startAt, event.value.endAt) + ' 开始'
  }
  return event.value.name
})

const timeRange = computed(() =>
  event.value ? formatTimeRange(event.value.startAt, event.value.endAt) : ''
)

async function loadEvent(): Promise<void> {
  try {
    event.value = await fetchEvent(eventId)
  } catch {
    linkInvalid.value = true
  } finally {
    loading.value = false
  }
}

async function submitCode(code: string): Promise<void> {
  const trimmed = code.trim()
  if (!trimmed || busy.value) {
    return
  }
  busy.value = true
  try {
    result.value = await scanCode(trimmed, eventId)
  } catch {
    result.value = {
      status: 'INVALID_CODE',
      message: '未知二维码',
      eventName: event.value?.name || null
    }
  }
  if (scanner?.isScanning) {
    try {
      scanner.pause(false)
      pausedForResult = true
    } catch {
      pausedForResult = false
    }
  }
  if (timer) {
    window.clearTimeout(timer)
  }
  // timer = window.setTimeout(resume, 2000)
}

function resume(): void {
  if (timer) {
    window.clearTimeout(timer)
    timer = null
  }
  result.value = null
  busy.value = false
  if (cameraFailed.value) {
    return
  }
  if (pausedForResult && scanner) {
    pausedForResult = false
    try {
      scanner.resume()
      return
    } catch {
      void startCamera()
      return
    }
  }
  if (!scanner || !scanner.isScanning) {
    void startCamera()
  }
}

function cameraFailureText(error?: unknown): string {
  const name =
    error instanceof DOMException
      ? error.name
      : typeof error === 'object' && error && 'name' in error
        ? String((error as { name?: unknown }).name || '')
        : ''
  const message = String(
    error instanceof Error
      ? error.message
      : typeof error === 'object' && error && 'message' in error
        ? (error as { message?: unknown }).message || ''
        : error || ''
  )
  const text = `${name} ${message}`

  if (/NotAllowedError|permission|denied|not allowed/i.test(text)) {
    return name ? `摄像头权限未开启（${name}）` : '摄像头权限未开启，请允许权限后重试'
  }
  if (/NotFoundError|no camera|requested device not found/i.test(text)) {
    return name ? `没有检测到可用摄像头（${name}）` : '没有检测到可用摄像头'
  }
  if (/NotReadableError|could not start video|in use|busy/i.test(text)) {
    return name ? `摄像头被其他应用占用（${name}）` : '摄像头被其他应用占用，请关闭后重试'
  }
  if (/OverconstrainedError|constraint/i.test(text)) {
    return name ? `摄像头参数不被支持（${name}）` : '摄像头参数不被支持，请重试'
  }
  if (/NotSupportedError|mediaDevices|secure context/i.test(text)) {
    return name ? `当前浏览器无法调用摄像头（${name}）` : '当前浏览器无法调用摄像头'
  }
  if (!navigator.mediaDevices?.getUserMedia) {
    return '当前浏览器没有提供摄像头接口，请用拍照扫码'
  }
  return name ? `摄像头启动失败（${name}）` : '摄像头启动失败，请重试或改用拍照扫码'
}

async function stopScanner(): Promise<void> {
  if (!scanner) {
    return
  }
  const current = scanner
  scanner = null
  try {
    await current.stop()
  } catch {
    // 未开始扫描时 stop 会报错，忽略即可
  }
  try {
    current.clear()
  } catch {
    // 元素已清理时忽略
  }
}

async function startCamera(): Promise<void> {
  await nextTick()
  if (starting || cameraReady.value || scanner?.isScanning) {
    return
  }
  starting = true
  cameraFailed.value = false
  cameraError.value = ''
  cameraRetryable.value = true
  await stopScanner()

  const config = {
    fps: 10,
    qrbox: (width: number, height: number) => { const size = Math.floor(Math.min(width, height) * 0.86); return { width: size, height: size } },
    aspectRatio: 1,
    disableFlip: false
  }
  const onDecoded = (decodedText: string): void => {
    cameraReady.value = true
    const now = Date.now()
    if (decodedText === lastScannedCode && now - lastScannedAt < 5000) {
      return
    }
    lastScannedCode = decodedText
    lastScannedAt = now
    if (!busy.value) {
      void submitCode(decodedText)
    }
  }
  const onScanError = (): void => {
    // 没识别到二维码时库会持续回调，这里不做处理
  }

  try {
    scanner = new Html5Qrcode(READER_ID, {
      verbose: false,
      formatsToSupport: [Html5QrcodeSupportedFormats.QR_CODE],
      useBarCodeDetectorIfSupported: false
    })
    try {
      await scanner.start({ facingMode: 'environment' }, config, onDecoded, onScanError)
    } catch (error) {
      const text = String(error)
      if (!/OverconstrainedError|NotFoundError|constraint/i.test(text)) {
        throw error
      }
      // 设备没有后置摄像头时退回默认摄像头
      await scanner.start({ facingMode: 'user' }, config, onDecoded, onScanError)
    }
    cameraReady.value = true
  } catch (error) {
    console.warn('[核销] 摄像头启动失败', error)
    await stopScanner()
    cameraReady.value = false
    cameraFailed.value = true
    cameraRetryable.value = !!navigator.mediaDevices?.getUserMedia
    cameraError.value = cameraFailureText(error)
  } finally {
    starting = false
  }
}

function pickPhoto(): void {
  fileInput.value?.click()
}

async function onPhotoPicked(event: Event): Promise<void> {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file || photoBusy.value) {
    return
  }
  photoBusy.value = true
  try {
    await nextTick()
    if (!fileScanner) {
      fileScanner = new Html5Qrcode(FILE_READER_ID, {
        verbose: false,
        formatsToSupport: [Html5QrcodeSupportedFormats.QR_CODE],
        useBarCodeDetectorIfSupported: false
      })
    }
    const decodedText = await fileScanner.scanFile(file, false)
    await submitCode(decodedText)
  } catch (error) {
    console.warn('[核销] 图片二维码识别失败', error)
    ElMessage.error('没有识别到二维码，请对准二维码重拍')
  } finally {
    try {
      fileScanner?.clear()
    } catch {
      // 忽略清理异常
    }
    fileScanner = null
    photoBusy.value = false
  }
}

onMounted(async () => {
  await loadEvent()
  if (!linkInvalid.value && !blocked.value) {
    await startCamera()
  }
})

onUnmounted(() => {
  if (timer) {
    window.clearTimeout(timer)
  }
  void stopScanner()
  try {
    fileScanner?.clear()
  } catch {
    // 忽略清理异常
  }
  fileScanner = null
})
</script>

<template>
  <div class="min-h-full page-bg-color">
    <div class="bg-theme-color px-20 pt-24 pb-28 text-white">
      <div class="font-12 leading-18 opacity-80">核销</div>
      <div class="mt-8 font-24 font-semibold leading-32">{{ event?.name || ' ' }}</div>
      <div v-if="event" class="mt-8 font-14 leading-22 opacity-90">{{ timeRange }}</div>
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
          ref="fileInput"
          type="file"
          accept="image/*"
          capture="environment"
          class="hidden"
          @change="onPhotoPicked"
        />
        <div
          id="checkin-file-reader"
          aria-hidden="true"
          style="position: fixed; left: -10000px; top: 0; width: 1px; height: 1px; overflow: hidden"
        />
        <div class="card-base overflow-hidden">
          <div class="relative bg-ink" style="aspect-ratio: 1">
            <div id="checkin-reader" class="h-full w-full" />
            <div
              v-if="cameraFailed"
              class="absolute inset-0 z-10 flex-col-center px-24 text-center text-white"
            >
              <div class="i-tabler-camera-off text-36 opacity-45" />
              <div class="mt-12 font-18 font-semibold leading-26">{{ cameraTitle }}</div>
              <div class="mt-8 max-w-280 font-12 leading-18 opacity-75">{{ cameraHint }}</div>
              <div class="mt-16 flex items-center justify-center gap-8">
                <el-button v-if="cameraRetryable" size="small" round @click="startCamera">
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
