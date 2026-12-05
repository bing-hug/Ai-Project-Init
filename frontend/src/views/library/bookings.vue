<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  downloadBookingList,
  fetchBookings,
  fetchEvents,
  removeBooking
} from '@/api/annual'
import type { BookingItem, BookingPage, EventItem } from '@/types/annual'
import AdminShell from './components/AdminShell.vue'
import EventPicker from './components/EventPicker.vue'
import BookingDetailDrawer from './components/BookingDetailDrawer.vue'
import BookingTable from './components/BookingTable.vue'

const route = useRoute()
const router = useRouter()
const events = ref<EventItem[]>([])
const eventId = ref(String(route.query.eventId || ''))
const keyword = ref('')
const signed = ref('ALL')
const page = ref(1)
const size = ref(20)
const data = ref<BookingPage | null>(null)
const loading = ref(false)
const detail = ref<BookingItem | null>(null)
const drawerOpen = ref(false)

async function load(): Promise<void> {
  if (!eventId.value) {
    return
  }
  loading.value = true
  try {
    data.value = await fetchBookings({
      eventId: eventId.value,
      keyword: keyword.value.trim() || undefined,
      signed: signed.value === 'ALL' ? undefined : signed.value,
      page: page.value,
      size: size.value
    })
  } finally {
    loading.value = false
  }
}

async function loadEvents(): Promise<void> {
  events.value = await fetchEvents()
  if (!eventId.value) {
    eventId.value = events.value[0]?.id || ''
  }
  await load()
}

function search(): void {
  page.value = 1
  void load()
}

function openDetail(row: BookingItem): void {
  detail.value = row
  drawerOpen.value = true
}

async function remove(row: BookingItem): Promise<void> {
  try {
    await ElMessageBox.confirm(
      '删除后该预约的签到二维码同时失效',
      '删除预约 ' + row.name,
      {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
  } catch {
    return
  }
  await removeBooking(row.id)
  ElMessage.success('已删除')
  await load()
}

async function exportList(): Promise<void> {
  const current = events.value.find((item) => item.id === eventId.value)
  if (!current) {
    return
  }
  try {
    await downloadBookingList(current.id, current.name)
  } catch {
    ElMessage.error('导出失败')
  }
}

watch(eventId, (value) => {
  if (!value) {
    return
  }
  router.replace({ path: '/admin/bookings', query: { eventId: value } })
  page.value = 1
  void load()
})

watch([signed], () => {
  page.value = 1
  void load()
})

onMounted(loadEvents)
</script>

<template>
  <AdminShell>
    <div class="flex items-end justify-between">
      <div>
        <div class="page-kicker">GUESTS</div>
        <div class="mt-4 font-28 font-semibold leading-36 text-ink">
          预约名单
        </div>
        <div class="mt-4 font-14 leading-22 text-muted">
          搜索、核对签到状态、导出给签到台
        </div>
      </div>
      <div class="flex items-center gap-12">
        <EventPicker v-model="eventId" :events="events" />
        <el-button @click="exportList">导出名单</el-button>
      </div>
    </div>

    <div class="mt-16 flex items-center justify-between">
      <div class="flex items-center gap-12">
        <el-input
          v-model="keyword"
          class="w-260"
          placeholder="搜索学校 / 姓名 / 手机号 / 单位"
          clearable
          @keyup.enter="search"
          @clear="search"
        />
        <el-radio-group v-model="signed" class="admin-seg" @change="search">
          <el-radio-button value="ALL">全部</el-radio-button>
          <el-radio-button value="SIGNED">已签到</el-radio-button>
          <el-radio-button value="UNSIGNED">未签到</el-radio-button>
        </el-radio-group>
      </div>
      <div class="flex gap-24 font-14 tabular-nums text-muted">
        <span>预约 {{ data?.total || 0 }}</span>
        <span>已签到 {{ data?.signed || 0 }}</span>
        <span>未签到 {{ data?.unsigned || 0 }}</span>
      </div>
    </div>

    <div class="mt-16 card-base overflow-hidden pl-12 pr-12 pt-4">
      <BookingTable
        :list="data?.list || []"
        :loading="loading"
        @detail="openDetail"
        @remove="remove"
      />

      <div class="flex justify-end py-12">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :total="data?.count || 0"
          :page-sizes="[20, 50, 100]"
          layout="total, sizes, prev, pager, next"
          @current-change="load"
          @size-change="search"
        />
      </div>
    </div>

    <BookingDetailDrawer
      :open="drawerOpen"
      :detail="detail"
      @update:open="drawerOpen = $event"
    />
  </AdminShell>
</template>
