import QRCode from 'qrcode'
import { THEME_COLORS } from './theme'

/**
 * 海报列表的绝对地址：二维码必须带可被手机访问的 origin，
 * 优先用后台下发的 kioskUrl（部署时配的局域网/公网地址），拿不到再退回当前页面。
 */
export function galleryOrigin(kioskUrl?: string): string {
  try {
    return new URL(kioskUrl || window.location.href).origin
  } catch {
    return window.location.origin
  }
}

export function buildGalleryUrl(
  eventId: string,
  tab: 'mine' | 'all',
  options: { kioskUrl?: string; posterId?: string; claim?: string } = {}
): string {
  const params = new URLSearchParams({ eventId, tab })
  if (options.posterId) {
    params.set('posterId', options.posterId)
  }
  if (options.claim) {
    params.set('claim', options.claim)
  }
  return `${galleryOrigin(options.kioskUrl)}/#/gallery?${params.toString()}`
}

export async function buildQrImage(
  content: string,
  width = 480
): Promise<string> {
  return QRCode.toDataURL(content, {
    width,
    margin: 1,
    color: { dark: THEME_COLORS.qrDark, light: THEME_COLORS.qrLight }
  })
}
