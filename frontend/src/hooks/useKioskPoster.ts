import { createPoster } from '@/api/annual'
import type { KioskAsset } from '@/types/annual'
import { buildGalleryUrl, buildQrImage } from '@/utils/gallery'
import { describePosterError } from './kioskPosterText'

interface KioskPosterDeps {
  getEventId: () => string
  getOutfit: () => KioskAsset | null
  getBackground: () => KioskAsset | null
  getKioskUrl: () => string | undefined
  getVisitorToken: () => string
  onGenerated: () => void
  onRetake: () => void
}

export function useKioskPoster(deps: KioskPosterDeps) {
  const posterUrl = ref('')
  const galleryQr = ref('')
  const galleryLink = ref('')
  const shotUrl = ref('')
  const shotFile = ref<File | null>(null)
  const generateError = ref('')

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
        background.id,
        deps.getVisitorToken() || undefined
      )
      posterUrl.value = result.posterUrl
      // 一体机匿名生成才返回认领凭证；手机端海报已直接绑定 openid，不需要二维码
      if (result.claimToken) {
        galleryLink.value = buildGalleryUrl(deps.getEventId(), 'all', {
          kioskUrl: deps.getKioskUrl(),
          posterId: result.posterId,
          claim: result.claimToken
        })
        galleryQr.value = await buildQrImage(galleryLink.value, 520).catch(
          () => ''
        )
      }
      deps.onGenerated()
    } catch (error) {
      generateError.value = describePosterError(error)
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
    galleryQr.value = ''
    galleryLink.value = ''
    generateError.value = ''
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

  return {
    posterUrl,
    galleryQr,
    galleryLink,
    shotUrl,
    shotFile,
    generateError,
    saveShot,
    generatePoster,
    retryGenerate,
    retake,
    clearDraft
  }
}
