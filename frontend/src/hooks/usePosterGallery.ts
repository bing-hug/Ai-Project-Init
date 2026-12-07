import { ElMessage } from 'element-plus'
import { claimPoster, fetchGallery, fetchWechatOauthUrl } from '@/api/annual'
import type { GalleryItem } from '@/types/annual'
import { followVisitorAuthUrl } from '@/utils/visitorAuth'

type GalleryTab = 'mine' | 'all'

const PAGE_SIZE = 20

export function usePosterGallery() {
  const route = useRoute()
  const router = useRouter()
  const eventId = String(route.query.eventId || '')
  const visitorToken = ref(String(route.query.visitorToken || ''))
  const tab = ref<GalleryTab>(route.query.tab === 'mine' ? 'mine' : 'all')
  const posterId = String(route.query.posterId || '')
  const claim = String(route.query.claim || '')

  const eventName = ref('')
  const list = ref<GalleryItem[]>([])
  const page = ref(1)
  const hasMore = ref(false)
  const loading = ref(true)
  const loadingMore = ref(false)
  const redirecting = ref(false)
  const error = ref('')

  let claimDone = false
  let requestSeq = 0

  function isUnauthorized(reason: unknown): boolean {
    const status = (reason as { response?: { status?: number } })?.response
      ?.status
    return status === 401
  }

  async function redirectToWechat(): Promise<void> {
    redirecting.value = true
    loading.value = false
    try {
      const result = await fetchWechatOauthUrl(eventId, 'gallery', {
        tab: tab.value,
        ...(posterId ? { posterId } : {}),
        ...(claim ? { claim } : {})
      })
      const token = await followVisitorAuthUrl(result.url, router)
      if (token) {
        visitorToken.value = token
        redirecting.value = false
        if (claim && !claimDone) {
          claimDone = true
          await claimIfNeeded()
          if (redirecting.value) {
            return
          }
        }
        await loadPage(true)
      }
    } catch {
      redirecting.value = false
      error.value = '微信授权未完成，请重新打开海报列表'
    }
  }

  function removeClaimQuery(): void {
    const query: Record<string, string> = { eventId, tab: tab.value }
    if (visitorToken.value) {
      query.visitorToken = visitorToken.value
    }
    void router.replace({ path: '/gallery', query })
  }

  async function claimIfNeeded(): Promise<void> {
    try {
      await claimPoster({
        posterId,
        claim,
        visitorToken: visitorToken.value
      })
      ElMessage.success('海报已加入「个人」')
    } catch (reason) {
      if (isUnauthorized(reason)) {
        await redirectToWechat()
        return
      }
      ElMessage.warning('认领失败，可在「全部」里查看这张海报')
    }
    removeClaimQuery()
  }

  async function loadPage(reset: boolean): Promise<void> {
    const seq = ++requestSeq
    if (reset) {
      loading.value = true
      page.value = 1
      hasMore.value = true
    } else {
      loadingMore.value = true
    }
    error.value = ''
    try {
      const result = await fetchGallery({
        eventId,
        scope: tab.value,
        page: page.value,
        size: PAGE_SIZE,
        ...(visitorToken.value ? { visitorToken: visitorToken.value } : {})
      })
      if (seq !== requestSeq) {
        return
      }
      eventName.value = result.eventName
      list.value = reset ? result.list : [...list.value, ...result.list]
      hasMore.value = result.hasMore
      page.value += 1
    } catch (reason) {
      if (seq !== requestSeq) {
        return
      }
      if (isUnauthorized(reason) && tab.value === 'mine') {
        await redirectToWechat()
        return
      }
      error.value = '海报加载失败，请稍后重试'
      hasMore.value = false
    } finally {
      if (seq === requestSeq) {
        loading.value = false
        loadingMore.value = false
      }
    }
  }

  async function init(): Promise<void> {
    if (!eventId) {
      loading.value = false
      error.value = '链接缺少场次参数，请重新扫码'
      return
    }
    if (!visitorToken.value && (tab.value === 'mine' || claim)) {
      await redirectToWechat()
      return
    }
    if (claim && visitorToken.value && !claimDone) {
      claimDone = true
      await claimIfNeeded()
      if (redirecting.value) {
        return
      }
    }
    await loadPage(true)
  }

  async function switchTab(next: GalleryTab): Promise<void> {
    if (next === tab.value) {
      return
    }
    tab.value = next
    if (next === 'mine' && !visitorToken.value) {
      await redirectToWechat()
      return
    }
    list.value = []
    error.value = ''
    loading.value = true
    const query: Record<string, string> = { eventId, tab: next }
    if (visitorToken.value) {
      query.visitorToken = visitorToken.value
    }
    await router.replace({ path: '/gallery', query })
    await loadPage(true)
  }

  function onScroll(event: Event): void {
    const el = event.target as HTMLElement
    const nearBottom = el.scrollHeight - el.scrollTop - el.clientHeight < 240
    if (nearBottom && hasMore.value && !loading.value && !loadingMore.value) {
      void loadPage(false)
    }
  }

  async function retry(): Promise<void> {
    error.value = ''
    await loadPage(true)
  }

  function goPhoto(): void {
    const query: Record<string, string> = { eventId, mode: 'mobile' }
    if (visitorToken.value) {
      query.visitorToken = visitorToken.value
    }
    void router.push({ path: '/kiosk/photo', query })
  }

  onMounted(init)

  return {
    eventName,
    tab,
    list,
    loading,
    loadingMore,
    hasMore,
    error,
    redirecting,
    switchTab,
    onScroll,
    retry,
    goPhoto
  }
}
