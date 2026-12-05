import QRCode from 'qrcode'
import { ElMessage } from 'element-plus'
import { createPoster } from '@/api/annual'
import type { KioskAsset } from '@/types/annual'
import { THEME_COLORS } from '@/utils/theme'
import { describePosterError } from './kioskPosterText'

interface KioskPosterDeps {
  getEventId: () => string
  getOutfit: () => KioskAsset | null
  getBackground: () => KioskAsset | null
  getKioskUrl: () => string | undefined
  onGenerated: () => void
  onRetake: () => void
}

export function useKioskPoster(deps: KioskPosterDeps) {
  const posterUrl = ref('')
  const posterQr = ref('')
  const qrLink = ref('')
  const shotUrl = ref('')
  const shotFile = ref<File | null>(null)
  const generateError = ref('')
  const shareOpen = ref(false)

  function saveShot(blob: Blob, filename: string): void {
    shotFile.value = new File([blob], filename, {
      type: blob.type || 'image/jpeg'
    })
    if (shotUrl.value) {
      URL.revokeObjectURL(shotUrl.value)
    }
    shotUrl.value = URL.createObjectURL(blob)
  }

  async function generatePoster(): Promise<void> {
    const outfit = deps.getOutfit()
    const background = deps.getBackground()
    if (!shotFile.value || !outfit || !background) {
      return
    }
    generateError.value = ''
    const form = new FormData()
    form.append('file', shotFile.value)

    try {
      const result = await createPoster(
        form,
        deps.getEventId(),
        outfit.id,
        background.id
      )
      posterUrl.value = result.posterUrl
      await buildQr()
      deps.onGenerated()
    } catch (error) {
      generateError.value = describePosterError(error)
    }
  }

  async function buildQr(): Promise<void> {
    try {
      // 后台下发的 kioskUrl 带局域网地址；用它的 origin 拼海报地址，避免大屏用 localhost 打开时二维码手机打不开
      const origin = (() => {
        try {
          return new URL(deps.getKioskUrl() || window.location.href).origin
        } catch {
          return window.location.origin
        }
      })()
      const absolute = new URL(posterUrl.value, origin).href
      qrLink.value = absolute
      posterQr.value = await QRCode.toDataURL(absolute, {
        width: 520,
        margin: 1,
        color: { dark: THEME_COLORS.qrDark, light: THEME_COLORS.qrLight }
      })
    } catch {
      posterQr.value = ''
      qrLink.value = ''
    }
  }

  async function retryGenerate(): Promise<void> {
    if (!shotFile.value) {
      await retake()
      return
    }
    await generatePoster()
  }

  function clearDraft(): void {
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
  }

  async function retake(): Promise<void> {
    clearDraft()
    deps.onRetake()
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

  return {
    posterUrl,
    posterQr,
    qrLink,
    shotUrl,
    shotFile,
    generateError,
    shareOpen,
    saveShot,
    generatePoster,
    buildQr,
    retryGenerate,
    retake,
    clearDraft,
    showShare,
    copyLink
  }
}
