<script setup lang="ts">
import QRCode from 'qrcode'
import { fetchEvent } from '@/api/annual'
import type { EventItem, LocalBooking } from '@/types/annual'
import { formatDateTime, formatTimeRange } from '@/utils/datetime'
import { readLocalBooking } from '@/hooks/useLocalBooking'
import { THEME_COLORS } from '@/utils/theme'

const route = useRoute()
const router = useRouter()
const eventId = String(route.query.eventId || '')
const visitorToken = String(route.query.visitorToken || '')
const booking = ref<LocalBooking | null>(null)
const event = ref<EventItem | null>(null)
const cardUrl = ref('')
const isTouch = ref(false)

const timeRange = computed(() =>
  event.value ? formatTimeRange(event.value.startAt, event.value.endAt) : ''
)

async function load(): Promise<void> {
  isTouch.value = window.matchMedia('(pointer: coarse)').matches
  booking.value = readLocalBooking(eventId)
  if (!booking.value) {
    router.replace({ path: '/booking', query: { eventId } })
    return
  }
  try {
    event.value = await fetchEvent(eventId)
  } catch {
    event.value = null
  }
  await buildCard()
}

/** 把签到二维码和预约资料画进同一张图，保存下来也能对上人 */
async function buildCard(): Promise<void> {
  if (!booking.value) {
    return
  }
  const qr = await QRCode.toDataURL(booking.value.code, {
    width: 920,
    margin: 0,
    color: { dark: THEME_COLORS.qrDark, light: THEME_COLORS.qrLight }
  })
  const qrImage = await loadImage(qr)
  if (document.fonts?.ready) {
    await document.fonts.ready
  }

  const canvas = document.createElement('canvas')
  canvas.width = 720
  canvas.height = 1000
  const ctx = canvas.getContext('2d')
  if (!ctx) {
    return
  }
  const font = '"PingFang SC", "Microsoft YaHei", "Noto Sans SC", sans-serif'

  ctx.fillStyle = THEME_COLORS.pageBg
  ctx.fillRect(0, 0, canvas.width, canvas.height)

  ctx.fillStyle = THEME_COLORS.accent
  ctx.fillRect(48, 52, 48, 4)

  ctx.textAlign = 'left'
  ctx.fillStyle = THEME_COLORS.textMuted
  ctx.font = `22px ${font}`
  ctx.fillText('2026 校友年会 · 签到二维码', 48, 96)

  const eventName = event.value?.name || booking.value.eventName || '校友年会'
  ctx.fillStyle = THEME_COLORS.textPrimary
  ctx.font = `600 34px ${font}`
  ctx.fillText(fitText(ctx, eventName, 624), 48, 142)

  ctx.drawImage(qrImage, 130, 176, 460, 460)

  ctx.textAlign = 'center'
  ctx.fillStyle = THEME_COLORS.textPrimary
  ctx.font = `600 44px ${font}`
  ctx.fillText(fitText(ctx, booking.value.name, 600), 360, 694)

  ctx.fillStyle = THEME_COLORS.textRegular
  ctx.font = `26px ${font}`
  ctx.fillText(fitText(ctx, booking.value.school, 600), 360, 742)
  ctx.fillText(fitText(ctx, booking.value.unit, 600), 360, 780)

  ctx.fillStyle = THEME_COLORS.textMuted
  ctx.font = `24px ${font}`
  ctx.fillText(booking.value.phone, 360, 818)

  if (timeRange.value) {
    ctx.fillStyle = THEME_COLORS.textMuted
    ctx.font = `22px ${font}`
    ctx.fillText(timeRange.value, 360, 858)
  }

  ctx.strokeStyle = THEME_COLORS.divider
  ctx.lineWidth = 1
  ctx.beginPath()
  ctx.moveTo(100, 900)
  ctx.lineTo(620, 900)
  ctx.stroke()

  ctx.fillStyle = THEME_COLORS.textMuted
  ctx.font = `22px ${font}`
  ctx.fillText('入场时出示此码，工作人员扫码核销', 360, 944)

  cardUrl.value = canvas.toDataURL('image/png')
}

function fitText(
  ctx: CanvasRenderingContext2D,
  text: string,
  maxWidth: number
): string {
  if (ctx.measureText(text).width <= maxWidth) {
    return text
  }
  let value = text
  while (value.length > 4 && ctx.measureText(value + '…').width > maxWidth) {
    value = value.slice(0, -1)
  }
  return value + '…'
}

function loadImage(src: string): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const image = new Image()
    image.onload = () => resolve(image)
    image.onerror = reject
    image.src = src
  })
}

function downloadCard(): void {
  if (!cardUrl.value || !booking.value) {
    return
  }
  const link = document.createElement('a')
  link.href = cardUrl.value
  link.download = '签到二维码-' + booking.value.name + '.png'
  link.click()
}

function editBooking(): void {
  if (!visitorToken) {
    return
  }
  router.push({
    path: '/booking',
    query: { eventId, visitorToken, edit: '1' }
  })
}

onMounted(load)
</script>

<template>
  <div class="h-full overflow-y-auto page-bg-color pb-safe">
    <div
      class="relative overflow-hidden bg-gradient-to-br from-wine to-theme-color px-20 pt-28 pb-40 text-white"
    >
      <div class="h-3 w-40 rounded-full bg-gold" />
      <div class="mt-12 font-12 leading-18 text-gold/70">签到二维码</div>
      <div class="mt-8 font-28 font-semibold leading-36">
        {{ booking?.eventName || '' }}
      </div>
      <div v-if="event" class="mt-12 font-14 leading-22 text-white/60">
        {{ timeRange }}
      </div>
    </div>

    <div class="px-16 -mt-16 mb-24">
      <div class="card-base px-20 py-24">
        <div class="flex-col-center">
          <img
            v-if="cardUrl"
            :src="cardUrl"
            class="w-280 rounded-8 border border-gold/40"
            alt="签到二维码"
          />
          <div class="mt-16 text-center font-12 leading-18 text-muted">
            {{ isTouch ? '长按图片保存到相册' : '右键图片可另存为' }}
          </div>
        </div>
        <div class="mt-24 flex justify-between border-t border-line pt-16">
          <span class="font-14 leading-22 text-muted">预约时间</span>
          <span class="font-14 leading-22 text-ink tabular-nums">
            {{ formatDateTime(booking?.createdAt) }}
          </span>
        </div>
        <div
          v-if="visitorToken"
          class="mt-8 flex justify-between border-t border-line pt-16"
        >
          <span class="font-14 leading-22 text-muted">预约资料</span>
          <button
            type="button"
            class="font-14 leading-22 text-theme-color"
            @click="editBooking"
          >
            修改资料
          </button>
        </div>
        <el-button
          v-if="!isTouch"
          class="mt-24 w-full"
          type="primary"
          size="large"
          round
          @click="downloadCard"
        >
          下载图片
        </el-button>
      </div>
    </div>
  </div>
</template>
