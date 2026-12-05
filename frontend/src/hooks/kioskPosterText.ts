interface PosterErrorBody {
  response?: { data?: { msg?: string } }
  message?: string
}

/** 把海报生成异常归类为面向用户的中文提示 */
export function describePosterError(error: unknown): string {
  const err = error as PosterErrorBody
  const raw = err?.response?.data?.msg || err?.message || ''
  console.error('[kiosk] poster generate failed:', raw)
  if (/copyright|版权/i.test(raw)) {
    return '这张照片的生成内容触发了版权限制，换一张照片再试'
  }
  if (/timeout|超时/i.test(raw)) {
    return '生成超时了，请重新试一次'
  }
  if (/API Key|密钥/i.test(raw)) {
    return 'AI 服务还没有配置好，请联系现场工作人员'
  }
  if (/ModelNotOpen|not activated|does not exist|no access|permission|endpoint/i.test(raw)) {
    return 'AI 模型未开通或当前密钥没有权限，请联系管理员在供应商控制台开通对应模型'
  }
  return '这张照片没有生成成功，请重试或换一张照片'
}
