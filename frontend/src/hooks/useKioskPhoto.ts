import { fetchAssets, fetchEvent } from '@/api/annual'
import type { EventItem, KioskAsset } from '@/types/annual'
import { describePosterError } from './kioskPosterText'
import { useKioskCamera } from './useKioskCamera'
import { useKioskPoster } from './useKioskPoster'

type Stage = 'outfit' | 'background' | 'capture' | 'generating' | 'poster'

const PAGE_SIZE = 4

export function useKioskPhoto() {
  const route = useRoute()
  const eventId = String(route.query.eventId || '')

  const event = ref<EventItem | null>(null)
  const outfits = ref<KioskAsset[]>([])
  const backgrounds = ref<KioskAsset[]>([])
  const selectedOutfitId = ref('')
  const selectedBackgroundId = ref('')
  const page = ref(0)
  const stage = ref<Stage>('outfit')
  const loading = ref(true)
  const loadError = ref('')

  const fileRef = ref<HTMLInputElement>()

  const camera = useKioskCamera((blob, filename) => {
    void handleShot(blob, filename)
  })
  const poster = useKioskPoster({
    getEventId: () => eventId,
    getOutfit: () => selectedOutfit.value,
    getBackground: () => selectedBackground.value,
    getKioskUrl: () => event.value?.kioskUrl,
    onGenerated: () => {
      stage.value = 'poster'
    },
    onRetake: () => {
      stage.value = 'capture'
      void camera.startCamera()
    }
  })
  const { videoRef, cameraError, countdown, countdownActive } = camera

  const ended = computed(() => event.value?.status === 'ENDED')
  const selectedOutfit = computed(
    () => outfits.value.find((item) => item.id === selectedOutfitId.value) || null
  )
  const selectedBackground = computed(
    () =>
      backgrounds.value.find((item) => item.id === selectedBackgroundId.value) ||
      null
  )
  const activeAssets = computed(() =>
    stage.value === 'background' ? backgrounds.value : outfits.value
  )
  const pageCount = computed(() =>
    Math.max(1, Math.ceil(activeAssets.value.length / PAGE_SIZE))
  )
  const visibleAssets = computed(() =>
    activeAssets.value.slice(
      page.value * PAGE_SIZE,
      page.value * PAGE_SIZE + PAGE_SIZE
    )
  )
  const pageLabel = computed(
    () =>
      `${String(page.value + 1).padStart(2, '0')} / ${String(pageCount.value).padStart(2, '0')}`
  )
  const stepIndex = computed(() => {
    if (stage.value === 'outfit') return 1
    if (stage.value === 'background') return 2
    if (stage.value === 'capture') return 3
    if (stage.value === 'generating') return 4
    return 5
  })
  const headerNote = computed(() => {
    if (stage.value === 'outfit') return '第一步 · 选服装'
    if (stage.value === 'background') return '第二步 · 选背景'
    if (stage.value === 'capture') return '第三步 · 拍照'
    if (stage.value === 'generating') return 'AI 正在生成'
    return '扫码保存海报'
  })

  const setFileRef = (el: unknown): void => {
    fileRef.value = (el as HTMLInputElement | undefined) ?? undefined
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
      const [detail, outfitList, backgroundList] = await Promise.all([
        fetchEvent(eventId),
        fetchAssets('OUTFIT'),
        fetchAssets('BACKGROUND')
      ])
      event.value = detail
      outfits.value = outfitList
      backgrounds.value = backgroundList
    } catch {
      loadError.value = '场次不存在或已经下线'
    } finally {
      loading.value = false
    }
  }

  async function chooseAsset(item: KioskAsset): Promise<void> {
    if (stage.value === 'outfit') {
      selectedOutfitId.value = item.id
      page.value = 0
      stage.value = 'background'
      return
    }
    if (stage.value === 'background') {
      selectedBackgroundId.value = item.id
      page.value = 0
      await enterCapture()
    }
  }

  function changePage(delta: number): void {
    page.value = (page.value + delta + pageCount.value) % pageCount.value
  }

  async function enterCapture(): Promise<void> {
    if (!selectedOutfit.value || !selectedBackground.value) {
      return
    }
    stage.value = 'capture'
    await nextTick()
    await camera.startCamera()
  }

  function goOutfit(): void {
    camera.clearCountdown()
    camera.stopCamera()
    poster.clearDraft()
    page.value = 0
    stage.value = 'outfit'
  }

  function goBackground(): void {
    camera.clearCountdown()
    camera.stopCamera()
    poster.clearDraft()
    page.value = 0
    stage.value = 'background'
  }

  async function handleShot(blob: Blob, filename: string): Promise<void> {
    if (!selectedOutfit.value || !selectedBackground.value) {
      return
    }
    camera.clearCountdown()
    camera.stopCamera()
    poster.saveShot(blob, filename)
    stage.value = 'generating'
    await poster.generatePoster()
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

  onMounted(load)
  onBeforeUnmount(() => {
    camera.dispose()
    if (poster.shotUrl.value) {
      URL.revokeObjectURL(poster.shotUrl.value)
    }
  })

  return {
    event,
    outfits,
    backgrounds,
    selectedOutfitId,
    selectedBackgroundId,
    page,
    stage,
    loading,
    loadError,
    videoRef,
    fileRef,
    posterUrl: poster.posterUrl,
    posterQr: poster.posterQr,
    qrLink: poster.qrLink,
    shotUrl: poster.shotUrl,
    shotFile: poster.shotFile,
    cameraError,
    generateError: poster.generateError,
    shareOpen: poster.shareOpen,
    countdown,
    countdownActive,
    ended,
    selectedOutfit,
    selectedBackground,
    pageCount,
    visibleAssets,
    pageLabel,
    stepIndex,
    headerNote,
    setVideoRef: camera.setVideoRef,
    setFileRef,
    stopCamera: camera.stopCamera,
    clearCountdown: camera.clearCountdown,
    load,
    chooseAsset,
    changePage,
    startCamera: camera.startCamera,
    enterCapture,
    goOutfit,
    goBackground,
    startCountdown: camera.startCountdown,
    cancelCountdown: camera.cancelCountdown,
    captureFrame: camera.captureFrame,
    handleShot,
    pickFile,
    onFileChange,
    friendlyError: describePosterError,
    generatePoster: poster.generatePoster,
    buildQr: poster.buildQr,
    retryGenerate: poster.retryGenerate,
    retake: poster.retake,
    showShare: poster.showShare,
    copyLink: poster.copyLink
  }
}
