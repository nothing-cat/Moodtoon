import { useEffect, useState } from 'react'
import {cacheResponse, cacheRevision, readCachedResponse} from '../services/responseCache.js'

// 화면에서 조회 키가 바뀌면 이전 요청의 늦은 응답을 무시합니다.
export function useData(load, key, initial = null, version = 0, maxAge = 0) {
  const [state, setState] = useState({
    key: null,
    version: null,
    data: initial,
    error: '',
    loading: true,
  })

  useEffect(() => {
    if (key === null) return
    const cached = maxAge > 0 ? readCachedResponse(key) : undefined
    const matchingCache = cached?.version === version ? cached : undefined
    if (matchingCache && Date.now() - matchingCache.savedAt < maxAge) return

    let active = true
    const requestRevision = cacheRevision()

    Promise.resolve()
      .then(load)
      .then(data => {
        if (!active) return
        if (maxAge > 0) cacheResponse(key, version, data, requestRevision)
        setState({ key, version, data, error: '', loading: false })
      })
      .catch(error => {
        if (!active) return
        const result = matchingCache
          ? {data: matchingCache.data, error: ''}
          : {data: null, error: error.message}
        setState({ key, version, ...result, loading: false })
      })

    return () => {
      active = false
    }
    // key identifies the request arguments, and version triggers a refresh.
  }, [key, version, maxAge])

  if (key === null) return { data: initial, error: '', loading: false }
  if (state.key === key && state.version === version) return state
  const cached = maxAge > 0 ? readCachedResponse(key) : undefined
  if (cached?.version === version) {
    return { data: cached.data, error: '', loading: false }
  }

  return { data: initial, error: '', loading: true }
}
