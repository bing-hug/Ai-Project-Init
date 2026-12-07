<script setup lang="ts">
import type { FormInstance, FormRules } from 'element-plus'
import {
  createBooking,
  fetchCurrentBooking,
  fetchEvent,
  fetchWechatOauthUrl
} from '@/api/annual'
import type { BookingResult, EventItem } from '@/types/annual'
import { formatTimeRange } from '@/utils/datetime'
import { readLocalBooking, saveLocalBooking } from '@/hooks/useLocalBooking'
import { followVisitorAuthUrl } from '@/utils/visitorAuth'

const route = useRoute()
const router = useRouter()
const eventId = String(route.query.eventId || '')
const visitorToken = ref(String(route.query.visitorToken || ''))
const editing = computed(() => route.query.edit === '1')

const event = ref<EventItem | null>(null)
const existing = ref<BookingResult | null>(null)
const loading = ref(true)
const redirecting = ref(false)
const errorText = ref('')
const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive({ school: '', name: '', phone: '', unit: '' })

const rules: FormRules = {
  school: [
    { required: true, message: '请填写学校', trigger: 'blur' },
    { min: 2, max: 30, message: '学校为 2–30 个字', trigger: 'blur' }
  ],
  name: [
    { required: true, message: '请填写姓名', trigger: 'blur' },
    { min: 2, max: 30, message: '姓名为 2–30 个字', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请填写手机号', trigger: 'blur' },
    {
      pattern: /^1[3-9]\d{9}$/,
      message: '请填写 11 位手机号',
      trigger: 'blur'
    }
  ],
  unit: [
    { required: true, message: '请填写单位', trigger: 'blur' },
    { min: 2, max: 30, message: '单位为 2–30 个字', trigger: 'blur' }
  ]
}

const timeRange = computed(() =>
  event.value ? formatTimeRange(event.value.startAt, event.value.endAt) : ''
)

function fillForm(item: BookingResult): void {
  form.school = item.school || ''
  form.name = item.name || ''
  form.phone = item.phone || ''
  form.unit = item.unit || ''
}

function goQr(): void {
  router.replace({
    path: '/booking/qr',
    query: {
      eventId,
      ...(visitorToken.value ? { visitorToken: visitorToken.value } : {})
    }
  })
}

async function loadEvent(): Promise<void> {
  if (!eventId) {
    errorText.value = '预约链接缺少场次'
    loading.value = false
    return
  }

  // 已预约且不是“修改资料”，直接展示签到码，避免重复提交
  if (!editing.value && readLocalBooking(eventId)) {
    loading.value = false
    goQr()
    return
  }

  if (!visitorToken.value) {
    redirecting.value = true
    try {
      const result = await fetchWechatOauthUrl(eventId)
      const token = await followVisitorAuthUrl(result.url, router)
      if (token) {
        visitorToken.value = token
        redirecting.value = false
        await loadEvent()
      }
      return
    } catch {
      redirecting.value = false
      errorText.value = '微信授权未完成，请重新打开预约链接'
      loading.value = false
      return
    }
  }

  try {
    event.value = await fetchEvent(eventId)
    const current = await fetchCurrentBooking(eventId, visitorToken.value)
    if (current) {
      existing.value = current
      fillForm(current)
      if (!editing.value) {
        saveLocalBooking(eventId, toLocalBooking(current))
        loading.value = false
        goQr()
        return
      }
    } else if (editing.value) {
      errorText.value = '还没有预约记录，请先填写资料'
    }
  } catch {
    errorText.value = '场次不存在或已下线'
  } finally {
    loading.value = false
  }
}

function toLocalBooking(result: BookingResult) {
  return {
    bookingId: result.bookingId,
    code: result.code,
    eventName: result.eventName,
    school: result.school,
    name: result.name,
    phone: result.phone,
    unit: result.unit,
    startAt: result.startAt,
    createdAt: result.createdAt
  }
}

async function submit(): Promise<void> {
  if (!formRef.value || !event.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const result = await createBooking({
      eventId: event.value.id,
      visitorToken: visitorToken.value,
      school: form.school.trim(),
      name: form.name.trim(),
      phone: form.phone.trim(),
      unit: form.unit.trim()
    })
    saveLocalBooking(event.value.id, toLocalBooking(result))
    goQr()
  } finally {
    submitting.value = false
  }
}

onMounted(loadEvent)
</script>

<template>
  <div class="min-h-full page-bg-color">
    <div
      class="relative overflow-hidden bg-gradient-to-br from-wine to-theme-color px-20 pt-28 pb-40 text-white"
    >
      <div class="h-3 w-40 rounded-full bg-gold" />
      <div class="mt-12 font-12 leading-18 text-gold/70">2026 校友年会</div>
      <div class="mt-8 font-28 font-semibold leading-36">
        {{ event?.name || '校友年会' }}
      </div>
      <div v-if="event" class="mt-12 font-14 leading-22 text-white/60">
        {{ timeRange }}
      </div>
      <div
        v-if="event?.themeText"
        class="mt-4 font-14 leading-22 text-white/60"
      >
        {{ event.themeText }}
      </div>
    </div>

    <div class="px-16 -mt-16">
      <div
        v-if="loading || redirecting"
        class="card-base px-20 py-32 text-center text-meta"
      >
        {{ redirecting ? '正在打开微信授权' : '加载中' }}
      </div>

      <div v-else-if="errorText" class="card-base px-20 py-40 text-center">
        <div class="font-16 leading-24 text-ink">{{ errorText }}</div>
      </div>

      <div v-else class="card-base px-20 py-24">
        <div v-if="event?.status === 'ENDED'" class="py-16 text-center">
          <div class="font-20 font-semibold text-ink">活动已结束</div>
        </div>
        <div v-else-if="!event?.bookingEnabled" class="py-16 text-center">
          <div class="font-20 font-semibold text-ink">预约已关闭</div>
        </div>
        <el-form
          v-else
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          size="large"
          @submit.prevent
        >
          <div class="font-20 font-semibold leading-28 text-ink">
            {{ existing ? '修改预约资料' : '填写信息' }}
          </div>
          <div v-if="existing" class="mt-4 font-12 leading-18 text-muted">
            签到前可以修改，签到后资料将锁定
          </div>

          <el-form-item class="mt-16" label="学校" prop="school">
            <el-input
              v-model="form.school"
              maxlength="30"
              placeholder="请输入学校名称"
            />
          </el-form-item>
          <el-form-item label="姓名" prop="name">
            <el-input
              v-model="form.name"
              maxlength="30"
              placeholder="请输入姓名"
            />
          </el-form-item>
          <el-form-item label="手机号" prop="phone">
            <el-input
              v-model="form.phone"
              maxlength="11"
              inputmode="tel"
              placeholder="请输入 11 位手机号"
            />
          </el-form-item>
          <el-form-item label="单位" prop="unit">
            <el-input
              v-model="form.unit"
              maxlength="30"
              placeholder="请输入工作单位"
            />
          </el-form-item>

          <el-button
            class="mt-8 w-full"
            type="primary"
            size="large"
            round
            :loading="submitting"
            @click="submit"
          >
            {{ existing ? '保存修改' : '提交预约' }}
          </el-button>
          <el-button
            v-if="existing"
            class="mt-12 w-full"
            size="large"
            round
            @click="goQr"
          >
            查看签到码
          </el-button>
        </el-form>
      </div>
    </div>

    <div class="px-20 py-24 text-center font-12 leading-18 text-muted">
      预约成功后凭二维码入场
    </div>
  </div>
</template>
