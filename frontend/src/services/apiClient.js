const base = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/$/, '')
const readOnlyMethods = new Set(['GET', 'HEAD', 'OPTIONS', 'TRACE'])
let pendingCsrfToken

function fetchCsrfToken() {
  if (!pendingCsrfToken) {
    pendingCsrfToken = fetch(base + '/auth/csrf', { credentials: 'include', cache: 'no-store' })
      .then(async response => {
        if (!response.ok) {
          const error = await response.json().catch(() => null)
          throw responseError(error, '보안 토큰 요청 실패 (' + response.status + ')')
        }
        return response.json()
      })
      .finally(() => {
        pendingCsrfToken = undefined
      })
  }

  return pendingCsrfToken
}

export async function request(path, method = 'GET', body) {
  const headers = new Headers()
  const multipart = body instanceof FormData
  if (body && !multipart) headers.set('Content-Type', 'application/json')
  if (!readOnlyMethods.has(method.toUpperCase())) {
    // Login and logout replace or invalidate the session, so fetch a token for each write.
    const { headerName, token } = await fetchCsrfToken()
    headers.set(headerName, token)
  }

  const response = await fetch(base + path, {
    method,
    credentials: 'include',
    headers,
    body: multipart ? body : body ? JSON.stringify(body) : undefined,
  })
  const data = response.status === 204
    ? null
    : await response.json().catch(() => null)
  if (!response.ok) throw responseError(data, '요청 실패 (' + response.status + ')')
  return data
}
// 서버가 반환하는 상대 첨부 경로에도 별도 API 호스트 설정을 적용합니다.
export function apiUrl(path) {
  return path?.startsWith('/api/') ? base + path.slice(4) : path
}
function responseError(data, fallback) {
  const message = typeof data?.message === 'string' && data.message ? data.message : fallback
  return new Error(message)
}

export function query(params) {
  const entries = Object.entries(params).filter(([, value]) => value !== '' && value != null)
  const searchParams = new URLSearchParams(entries)
  return searchParams.size ? '?' + searchParams : ''
}

export function resourcePath(collection, id) {
  return collection + '/' + encodeURIComponent(id)
}

export function setReaction(path, active) {
  return request(path, active ? 'POST' : 'DELETE')
}
