/**
 * 复制文本：优先用异步剪贴板；在 http + 局域网 IP 这类非安全上下文里
 * navigator.clipboard 不可用，退回 textarea + execCommand，保证后台复制链接可用。
 */
export async function copyText(text: string): Promise<boolean> {
  if (!text) {
    return false
  }
  if (window.isSecureContext && navigator.clipboard) {
    try {
      await navigator.clipboard.writeText(text)
      return true
    } catch {
      // 继续走兜底
    }
  }
  const area = document.createElement('textarea')
  area.value = text
  area.setAttribute('readonly', '')
  area.style.position = 'fixed'
  area.style.top = '-1000px'
  area.style.opacity = '0'
  document.body.appendChild(area)
  area.select()
  area.setSelectionRange(0, text.length)
  let ok: boolean
  try {
    ok = document.execCommand('copy')
  } catch {
    ok = false
  }
  document.body.removeChild(area)
  return ok
}
