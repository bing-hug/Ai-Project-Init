import { ElMessage } from 'element-plus'
import type { PosterItem } from '@/types/annual'
import { copyText } from '@/utils/clipboard'

/** 海报 AI 入参弹窗：打开、复制提示词 / JSON、下载原图 */
export function usePosterAiDialog() {
  const aiDialog = ref(false)
  const activeAi = ref<PosterItem | null>(null)

  function openAi(item: PosterItem): void {
    activeAi.value = item
    aiDialog.value = true
  }

  async function copyTextOrToast(text: string, okText: string): Promise<void> {
    if (await copyText(text)) {
      ElMessage.success(okText)
    } else {
      ElMessage.error('复制失败，请手动选中复制')
    }
  }

  function copyPrompt(): void {
    void copyTextOrToast(activeAi.value?.aiInput?.prompt || '', '提示词已复制')
  }

  function copyJson(): void {
    const input = activeAi.value?.aiInput
    if (!input) {
      return
    }
    const json = JSON.stringify(
      {
        prompt: input.prompt,
        outfit: { name: input.outfit, image: input.outfitImage },
        background: { name: input.background, image: input.backgroundImage }
      },
      null,
      2
    )
    void copyTextOrToast(json, 'JSON 已复制')
  }

  async function downloadSource(): Promise<void> {
    const item = activeAi.value
    const url = item?.photoUrl
    if (!item || !url) {
      return
    }
    try {
      const response = await fetch(url)
      if (!response.ok) {
        throw new Error('下载失败')
      }
      const blob = await response.blob()
      const objectUrl = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = objectUrl
      link.download = '原图-' + item.id + '.jpg'
      link.click()
      setTimeout(() => URL.revokeObjectURL(objectUrl), 1000)
      ElMessage.success('原图已下载')
    } catch {
      ElMessage.error('下载失败，请右键图片另存')
    }
  }

  return {
    aiDialog,
    activeAi,
    openAi,
    copyPrompt,
    copyJson,
    downloadSource
  }
}
