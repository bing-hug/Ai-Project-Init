import { fetchAssets, fetchEvent, fetchWechatOauthUrl } from '@/api/annual'
import type { EventItem, KioskAsset } from '@/types/annual'
import { buildGalleryUrl, buildQrImage } from '@/utils/gallery'
import { followVisitorAuthUrl } from '@/utils/visitorAuth'
import { describePosterError } from './kioskPosterText'
import { useKioskCamera } from './useKioskCamera'
import { useKioskPoster } from './useKioskPoster'

type Stage = 'outfit' | 'background' | 'capture' | 'generating' | 'poster'

const PAGE_SIZE = 4

export function useKioskPhoto() {
  const route = useRoute()
  const router = useRouter()
  const eventId = String(route.query.eventId || '')
  const mode = String(route.query.mode || '')
  const isMobile = computed(() => mode === 'mobile')
  const visitorToken = ref(String(route.query.visitorToken || ''))

  const event = ref<EventItem | null>(null)
  const outfits = ref<KioskAsset[]>([])
  const backgrounds = ref<KioskAsset[]>([])
  const selectedOutfitId = ref('')
  const selectedBackgroundId = ref('')
  const page = ref(0)
  const stage = ref<Stage>('outfit')
  const loading = ref(true)
  const redirecting = ref(false)
  const loadError = ref('')
  const endedQr = ref('')

  const fileRef = ref<HTMLInputElement>()

  const camera = useKioskCamera((blob, filename) => {
    void handleShot(blob, filename)
  })
  const poster = useKioskPoster({
    getEventId: () => eventId,
    getOutfit: () => selectedOutfit.value,
    getBackground: () => selectedBackground.value,
    getKioskUrl: () => event.value?.kioskUrl,
    getVisitorToken: () => visitorToken.value,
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
    () =>
      outfits.value.find((item) => item.id === selectedOutfitId.value) || null
  )
  const selectedBackground = computed(
    () =>
      backgrounds.value.find(
        (item) => item.id === selectedBackgroundId.value
      ) || null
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
    return isMobile.value ? '保存你的海报' : '扫码进入海报列表'
  })

  const setFileRef = (el: unknown): void => {
    fileRef.value = (el as HTMLInputElement | undefined) ?? undefined
  }

  async function load(): Promise<void> {
    loading.value = true
    loadError.value = ''
    if (!eventId) {
      loading.value = false
      loadError.value = '拍照链接缺少场次参数，请从后台重新下载拍照二维码'
      return
    }
    let detail: EventItem
    try {
      const [eventDetail, outfitList, backgroundList] = await Promise.all([
        fetchEvent(eventId),
        fetchAssets('OUTFIT'),
        fetchAssets('BACKGROUND')
      ])
      detail = eventDetail
      event.value = eventDetail
      outfits.value = outfitList
      backgrounds.value = backgroundList
    } catch {
      loading.value = false
      loadError.value = '场次不存在或已经下线'
      return
    }
    loading.value = false

    if (detail.status === 'ENDED') {
      // 一体机没有 openid，结束后只展示列表二维码，让手机扫码进入
      if (!isMobile.value) {
        endedQr.value = await buildQrImage(
          buildGalleryUrl(eventId, 'all', { kioskUrl: detail.kioskUrl }),
          360
        ).catch(() => '')
      }
      return
    }

    if (isMobile.value && !visitorToken.value) {
      redirecting.value = true
      try {
        const result = await fetchWechatOauthUrl(eventId, 'photo')
        const token = await followVisitorAuthUrl(result.url, router)
        if (token) {
          visitorToken.value = token
          redirecting.value = false
        }
      } catch {
        redirecting.value = false
        loadError.value = '微信授权未完成，请重新打开拍照二维码'
      }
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

  function openGallery(tab: 'mine' | 'all' = 'mine'): void {
    const query: Record<string, string> = { eventId, tab }
    if (visitorToken.value) {
      query.visitorToken = visitorToken.value
    }
    void router.push({ path: '/gallery', query })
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
    redirecting,
    loadError,
    endedQr,
    isMobile,
    videoRef,
    fileRef,
    posterUrl: poster.posterUrl,
    galleryQr: poster.galleryQr,
    galleryLink: poster.galleryLink,
    shotUrl: poster.shotUrl,
    shotFile: poster.shotFile,
    cameraError,
    generateError: poster.generateError,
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
    retryGenerate: poster.retryGenerate,
    retake: poster.retake,
    openGallery
  }
}
