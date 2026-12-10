const MAX_ENTRIES = 100
const entries = new Map()
let revision = 0

export function readCachedResponse(key) {
  return entries.get(key)
}

export function cacheRevision() {
  return revision
}

export function cacheResponse(key, version, data, requestRevision) {
  // 캐시 무효화 전에 시작한 요청이 오래된 결과를 다시 저장하지 못하게 한다.
  if (requestRevision !== revision) return

  entries.delete(key)
  entries.set(key, {version, data, savedAt: Date.now()})
  if (entries.size > MAX_ENTRIES) entries.delete(entries.keys().next().value)
}

export function invalidateExploreResponses() {
  revision += 1
  for (const key of entries.keys()) {
    if (key.startsWith('explore:')) entries.delete(key)
  }
}
