<script setup lang="ts">
import type { FormInstance, FormRules } from 'element-plus'
import { createBooking, fetchEvent } from '@/api/annual'
import type { EventItem } from '@/types/annual'
import { formatTimeRange } from '@/utils/datetime'
import { readLocalBooking, saveLocalBooking } from '@/hooks/useLocalBooking'

const route = useRoute()
const router = useRouter()
const eventId = String(route.query.eventId || '')

const event = ref<EventItem | null>(null)
const loading = ref(true)
const errorText = ref('')
const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive({ name: '', gradYear: '' })

const rules: FormRules = {
  name: [{ required: true, message: '请填写姓名', trigger: 'blur' }],
  gradYear: [{ required: true, message: '请填写届别', trigger: 'blur' }]
}

const timeRange = computed(() =>
  event.value ? formatTimeRange(event.value.startAt, event.value.endAt) : ''
)

async function loadEvent(): Promise<void> {
  if (!eventId) {
    errorText.value = '预约链接缺少场次'
    loading.value = false
    return
  }
  if (readLocalBooking(eventId)) {
    router.replace({ path: '/booking/qr', query: { eventId } })
    return
  }
  try {
    event.value = await fetchEvent(eventId)
  } catch {
    errorText.value = '场次不存在或已下线'
  } finally {
    loading.value = false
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
      name: form.name.trim(),
      gradYear: form.gradYear.trim()
    })
    saveLocalBooking(event.value.id, {
      bookingId: result.bookingId,
      code: result.code,
      name: result.name,
      gradYear: result.gradYear,
      eventName: result.eventName,
      startAt: result.startAt,
      createdAt: result.createdAt
    })
    router.replace({ path: '/booking/qr', query: { eventId: event.value.id } })
  } finally {
    submitting.value = false
  }
}

onMounted(loadEvent)
</script>

<template>
  <div class="min-h-full page-bg-color">
    <div class="bg-theme-color px-20 pt-28 pb-40 text-white">
      <div class="font-12 leading-18 opacity-80">2026 校友年会</div>
      <div class="mt-8 font-28 font-semibold leading-36">{{ event?.name || '校友年会' }}</div>
      <div v-if="event" class="mt-12 font-14 leading-22 opacity-90">{{ timeRange }}</div>
      <div v-if="event?.themeText" class="mt-4 font-14 leading-22 opacity-80">
        {{ event.themeText }}
      </div>
    </div>

    <div class="px-16 -mt-16">
      <div v-if="loading" class="card-base px-20 py-32 text-center text-meta">加载中</div>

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
          <div class="font-20 font-semibold leading-28 text-ink">填写信息</div>
          <el-form-item class="mt-16" label="姓名" prop="name">
            <el-input v-model="form.name" maxlength="20" placeholder="请输入姓名" />
          </el-form-item>
          <el-form-item label="届别" prop="gradYear">
            <el-input v-model="form.gradYear" maxlength="20" placeholder="如 2015 届" />
          </el-form-item>
          <el-button
            class="mt-8 w-full"
            type="primary"
            size="large"
            round
            :loading="submitting"
            @click="submit"
          >
            提交预约
          </el-button>
        </el-form>
      </div>
    </div>

    <div class="px-20 py-24 text-center font-12 leading-18 text-muted">
      预约成功后凭二维码入场
    </div>
  </div>
</template>
