<script setup lang="ts">
import type { ScanResult } from '@/types/annual'
import { formatDateTime } from '@/utils/datetime'

type ResultVariant = 'classic' | 'impact' | 'card' | 'seal'

const props = withDefaults(
  defineProps<{
    result: ScanResult
    variant?: ResultVariant
  }>(),
  { variant: 'classic' }
)

const success = computed(() => props.result.status === 'SIGNED' || props.result.status === 'ALREADY_SIGNED')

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
  [props.result.name, props.result.gradYear].filter(Boolean).join(' · ')
)

const meta = computed(() => {
  const item = props.result
  if (item.status === 'SIGNED') {
    return item.signedAt ? '签到时间 ' + formatDateTime(item.signedAt) : ''
  }
  if (item.status === 'ALREADY_SIGNED') {
    return item.signedAt ? '首次签到 ' + formatDateTime(item.signedAt) : '该来宾已经完成签到'
  }
  if (item.status === 'WRONG_EVENT') {
    return item.eventName ? '该二维码属于「' + item.eventName + '」' : '请使用本场签到二维码'
  }
  if (item.status === 'NOT_STARTED') {
    return [item.eventName, item.startAt ? formatDateTime(item.startAt) + ' 开始' : '']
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

const kicker = computed(() =>
  success.value ? 'CHECK-IN COMPLETE' : 'CHECK-IN FAILED'
)

defineEmits<{ (event: 'resume'): void }>()
</script>

<template>
  <div
    v-if="variant === 'classic'"
    class="fixed inset-0 z-50 flex-col-center px-24 text-white"
    :class="success ? 'bg-success' : 'bg-danger'"
  >
    <div class="font-48 font-semibold leading-56 text-center">{{ title }}</div>
    <div v-if="person || meta" class="mt-16 font-16 leading-24 text-center opacity-90">
      {{ person || meta }}
    </div>
    <button
      class="mt-40 rounded-full bg-white px-40 py-12 font-16 font-semibold"
      :class="success ? 'text-success' : 'text-danger'"
      @click="$emit('resume')"
    >
      继续扫
    </button>
  </div>

  <div
    v-else
    class="result-shell"
    :class="[`result-${variant}`, success ? 'is-success' : 'is-danger']"
  >
    <template v-if="variant === 'impact'">
      <div class="impact-orbit orbit-one" />
      <div class="impact-orbit orbit-two" />
      <div class="impact-orbit orbit-three" />

      <div class="impact-body">
        <div class="impact-kicker">{{ kicker }}</div>
        <div class="impact-mark">
          <span class="impact-mark-ring" />
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
            <path v-if="success" d="M5 12.5 10 17.5 19 7.5" />
            <path v-else d="M7 7l10 10M17 7 7 17" />
          </svg>
        </div>
        <h1 :class="{ 'is-long': title.length > 4 }">{{ title }}</h1>
        <div v-if="person" class="impact-person">{{ person }}</div>
        <div v-if="meta" class="impact-meta">{{ meta }}</div>
      </div>

      <button class="result-action impact-action" @click="$emit('resume')">
        <span>继续扫码</span>
        <span class="action-arrow">→</span>
      </button>
    </template>

    <template v-else-if="variant === 'card'">
      <div class="card-aura" />
      <div class="card-grid" />

      <div class="card-panel">
        <div class="card-mark">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round">
            <path v-if="success" d="M5 12.5 10 17.5 19 7.5" />
            <path v-else d="M7 7l10 10M17 7 7 17" />
          </svg>
        </div>
        <div class="card-kicker">
          <span>{{ result.eventName || '签到核销' }}</span>
          <span>{{ kicker }}</span>
        </div>
        <h1>{{ title }}</h1>
        <div v-if="person" class="card-person">{{ person }}</div>
        <div v-if="meta" class="card-meta">{{ meta }}</div>

        <button class="result-action card-action" @click="$emit('resume')">
          继续扫码
        </button>
      </div>

      <div class="card-foot">SCAN AGAIN TO CHECK IN</div>
    </template>

    <template v-else>
      <div class="seal-top-line" />
      <div class="seal-watermark">{{ result.eventName?.match(/\d{4}/)?.[0] || 'CHECK-IN' }}</div>
      <div class="seal-head">
        <div class="seal-emblem">
          <span class="seal-emblem-ring" />
          <span class="seal-emblem-inner">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path v-if="success" d="M5 12.5 10 17.5 19 7.5" />
              <path v-else d="M7 7l10 10M17 7 7 17" />
            </svg>
          </span>
        </div>
        <div class="seal-copy">
          <div class="seal-kicker">ANNUAL CHECK-IN</div>
          <h1>{{ title }}</h1>
          <div v-if="person" class="seal-person">{{ person }}</div>
        </div>
      </div>

      <div class="seal-body">
        <div class="seal-row">
          <span>场次</span>
          <strong>{{ result.eventName || '—' }}</strong>
        </div>
        <div class="seal-row">
          <span>状态</span>
          <strong>{{ success ? '已核销' : '未通过' }}</strong>
        </div>
        <div v-if="meta" class="seal-note">{{ meta }}</div>
      </div>

      <button class="result-action seal-action" @click="$emit('resume')">
        继续扫码
      </button>
    </template>
  </div>
</template>

<style scoped>
.result-shell {
  --tone: #05b169;
  --tone-deep: #063d2b;
  --tone-soft: rgba(5, 177, 105, 0.18);
  --tone-line: rgba(5, 177, 105, 0.32);
  --gold: #e4b363;
  position: fixed;
  inset: 0;
  z-index: 50;
  overflow: hidden;
  color: #fff;
  background: #06110d;
  font-family: system-ui, -apple-system, 'PingFang SC', 'Microsoft YaHei', sans-serif;
}

.result-shell.is-danger {
  --tone: #cf202f;
  --tone-deep: #3d0910;
  --tone-soft: rgba(207, 32, 47, 0.18);
  --tone-line: rgba(207, 32, 47, 0.34);
}

.result-shell h1 {
  margin: 0;
  font-weight: 700;
  letter-spacing: -1.5PX;
}

.result-action {
  border: 0;
  font-family: inherit;
  cursor: pointer;
}

.action-arrow {
  font-size: 22PX;
  line-height: 0.8;
}

/* 版本 A：冲击力 */
.result-impact {
  background:
    radial-gradient(90% 62% at 50% 0%, var(--tone-soft), transparent 72%),
    linear-gradient(180deg, var(--tone-deep) 0%, #05100c 68%, #030806 100%);
}

.impact-orbit {
  position: absolute;
  top: 50%;
  left: 50%;
  border: 1PX solid var(--tone-line);
  border-radius: 50%;
  transform: translate(-50%, -50%);
}

.orbit-one {
  width: 76vw;
  height: 76vw;
  opacity: 0.18;
}

.orbit-two {
  width: 108vw;
  height: 108vw;
  opacity: 0.1;
}

.orbit-three {
  width: 142vw;
  height: 142vw;
  opacity: 0.06;
}

.impact-body {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  padding: 52PX 28PX 150PX;
  text-align: center;
}

.impact-kicker {
  margin-bottom: 28PX;
  color: var(--tone);
  font-size: 11PX;
  font-weight: 700;
  letter-spacing: 3PX;
}

.impact-mark {
  position: relative;
  display: grid;
  width: 104PX;
  height: 104PX;
  place-items: center;
  border: 1PX solid var(--tone-line);
  border-radius: 50%;
  color: var(--tone);
  background: var(--tone-soft);
}

.impact-mark svg {
  width: 52PX;
  height: 52PX;
}

.impact-mark-ring {
  position: absolute;
  inset: -10PX;
  border: 1PX solid var(--tone-line);
  border-radius: 50%;
  opacity: 0.45;
}

.impact-body h1 {
  margin-top: 30PX;
  font-size: clamp(50PX, 12vw, 64PX);
  line-height: 1.02;
}

.impact-body h1.is-long {
  font-size: 45PX;
}

.impact-person {
  margin-top: 24PX;
  font-size: 19PX;
  font-weight: 650;
  letter-spacing: 0.5PX;
}

.impact-meta {
  max-width: 300PX;
  margin-top: 10PX;
  color: rgba(255, 255, 255, 0.58);
  font-size: 13PX;
  line-height: 1.7;
}

.impact-action {
  position: absolute;
  right: 28PX;
  bottom: 44PX;
  left: 28PX;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16PX;
  padding: 19PX 24PX;
  border-radius: 16PX;
  color: #06110d;
  background: var(--tone);
  box-shadow: 0 20PX 44PX -22PX var(--tone);
  font-size: 16PX;
  font-weight: 700;
}

/* 版本 B：卡片式 */
.result-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 28PX;
  background:
    radial-gradient(80% 54% at 50% 10%, var(--tone-soft), transparent 68%),
    linear-gradient(160deg, #091713 0%, #040b08 100%);
}

.card-aura {
  position: absolute;
  top: 22%;
  width: 78vw;
  height: 78vw;
  border-radius: 50%;
  background: var(--tone);
  opacity: 0.1;
  filter: blur(72PX);
}

.card-grid {
  position: absolute;
  inset: 0;
  opacity: 0.24;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.04) 1PX, transparent 1PX),
    linear-gradient(90deg, rgba(255, 255, 255, 0.04) 1PX, transparent 1PX);
  background-size: 44PX 44PX;
  mask-image: linear-gradient(to bottom, black, transparent 74%);
}

.card-panel {
  position: relative;
  z-index: 1;
  width: min(100%, 348PX);
  padding: 34PX 27PX 26PX;
  border: 1PX solid rgba(255, 255, 255, 0.14);
  border-radius: 30PX;
  background: rgba(255, 255, 255, 0.075);
  box-shadow:
    0 34PX 70PX -38PX rgba(0, 0, 0, 0.96),
    0 0 0 1PX rgba(255, 255, 255, 0.035) inset;
  backdrop-filter: blur(24PX);
  text-align: center;
}

.card-mark {
  display: grid;
  width: 66PX;
  height: 66PX;
  margin: 0 auto;
  place-items: center;
  border: 1PX solid var(--tone-line);
  border-radius: 20PX;
  color: var(--tone);
  background: var(--tone-soft);
}

.card-mark svg {
  width: 34PX;
  height: 34PX;
}

.card-kicker {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8PX;
  margin-top: 22PX;
  color: rgba(255, 255, 255, 0.46);
  font-size: 9PX;
  font-weight: 650;
  letter-spacing: 1.4PX;
  text-transform: uppercase;
}

.card-kicker span + span::before {
  margin-right: 8PX;
  color: var(--tone);
  content: '•';
}

.card-panel h1 {
  margin-top: 12PX;
  font-size: 42PX;
  line-height: 1.08;
}

.card-person {
  margin-top: 20PX;
  padding-top: 18PX;
  border-top: 1PX solid rgba(255, 255, 255, 0.1);
  font-size: 18PX;
  font-weight: 650;
}

.card-meta {
  margin-top: 8PX;
  color: rgba(255, 255, 255, 0.54);
  font-size: 12PX;
  line-height: 1.7;
}

.card-action {
  width: 100%;
  margin-top: 26PX;
  padding: 15PX 18PX;
  border-radius: 12PX;
  color: #06110d;
  background: #fff;
  font-size: 14PX;
  font-weight: 700;
}

.card-foot {
  position: absolute;
  bottom: 28PX;
  color: rgba(255, 255, 255, 0.22);
  font-size: 9PX;
  letter-spacing: 2.6PX;
}

/* 版本 C：印章 / 票根 */
.result-seal {
  padding: 42PX 28PX 40PX;
  background:
    linear-gradient(135deg, rgba(228, 179, 99, 0.08), transparent 42%),
    linear-gradient(165deg, var(--tone-deep), #050c09 72%);
}

.seal-top-line {
  position: absolute;
  top: 0;
  right: 0;
  left: 0;
  height: 5PX;
  background: linear-gradient(90deg, transparent, var(--gold), transparent);
  opacity: 0.8;
}

.seal-watermark {
  position: absolute;
  top: 56%;
  left: 50%;
  color: rgba(255, 255, 255, 0.026);
  font-size: 104PX;
  font-weight: 800;
  letter-spacing: 10PX;
  white-space: nowrap;
  pointer-events: none;
  transform: translate(-50%, -50%) rotate(-90deg);
}

.seal-head {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 20PX;
  padding: 28PX 0 30PX;
  border-bottom: 1PX solid rgba(255, 255, 255, 0.14);
}

.seal-emblem {
  position: relative;
  display: grid;
  flex: none;
  width: 92PX;
  height: 92PX;
  place-items: center;
  border: 1PX solid var(--tone-line);
  border-radius: 50%;
  color: var(--tone);
}

.seal-emblem-ring {
  position: absolute;
  inset: 7PX;
  border: 1PX dashed var(--tone-line);
  border-radius: 50%;
  opacity: 0.7;
}

.seal-emblem-inner {
  display: grid;
  width: 58PX;
  height: 58PX;
  place-items: center;
  border-radius: 50%;
  background: var(--tone-soft);
}

.seal-emblem-inner svg {
  width: 30PX;
  height: 30PX;
}

.seal-copy {
  min-width: 0;
}

.seal-kicker {
  color: var(--gold);
  font-size: 9PX;
  font-weight: 700;
  letter-spacing: 2.2PX;
}

.seal-copy h1 {
  margin-top: 8PX;
  font-size: 36PX;
  line-height: 1.05;
}

.seal-person {
  margin-top: 8PX;
  overflow: hidden;
  color: rgba(255, 255, 255, 0.58);
  font-size: 13PX;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.seal-body {
  position: relative;
  z-index: 1;
  padding: 28PX 0 0;
}

.seal-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 18PX;
  padding: 13PX 0;
  border-bottom: 1PX solid rgba(255, 255, 255, 0.08);
}

.seal-row span {
  color: rgba(255, 255, 255, 0.36);
  font-size: 11PX;
  letter-spacing: 1PX;
}

.seal-row strong {
  overflow: hidden;
  font-size: 14PX;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.seal-note {
  margin-top: 22PX;
  color: rgba(255, 255, 255, 0.54);
  font-size: 13PX;
  line-height: 1.8;
}

.seal-action {
  position: absolute;
  right: 28PX;
  bottom: 40PX;
  left: 28PX;
  z-index: 1;
  padding: 18PX 24PX;
  border: 1PX solid rgba(228, 179, 99, 0.38);
  border-radius: 14PX;
  color: var(--gold);
  background: rgba(228, 179, 99, 0.06);
  font-size: 15PX;
  font-weight: 700;
  letter-spacing: 1PX;
}

@media (max-height: 700PX) {
  .impact-body {
    padding-bottom: 120PX;
  }

  .impact-mark {
    width: 88PX;
    height: 88PX;
  }

  .impact-mark svg {
    width: 44PX;
    height: 44PX;
  }

  .impact-body h1 {
    margin-top: 22PX;
    font-size: 46PX;
  }

  .impact-person {
    margin-top: 16PX;
  }

  .seal-head {
    padding: 18PX 0 20PX;
  }

  .seal-body {
    padding-top: 18PX;
  }
}
</style>

