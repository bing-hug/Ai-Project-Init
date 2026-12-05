<script setup lang="ts">
import { fetchBookings, fetchEvents, fetchPosters } from '@/api/annual'
import type { BookingItem, EventItem } from '@/types/annual'
import { formatDateTime } from '@/utils/datetime'
import AdminShell from './components/AdminShell.vue'
import StatCard from './components/StatCard.vue'
import EventPicker from './components/EventPicker.vue'
import OverviewHero from './components/OverviewHero.vue'

const events = ref<EventItem[]>([])
const eventId = ref('')
const posterCount = ref(0)
const recent = ref<BookingItem[]>([])
const loading = ref(true)

const current = computed(
  () => events.value.find((item) => item.id === eventId.value) || null
)
const statusText = computed(() => {
  if (!current.value) {
    return ''
  }
  return { NOT_STARTED: '未开始', RUNNING: '进行中', ENDED: '已结束' }[
    current.value.status
  ]
})
const signedRate = computed(() => {
  const total = current.value?.total || 0
  if (!total) {
    return 0
  }
  return Math.round(((current.value?.signed || 0) / total) * 100)
})

async function loadDetail(): Promise<void> {
  if (!eventId.value) {
    return
  }
  const [posterList, bookingPage] = await Promise.all([
    fetchPosters(eventId.value),
    fetchBookings({
      eventId: eventId.value,
      signed: 'SIGNED',
      page: 1,
      size: 6
    })
  ])
  posterCount.value = posterList.length
  recent.value = bookingPage.list
}

async function load(): Promise<void> {
  loading.value = true
  try {
    events.value = await fetchEvents()
    const running = events.value.find((item) => item.status === 'RUNNING')
    eventId.value = running?.id || events.value[0]?.id || ''
    await loadDetail()
  } finally {
    loading.value = false
  }
}

watch(eventId, loadDetail)
onMounted(load)
</script>

<template>
  <AdminShell>
    <div class="flex items-end justify-between">
      <div>
        <div class="page-kicker">OVERVIEW</div>
        <div class="mt-4 font-28 font-semibold leading-36 text-ink">
          年会现场
        </div>
      </div>
      <div class="flex items-center gap-12">
        <EventPicker v-model="eventId" :events="events" />
        <el-tag
          v-if="statusText"
          :type="current?.status === 'RUNNING' ? 'primary' : 'info'"
          effect="light"
          round
        >
          {{ statusText }}
        </el-tag>
      </div>
    </div>

    <div v-if="loading" class="mt-24 text-meta">加载中</div>

    <template v-else-if="current">
      <OverviewHero
        :current="current"
        :status-text="statusText"
        :signed-rate="signedRate"
      />

      <div class="mt-16 grid grid-cols-4 gap-16">
        <StatCard
          label="预约数"
          :value="current.total || 0"
          icon="i-tabler-ticket"
          hint="已报名来宾"
        />
        <StatCard
          label="已核销"
          :value="current.signed || 0"
          tone="theme"
          icon="i-tabler-circle-check"
          hint="完成签到"
        />
        <StatCard
          label="未核销"
          :value="current.unsigned || 0"
          icon="i-tabler-clock-hour-4"
          hint="待入场"
        />
        <StatCard
          label="海报数"
          :value="posterCount"
          icon="i-tabler-photo"
          hint="打卡成品"
        />
      </div>

      <div class="mt-16 card-base overflow-hidden">
        <div class="flex items-center justify-between px-24 pb-4 pt-20">
          <div>
            <div class="font-12 tracking-1 text-muted">RECENT</div>
            <div class="mt-4 font-16 font-semibold text-ink">最近签到</div>
          </div>
          <div class="flex gap-8">
            <el-button
              text
              @click="$router.push('/admin/bookings?eventId=' + current.id)"
            >
              全部名单
            </el-button>
            <el-button
              text
              @click="$router.push('/admin/posters?eventId=' + current.id)"
            >
              查看海报
            </el-button>
          </div>
        </div>
        <el-table :data="recent" class="admin-table px-12 pb-8" size="large">
          <el-table-column prop="school" label="学校" min-width="200" show-overflow-tooltip />
          <el-table-column prop="name" label="姓名" min-width="120" />
          <el-table-column prop="unit" label="单位" min-width="200" show-overflow-tooltip />
          <el-table-column label="签到时间" min-width="220">
            <template v-slot:default="{ row }">
              <span class="tabular-nums">{{
                formatDateTime(row.signedAt)
              }}</span>
            </template>
          </el-table-column>
          <template #empty>
            <div class="py-16 text-meta">暂无签到</div>
          </template>
        </el-table>
      </div>
    </template>

    <div v-else class="mt-24 card-base px-24 py-40 text-center text-meta">
      还没有场次，先去场次管理新建一场
    </div>
  </AdminShell>
</template>
