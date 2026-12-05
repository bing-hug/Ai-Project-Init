<script setup lang="ts">
import type { ScanResult } from '@/types/annual'
import { formatDateTime } from '@/utils/datetime'
import './result-base.css'
import ResultImpact from './ResultImpact.vue'
import ResultCard from './ResultCard.vue'
import ResultSeal from './ResultSeal.vue'

type ResultVariant = 'classic' | 'impact' | 'card' | 'seal'

const props = withDefaults(
  defineProps<{
    result: ScanResult
    variant?: ResultVariant
  }>(),
  { variant: 'classic' }
)

const success = computed(
  () =>
    props.result.status === 'SIGNED' || props.result.status === 'ALREADY_SIGNED'
)

const title = computed(() => {
  switch (props.result.status) {
    case 'SIGNED':
      return '签到成功'
    case 'ALREADY_SIGNED':
      return '已签到'
    case 'NOT_FOUND':
      return '查无预约记录'
    case 'NOT_STARTED':
      return '活动未开始'
    case 'ENDED':
      return '活动已结束'
    case 'WRONG_EVENT':
      return '非本场二维码'
    case 'INVALID_CODE':
      return '未知二维码'
    default:
      return '核销链接无效'
  }
})

const person = computed(() =>
  [props.result.name, props.result.school, props.result.unit]
    .filter(Boolean)
    .join(' · ')
)

const meta = computed(() => {
  const item = props.result
  if (item.status === 'SIGNED') {
    return item.signedAt ? '签到时间 ' + formatDateTime(item.signedAt) : ''
  }
  if (item.status === 'ALREADY_SIGNED') {
    return item.signedAt
      ? '首次签到 ' + formatDateTime(item.signedAt)
      : '该来宾已经完成签到'
  }
  if (item.status === 'WRONG_EVENT') {
    return item.eventName
      ? '该二维码属于「' + item.eventName + '」'
      : '请使用本场签到二维码'
  }
  if (item.status === 'NOT_STARTED') {
    return [
      item.eventName,
      item.startAt ? formatDateTime(item.startAt) + ' 开始' : ''
    ]
      .filter(Boolean)
      .join(' · ')
  }
  if (item.status === 'NOT_FOUND') {
    return '请确认来宾已完成报名'
  }
  if (item.status === 'INVALID_CODE') {
    return '请确认扫描的是签到二维码'
  }
  return item.eventName || ''
})

const kicker = computed(() => (success.value ? '核销通过' : '未通过'))

defineEmits<{ (event: 'resume'): void }>()
</script>

<template>
  <div
    v-if="variant === 'classic'"
    class="result-shell flex-col-center px-24"
    :class="success ? 'is-success' : 'is-danger'"
  >
    <div class="result-mark">
      <svg
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="2.2"
        stroke-linecap="round"
        stroke-linejoin="round"
      >
        <path v-if="success" d="M5 12.5 10 17.5 19 7.5" />
        <path v-else d="M7 7l10 10M17 7 7 17" />
      </svg>
    </div>
    <div class="mt-16 font-48 font-semibold leading-56 text-center">
      {{ title }}
    </div>
    <div
      v-if="person || meta"
      class="mt-16 font-16 leading-24 text-center text-white/60"
    >
      {{ person || meta }}
    </div>
    <button
      class="mt-40 rounded-full border px-40 py-12 font-16 font-semibold"
      :class="
        success
          ? 'border-gold/40 bg-card text-theme-color'
          : 'border-danger/50 bg-transparent text-danger'
      "
      @click="$emit('resume')"
    >
      继续扫码
    </button>
  </div>

  <ResultImpact
    v-else-if="variant === 'impact'"
    :result="result"
    :success="success"
    :title="title"
    :person="person"
    :meta="meta"
    :kicker="kicker"
    @resume="$emit('resume')"
  />
  <ResultCard
    v-else-if="variant === 'card'"
    :result="result"
    :success="success"
    :title="title"
    :person="person"
    :meta="meta"
    :kicker="kicker"
    @resume="$emit('resume')"
  />
  <ResultSeal
    v-else
    :result="result"
    :success="success"
    :title="title"
    :person="person"
    :meta="meta"
    @resume="$emit('resume')"
  />
</template>
