<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createGroup,
  fetchEvents,
  fetchPosters,
  removePoster
} from '@/api/annual'
import type { EventItem, PosterItem } from '@/types/annual'
import { usePosterAiDialog } from '@/hooks/usePosterAiDialog'
import AdminShell from './components/AdminShell.vue'
import EventPicker from './components/EventPicker.vue'
import AiInputDialog from './components/AiInputDialog.vue'
import PosterCard from './components/PosterCard.vue'

const route = useRoute()
const router = useRouter()
const events = ref<EventItem[]>([])
const eventId = ref(String(route.query.eventId || ''))
const tab = ref<'POSTER' | 'PHOTO' | 'GROUP'>('POSTER')
const list = ref<PosterItem[]>([])
const loading = ref(false)
const generating = ref(false)
const { aiDialog, activeAi, openAi, copyPrompt, copyJson, downloadSource } =
  usePosterAiDialog()

const currentEventName = computed(
  () => events.value.find((item) => item.id === eventId.value)?.name || '本场'
)

async function load(): Promise<void> {
  if (!eventId.value) {
    return
  }
  loading.value = true
  try {
    const kind = tab.value
    list.value = await fetchPosters(eventId.value, kind)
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

async function remove(row: PosterItem): Promise<void> {
  try {
    await ElMessageBox.confirm('图片删除后不可恢复', '删除这张图', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  await removePoster(row.id)
  ElMessage.success('已删除')
  await load()
}

async function groupCreate(): Promise<void> {
  if (!eventId.value) {
    return
  }
  generating.value = true
  try {
    const result = await createGroup(eventId.value)
    ElMessage.success('已生成，共 ' + result.count + ' 张海报')
    tab.value = 'GROUP'
    await load()
  } finally {
    generating.value = false
  }
}

watch([eventId, tab], () => {
  if (eventId.value) {
    router.replace({
      path: '/admin/posters',
      query: { eventId: eventId.value }
    })
  }
  void load()
})

onMounted(loadEvents)
</script>

<template>
  <AdminShell>
    <div class="flex items-end justify-between">
      <div>
        <div class="page-kicker">GALLERY</div>
        <div class="mt-4 font-28 font-semibold leading-36 text-ink">
          海报管理
        </div>
        <div class="mt-4 font-14 leading-22 text-muted">
          来宾打卡成品、原图与全场大合照
        </div>
      </div>
      <div class="flex items-center gap-12">
        <EventPicker v-model="eventId" :events="events" />
        <el-button type="primary" :loading="generating" @click="groupCreate"
          >生成大合照</el-button
        >
      </div>
    </div>

    <div class="mt-16 flex items-center gap-8">
      <el-radio-group v-model="tab" class="admin-seg">
        <el-radio-button value="POSTER">成品海报</el-radio-button>
        <el-radio-button value="PHOTO">原图</el-radio-button>
        <el-radio-button value="GROUP">大合照</el-radio-button>
      </el-radio-group>
    </div>

    <div class="mt-16">
      <div v-loading="loading" class="min-h-200">
        <div
          v-if="list.length"
          :class="
            tab === 'GROUP'
              ? 'grid grid-cols-2 gap-16'
              : 'grid grid-cols-5 gap-16'
          "
        >
          <PosterCard
            v-for="item in list"
            :key="item.id"
            :item="item"
            :tab="tab"
            @remove="remove"
            @open-ai="openAi"
          />
        </div>
        <div v-else class="card-base px-24 py-40 text-center">
          <div class="font-14 leading-22 text-ink">
            {{ currentEventName }}暂无图片
          </div>
          <div class="mt-6 font-12 leading-18 text-muted">
            海报和原图按场次分开，切换右上角场次查看
          </div>
        </div>
      </div>
    </div>

    <AiInputDialog
      v-model="aiDialog"
      :item="activeAi"
      @copy-prompt="copyPrompt"
      @copy-json="copyJson"
      @download-source="downloadSource"
    />
  </AdminShell>
</template>
