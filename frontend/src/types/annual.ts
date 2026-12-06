export type EventStatus = 'NOT_STARTED' | 'RUNNING' | 'ENDED'
export type AdminRole = 'ADMIN' | 'MANAGER'
export type PosterKind = 'POSTER' | 'PHOTO' | 'GROUP'
export type KioskAssetKind = 'OUTFIT' | 'BACKGROUND'
export type ScanStatus =
  | 'SIGNED'
  | 'ALREADY_SIGNED'
  | 'NOT_FOUND'
  | 'NOT_STARTED'
  | 'ENDED'
  | 'WRONG_EVENT'
  | 'INVALID_CODE'
  | 'LINK_INVALID'

export interface ApiEnvelope<T> {
  result: number
  code: number
  msg: string
  data: T
}

export interface LoginResult {
  token: string
  username: string
  role: AdminRole
  expiresAt: string
}

export interface CurrentAdmin {
  username: string
  role: AdminRole
  lastLoginAt: string | null
}

export interface EventItem {
  id: string
  name: string
  startAt: string
  endAt: string
  themeText: string | null
  logoUrl: string | null
  bookingEnabled: boolean
  status: EventStatus
  bookingUrl: string
  checkinUrl: string
  kioskUrl: string
  total?: number
  signed?: number
  unsigned?: number
}

export interface EventPayload {
  id?: string
  name: string
  startAt: string
  endAt: string
  themeText: string
  logoUrl?: string
  bookingEnabled: boolean
}

export interface BookingItem {
  id: string
  eventId: string
  school: string
  name: string
  phone: string
  unit: string
  signed: boolean
  signedAt: string | null
  createdAt: string
}

export interface BookingPage {
  eventId: string
  eventName: string
  total: number
  signed: number
  unsigned: number
  page: number
  size: number
  count: number
  list: BookingItem[]
}

export interface BookingResult {
  bookingId: string
  code: string
  eventId: string
  eventName: string
  school: string
  name: string
  phone: string
  unit: string
  signed: boolean
  startAt: string
  createdAt: string
}

export interface ScanResult {
  status: ScanStatus
  message: string
  eventName: string | null
  school?: string
  name?: string
  phone?: string
  unit?: string
  signedAt?: string | null
  startAt?: string
  bookingId?: string
}

export interface KioskAsset {
  id: string
  kind: KioskAssetKind
  name: string
  prompt: string
  imageUrl: string
  enabled: boolean
  sort: number
  createdAt: string
}

export interface KioskAssetPayload {
  id?: string
  kind: KioskAssetKind
  name: string
  prompt: string
  enabled: boolean
  sort: number
}

export interface PosterAiInput {
  prompt: string
  image: string
  imageEncoding?: string
  outfit: string
  background: string
  outfitImage: string
  backgroundImage: string
  outfitImagePayload?: string
  backgroundImagePayload?: string
}

export interface PosterItem {
  id: string
  kind: PosterKind
  url: string
  photoUrl: string | null
  outfitId: string | null
  backgroundId: string | null
  outfitName: string | null
  backgroundName: string | null
  aiInput: PosterAiInput | null
  sourceImageUrl?: string | null
  createdAt: string
}

export interface PosterResult {
  posterId: string
  posterUrl: string
  photoUrl: string
  outfitName: string
  backgroundName: string
  /** 一体机匿名生成时返回，用于扫码后认领到微信 */
  claimToken?: string
}

export interface GalleryItem {
  id: string
  url: string
  photoUrl: string | null
  outfitName: string | null
  backgroundName: string | null
  createdAt: string
  mine: boolean
}

export interface GalleryPage {
  eventId: string
  eventName: string
  page: number
  size: number
  total: number
  hasMore: boolean
  list: GalleryItem[]
}

export interface GroupResult {
  groupId: string
  url: string
  count: number
}

export interface AiProvider {
  id: string
  name: string
  protocol: 'mock' | 'openai' | 'volcengine'
  baseUrl: string
  model: string
  builtin: boolean
  hasKey: boolean
  apiKeyMasked: string
}

export interface AiConfig {
  provider: string
  model: string
  baseUrl: string
  hasKey: boolean
  apiKeyMasked: string
  activeProviderId: string
  providers: AiProvider[]
}

export interface AiConfigPayload {
  provider: string
  model: string
  baseUrl: string
  apiKey?: string
}

export interface AdminAccount {
  id: string
  username: string
  role: AdminRole
  enabled: boolean
  createdAt: string
  lastLoginAt: string | null
}

export interface LocalBooking {
  bookingId: string
  code: string
  eventName: string
  school: string
  name: string
  phone: string
  unit: string
  startAt: string
  createdAt: string
}
