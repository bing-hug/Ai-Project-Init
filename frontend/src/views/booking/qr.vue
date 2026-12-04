<script setup lang="ts">
import QRCode from 'qrcode'
import { fetchEvent } from '@/api/annual'
import type { EventItem, LocalBooking } from '@/types/annual'
import { formatDateTime, formatTimeRange } from '@/utils/datetime'
import { readLocalBooking } from '@/hooks/useLocalBooking'

const route = useRoute()
const router = useRouter()
const eventId = String(route.query.eventId || '')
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

/** 把签到二维码、姓名、届别画进同一张图，保存下来也能对上人 */
async function buildCard(): Promise<void> {
  if (!booking.value) {
    return
  }
  const qr = await QRCode.toDataURL(booking.value.code, {
    width: 920,
    margin: 0,
    color: { dark: '#0A0B0D', light: '#FFFFFF' }
  })
  const qrImage = await loadImage(qr)
  if (document.fonts?.ready) {
    await document.fonts.ready
  }

  const canvas = document.createElement('canvas')
  canvas.width = 720
  canvas.height = 940
  const ctx = canvas.getContext('2d')
  if (!ctx) {
    return
  }
  const ink = '#0A0B0D'
  const muted = '#8A9099'
  const font = '"PingFang SC", "Microsoft YaHei", "Noto Sans SC", sans-serif'

  ctx.fillStyle = '#FFFFFF'
  ctx.fillRect(0, 0, canvas.width, canvas.height)

  ctx.fillStyle = '#3AB4EC'
  ctx.fillRect(48, 52, 48, 4)

  ctx.textAlign = 'left'
  ctx.fillStyle = muted
  ctx.font = `22px ${font}`
  ctx.fillText('2026 校友年会 · 签到二维码', 48, 96)

  const eventName = event.value?.name || booking.value.eventName || '校友年会'
  ctx.fillStyle = ink
  ctx.font = `600 34px ${font}`
  ctx.fillText(fitText(ctx, eventName, 624), 48, 142)

  ctx.drawImage(qrImage, 130, 182, 460, 460)

  ctx.textAlign = 'center'
  ctx.fillStyle = ink
  ctx.font = `600 44px ${font}`
  ctx.fillText(fitText(ctx, booking.value.name, 600), 360, 700)

  ctx.fillStyle = '#5B6470'
  ctx.font = `28px ${font}`
  ctx.fillText(booking.value.gradYear || '', 360, 752)

  if (timeRange.value) {
    ctx.fillStyle = muted
    ctx.font = `22px ${font}`
    ctx.fillText(timeRange.value, 360, 796)
  }

  ctx.strokeStyle = '#E8EEF5'
  ctx.lineWidth = 1
  ctx.beginPath()
  ctx.moveTo(100, 836)
  ctx.lineTo(620, 836)
  ctx.stroke()

  ctx.fillStyle = muted
  ctx.font = `22px ${font}`
  ctx.fillText('入场时出示此码，工作人员扫码核销', 360, 884)

  cardUrl.value = canvas.toDataURL('image/png')
}

function fitText(ctx: CanvasRenderingContext2D, text: string, maxWidth: number): string {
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

onMounted(load)
</script>

<template>
  <div class="min-h-full page-bg-color pb-24">
    <div class="bg-theme-color px-20 pt-28 pb-40 text-white">
      <div class="font-12 leading-18 opacity-80">签到二维码</div>
      <div class="mt-8 font-28 font-semibold leading-36">{{ booking?.eventName || '' }}</div>
      <div v-if="event" class="mt-12 font-14 leading-22 opacity-90">{{ timeRange }}</div>
    </div>

    <div class="px-16 -mt-16">
      <div class="card-base px-20 py-24">
        <div class="flex-col-center">
          <img v-if="cardUrl" :src="cardUrl" class="w-280 rounded-8 border border-hairline" alt="签到二维码" />
          <div class="mt-16 text-center font-12 leading-18 text-muted">
            {{ isTouch ? '长按图片保存到相册' : '右键图片可另存为' }}
          </div>
        </div>
        <div class="mt-24 flex justify-between border-t border-hairline pt-16">
          <span class="font-14 leading-22 text-muted">预约时间</span>
          <span class="font-14 leading-22 text-ink tabular-nums">
            {{ formatDateTime(booking?.createdAt) }}
          </span>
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
