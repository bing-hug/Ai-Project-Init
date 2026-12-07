import type { Router } from 'vue-router'

/**
 * 打开微信授权地址。真实授权是外域整页跳转；
 * 模拟授权返回本站 hash 地址，整页 replace 不会重载组件，
 * 必须就地更新路由并把 visitorToken 返回给调用方继续加载。
 * 返回 null 表示已发起外域跳转，页面即将离开。
 */
export async function followVisitorAuthUrl(
  url: string,
  router: Router
): Promise<string | null> {
  const target = new URL(url, window.location.origin)
  if (target.origin !== window.location.origin) {
    window.location.replace(url)
    return null
  }
  const [path, queryString] = target.hash.replace(/^#/, '').split('?')
  const params = new URLSearchParams(queryString || '')
  const token = params.get('visitorToken') || ''
  if (!token) {
    throw new Error('授权链接缺少来访凭证')
  }
  const query: Record<string, string> = {}
  params.forEach((value, key) => {
    query[key] = value
  })
  await router.replace({ path: path || '/', query })
  return token
}
