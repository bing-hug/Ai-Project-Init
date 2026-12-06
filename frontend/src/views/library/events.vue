<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { downloadBookingQr, downloadPhotoQr, fetchEvents } from '@/api/annual'
import type { EventItem } from '@/types/annual'
import { copyText } from '@/utils/clipboard'
import { formatTimeRange } from '@/utils/datetime'
import AdminShell from './components/AdminShell.vue'
import EventFormDialog from './components/EventFormDialog.vue'

const events = ref<EventItem[]>([])
const loading = ref(true)
const dialogOpen = ref(false)
const editing = ref<EventItem | null>(null)

const linkDialog = reactive({ open: false, title: '', desc: '', url: '' })

const statusMap: Record<
  string,
  { text: string; type: 'primary' | 'info' | 'success' }
> = {
  NOT_STARTED: { text: '未开始', type: 'info' },
  RUNNING: { text: '进行中', type: 'primary' },
  ENDED: { text: '已结束', type: 'success' }
}

function badge(status: string): {
  text: string
  type: 'primary' | 'info' | 'success'
} {
  return statusMap[status] || { text: status, type: 'info' }
}

async function load(): Promise<void> {
  loading.value = true
  try {
    events.value = await fetchEvents()
  } finally {
    loading.value = false
  }
}

function openCreate(): void {
  editing.value = null
  dialogOpen.value = true
}

function openEdit(row: EventItem): void {
  editing.value = row
  dialogOpen.value = true
}

function openLink(row: EventItem): void {
  linkDialog.open = true
  linkDialog.title = '核销链接'
  linkDialog.desc = '工作人员在手机上打开，扫码核销来宾的二维码'
  linkDialog.url = row.checkinUrl
}

async function copyLink(): Promise<void> {
  const ok = await copyText(linkDialog.url)
  if (ok) {
    ElMessage.success('链接已复制')
  } else {
    ElMessage.error('复制失败，请长按输入框手动复制')
  }
}

async function downloadQr(row: EventItem): Promise<void> {
  try {
    await downloadBookingQr(row.id, row.name)
    ElMessage.success('预约二维码已下载')
  } catch {
    ElMessage.error('下载失败')
  }
}

async function downloadPhotoQrCode(row: EventItem): Promise<void> {
  try {
    await downloadPhotoQr(row.id, row.name)
    ElMessage.success('拍照二维码已下载')
  } catch {
    ElMessage.error('下载失败')
  }
}

onMounted(load)
</script>

<template>
  <AdminShell>
    <div class="flex items-end justify-between">
      <div>
        <div class="page-kicker">EVENTS</div>
        <div class="mt-4 font-28 font-semibold leading-36 text-ink">
          场次管理
        </div>
        <div class="mt-4 font-14 leading-22 text-muted">
          建场次、下预约码、分发核销与拍照入口
        </div>
      </div>
      <el-button type="primary" @click="openCreate">新建场次</el-button>
    </div>

    <div class="mt-24 card-base overflow-hidden">
      <el-table
        v-loading="loading"
        :data="events"
        size="large"
        class="admin-table"
      >
        <el-table-column label="场次" min-width="260">
          <template v-slot:default="{ row }">
            <div class="font-16 font-semibold text-ink">{{ row.name }}</div>
            <div class="font-12 leading-18 text-muted">
              {{ formatTimeRange(row.startAt, row.endAt) }}
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template v-slot:default="{ row }">
            <el-tag :type="badge(row.status).type" effect="light" round>{{
              badge(row.status).text
            }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="预约" width="100" align="right">
          <template v-slot:default="{ row }">
            <span class="font-16 font-semibold tabular-nums text-ink">{{
              row.total || 0
            }}</span>
          </template>
        </el-table-column>
        <el-table-column label="已签到" width="100" align="right">
          <template v-slot:default="{ row }">
            <span class="font-16 font-semibold tabular-nums text-theme-color">{{
              row.signed || 0
            }}</span>
          </template>
        </el-table-column>
        <el-table-column label="开放预约" width="100" align="center">
          <template v-slot:default="{ row }">
            <el-switch :model-value="row.bookingEnabled" disabled />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="420" align="right">
          <template v-slot:default="{ row }">
            <div class="flex items-center justify-end gap-4 whitespace-nowrap">
              <el-button text @click="openEdit(row)">编辑</el-button>
              <el-button text @click="downloadQr(row)">预约二维码</el-button>
              <el-button text @click="downloadPhotoQrCode(row)"
                >拍照二维码</el-button
              >
              <el-button text @click="openLink(row)">核销链接</el-button>
            </div>
          </template>
        </el-table-column>
        <template #empty>
          <div class="py-32 text-meta">暂无场次</div>
        </template>
      </el-table>
    </div>

    <EventFormDialog v-model="dialogOpen" :event="editing" @saved="load" />

    <el-dialog v-model="linkDialog.open" :title="linkDialog.title" width="560">
      <div class="font-14 leading-22 text-muted">{{ linkDialog.desc }}</div>
      <el-input :model-value="linkDialog.url" readonly class="mt-16">
        <template #prefix>
          <span class="i-tabler-link text-theme-color" />
        </template>
      </el-input>
      <template #footer>
        <el-button @click="linkDialog.open = false">关闭</el-button>
        <el-button type="primary" @click="copyLink">复制链接</el-button>
      </template>
    </el-dialog>
  </AdminShell>
</template>
