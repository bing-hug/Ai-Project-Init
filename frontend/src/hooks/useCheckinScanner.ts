import { fetchEvent, scanCode } from '@/api/annual'
import type { EventItem, ScanResult } from '@/types/annual'
import { formatTimeRange } from '@/utils/datetime'
import { useCheckinCamera } from './useCheckinCamera'
import { useCheckinFileScan } from './useCheckinFileScan'

export function useCheckinScanner() {
  const route = useRoute()
  const eventId = String(route.query.eventId || '')

  const event = ref<EventItem | null>(null)
  const loading = ref(true)
  const linkInvalid = ref(false)
  const result = ref<ScanResult | null>(null)
  const busy = ref(false)

  const camera = useCheckinCamera((code) => {
    if (!busy.value) {
      void submitCode(code)
    }
  })
  const fileScan = useCheckinFileScan((code) => {
    if (!busy.value) {
      void submitCode(code)
    }
  })
  const { cameraFailed, cameraError, cameraRetryable } = camera

  const cameraStatus = computed(() => {
    if (fileScan.photoBusy.value) {
      return '正在识别照片'
    }
    if (camera.cameraReady.value) {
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
    camera.pauseAfterResult()
  }

  function resume(): void {
    result.value = null
    busy.value = false
    if (cameraFailed.value) {
      return
    }
    camera.resumeCamera()
  }

  onMounted(async () => {
    await loadEvent()
    if (!linkInvalid.value && !blocked.value) {
      await camera.startCamera()
    }
  })

  onUnmounted(() => {
    camera.dispose()
    fileScan.dispose()
  })

  return {
    event,
    loading,
    linkInvalid,
    result,
    cameraFailed,
    cameraRetryable,
    photoBusy: fileScan.photoBusy,
    cameraStatus,
    cameraTitle,
    cameraHint,
    blocked,
    blockedDetail,
    timeRange,
    setFileRef: fileScan.setFileRef,
    startCamera: camera.startCamera,
    pickPhoto: fileScan.pickPhoto,
    onPhotoPicked: fileScan.onPhotoPicked,
    resume
  }
}
