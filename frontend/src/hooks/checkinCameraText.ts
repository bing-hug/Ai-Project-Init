function describeName(error: unknown): string {
  if (error instanceof DOMException) {
    return error.name
  }
  if (typeof error === 'object' && error && 'name' in error) {
    return String((error as { name?: unknown }).name || '')
  }
  return ''
}

function describeMessage(error: unknown): string {
  if (error instanceof Error) {
    return error.message
  }
  if (typeof error === 'object' && error && 'message' in error) {
    return String((error as { message?: unknown }).message || '')
  }
  return String(error || '')
}

/** 把摄像头启动异常归类为面向用户的中文提示 */
export function describeCameraError(error?: unknown): string {
  const name = describeName(error)
  const message = describeMessage(error)
  const text = `${name} ${message}`

  if (/NotAllowedError|permission|denied|not allowed/i.test(text)) {
    return name
      ? `摄像头权限未开启（${name}）`
      : '摄像头权限未开启，请允许权限后重试'
  }
  if (/NotFoundError|no camera|requested device not found/i.test(text)) {
    return name ? `没有检测到可用摄像头（${name}）` : '没有检测到可用摄像头'
  }
  if (/NotReadableError|could not start video|in use|busy/i.test(text)) {
    return name
      ? `摄像头被其他应用占用（${name}）`
      : '摄像头被其他应用占用，请关闭后重试'
  }
  if (/OverconstrainedError|constraint/i.test(text)) {
    return name ? `摄像头参数不被支持（${name}）` : '摄像头参数不被支持，请重试'
  }
  if (/NotSupportedError|mediaDevices|secure context/i.test(text)) {
    return name
      ? `当前浏览器无法调用摄像头（${name}）`
      : '当前浏览器无法调用摄像头'
  }
  if (!navigator.mediaDevices?.getUserMedia) {
    return '当前浏览器没有提供摄像头接口，请用拍照扫码'
  }
  return name
    ? `摄像头启动失败（${name}）`
    : '摄像头启动失败，请重试或改用拍照扫码'
}
