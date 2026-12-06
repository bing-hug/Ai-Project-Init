import axios from 'axios'
import http from '@/request'
import type {
  AdminAccount,
  AdminRole,
  AiConfig,
  AiConfigPayload,
  BookingPage,
  BookingResult,
  CurrentAdmin,
  EventItem,
  EventPayload,
  GalleryPage,
  GroupResult,
  KioskAsset,
  KioskAssetKind,
  KioskAssetPayload,
  LoginResult,
  PosterItem,
  PosterResult,
  ScanResult
} from '@/types/annual'

const BASE = import.meta.env.VITE_API_BASE_URL || '/annual-meetings'

interface QueryMap {
  [key: string]: string | number | boolean | undefined
}

function query(cmd: string, mode: string, extra: QueryMap = {}): QueryMap {
  return { cmd, mode, ...extra }
}

export function login(
  username: string,
  password: string
): Promise<LoginResult> {
  return http.POST<LoginResult>(
    '',
    { username, password },
    { params: query('auth', 'login') }
  )
}

export function fetchMe(): Promise<CurrentAdmin> {
  return http.GET<CurrentAdmin>('', query('auth', 'me'))
}

export function changePassword(
  oldPassword: string,
  newPassword: string
): Promise<void> {
  return http.POST<void>(
    '',
    { oldPassword, newPassword },
    { params: query('auth', 'changePassword') }
  )
}

export function fetchEvents(): Promise<EventItem[]> {
  return http.GET<EventItem[]>('', query('event', 'list'))
}

export function fetchEvent(eventId: string): Promise<EventItem> {
  return http.GET<EventItem>('', query('event', 'detail', { eventId }))
}

export function createEvent(payload: EventPayload): Promise<EventItem> {
  return http.POST<EventItem>('', payload, { params: query('event', 'create') })
}

export function updateEvent(payload: EventPayload): Promise<EventItem> {
  return http.POST<EventItem>('', payload, { params: query('event', 'update') })
}

export function fetchWechatOauthUrl(
  eventId: string,
  scene: 'booking' | 'photo' | 'gallery' = 'booking',
  extra: { tab?: string; posterId?: string; claim?: string } = {}
): Promise<{ url: string }> {
  return http.GET<{ url: string }>(
    '',
    query('wechat', 'oauthUrl', {
      eventId,
      scene,
      ...extra
    })
  )
}

export function fetchCurrentBooking(
  eventId: string,
  visitorToken: string
): Promise<BookingResult | null> {
  return http.GET<BookingResult | null>(
    '',
    query('booking', 'current', { eventId, visitorToken })
  )
}

export function createBooking(payload: {
  eventId: string
  visitorToken: string
  school: string
  name: string
  phone: string
  unit: string
}): Promise<BookingResult> {
  return http.POST<BookingResult>('', payload, {
    params: query('booking', 'create')
  })
}

export function fetchBookings(params: {
  eventId: string
  keyword?: string
  signed?: string
  page?: number
  size?: number
}): Promise<BookingPage> {
  return http.GET<BookingPage>('', query('booking', 'list', params))
}

export function removeBooking(bookingId: string): Promise<void> {
  return http.POST<void>(
    '',
    { bookingId },
    { params: query('booking', 'remove') }
  )
}

export function scanCode(code: string, eventId: string): Promise<ScanResult> {
  return http.POST<ScanResult>(
    '',
    { code, eventId },
    { params: query('signin', 'scan') }
  )
}

export function fetchAssets(
  kind: KioskAssetKind,
  all = false
): Promise<KioskAsset[]> {
  return http.GET<KioskAsset[]>(
    '',
    query('poster', 'assetList', all ? { kind, all: 1 } : { kind })
  )
}

export function saveAsset(
  payload: KioskAssetPayload,
  file?: File
): Promise<KioskAsset> {
  const form = new FormData()
  if (file) {
    form.append('file', file)
  }
  return http.POST<KioskAsset>('', form, {
    params: query('poster', 'assetSave', { ...payload })
  })
}

export function deleteAsset(id: string): Promise<void> {
  return http.POST<void>('', { id }, { params: query('poster', 'assetDelete') })
}

export function createPoster(
  form: FormData,
  eventId: string,
  outfitId: string,
  backgroundId: string,
  visitorToken?: string
): Promise<PosterResult> {
  return http.POST<PosterResult>('', form, {
    params: query('poster', 'create', {
      eventId,
      outfitId,
      backgroundId,
      ...(visitorToken ? { visitorToken } : {})
    })
  })
}

export function fetchGallery(params: {
  eventId: string
  scope: 'mine' | 'all'
  page: number
  size: number
  visitorToken?: string
}): Promise<GalleryPage> {
  return http.GET<GalleryPage>('', query('poster', 'gallery', { ...params }))
}

export function claimPoster(params: {
  posterId: string
  claim: string
  visitorToken: string
}): Promise<{ claimed: boolean }> {
  return http.POST<{ claimed: boolean }>('', params, {
    params: query('poster', 'claim')
  })
}

export function fetchPosters(
  eventId: string,
  kind?: string
): Promise<PosterItem[]> {
  return http.GET<PosterItem[]>('', query('poster', 'list', { eventId, kind }))
}

export function removePoster(posterId: string): Promise<void> {
  return http.POST<void>(
    '',
    { posterId },
    { params: query('poster', 'delete') }
  )
}

export function createGroup(eventId: string): Promise<GroupResult> {
  return http.POST<GroupResult>(
    '',
    { eventId },
    { params: query('poster', 'groupCreate') }
  )
}

export function fetchAiConfig(): Promise<AiConfig> {
  return http.GET<AiConfig>('', query('poster', 'configGet'))
}

export function saveAiConfig(payload: AiConfigPayload): Promise<AiConfig> {
  return http.POST<AiConfig>('', payload, {
    params: query('poster', 'configSave')
  })
}

export function saveAiProvider(payload: {
  id?: string
  name: string
  protocol: string
  model: string
  baseUrl: string
  apiKey?: string
}): Promise<AiConfig> {
  return http.POST<AiConfig>('', payload, {
    params: query('poster', 'providerSave')
  })
}

export function activateAiProvider(providerId: string): Promise<AiConfig> {
  return http.POST<AiConfig>(
    '',
    { providerId },
    { params: query('poster', 'providerActivate') }
  )
}

export function deleteAiProvider(providerId: string): Promise<void> {
  return http.POST<void>(
    '',
    { providerId },
    { params: query('poster', 'providerDelete') }
  )
}

export function fetchAdmins(): Promise<AdminAccount[]> {
  return http.GET<AdminAccount[]>('', query('admin', 'list'))
}

export function createAdmin(payload: {
  username: string
  password: string
  role: AdminRole
}): Promise<AdminAccount> {
  return http.POST<AdminAccount>('', payload, {
    params: query('admin', 'create')
  })
}

export function updateAdminRole(
  id: string,
  role: AdminRole
): Promise<AdminAccount> {
  return http.POST<AdminAccount>(
    '',
    { id, role },
    { params: query('admin', 'updateRole') }
  )
}

export function resetAdminPassword(
  id: string,
  newPassword: string
): Promise<void> {
  return http.POST<void>(
    '',
    { id, newPassword },
    { params: query('admin', 'resetPassword') }
  )
}

export function setAdminEnabled(
  id: string,
  enabled: boolean
): Promise<AdminAccount> {
  return http.POST<AdminAccount>(
    '',
    { id, enabled },
    { params: query('admin', 'setEnabled') }
  )
}

/**
 * 二进制下载：二维码 PNG、名单 XLSX。走独立实例，避免响应拦截器把 blob 当 JSON 解析。
 */
export async function downloadBinary(
  params: QueryMap,
  filename: string
): Promise<void> {
  const client = axios.create({
    baseURL: BASE,
    responseType: 'blob',
    timeout: 180000
  })
  const token = localStorage.getItem('annual-meeting-token')
  const response = await client.get('', {
    params,
    headers: token ? { Authorization: 'Bearer ' + token } : {}
  })
  const type = String(response.headers['content-type'] || '')
  if (type.indexOf('application/json') >= 0) {
    const text = await (response.data as Blob).text()
    const payload = JSON.parse(text) as { msg?: string }
    throw new Error(payload.msg || '下载失败')
  }
  const url = URL.createObjectURL(response.data as Blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}

export function downloadBookingQr(
  eventId: string,
  eventName: string
): Promise<void> {
  return downloadBinary(
    query('event', 'bookingQr', { eventId }),
    '预约二维码-' + eventName + '.png'
  )
}

export function downloadPhotoQr(
  eventId: string,
  eventName: string
): Promise<void> {
  return downloadBinary(
    query('event', 'photoQr', { eventId }),
    '拍照二维码-' + eventName + '.png'
  )
}

export function downloadBookingList(
  eventId: string,
  eventName: string
): Promise<void> {
  return downloadBinary(
    query('booking', 'export', { eventId }),
    '预约名单-' + eventName + '.xlsx'
  )
}

export function fileUrl(publicUrl: string | null): string {
  if (!publicUrl) {
    return ''
  }
  return publicUrl
}
