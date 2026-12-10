import { useEffect, useState } from 'react'
import { fetchKmasStatus, startKmasImport } from '../../services/adminApi.js'

const importMessages = {
  RUNNING: 'KMAS에서 웹툰을 가져오는 중이에요.',
  COMPLETE: 'KMAS 웹툰 업데이트를 완료했어요.',
  PARTIAL: '일부 플랫폼의 수집이 끝나지 않았어요.',
  FAILED: 'KMAS 웹툰 업데이트를 완료하지 못했어요.',
}
const platformStates = {
  COMPLETE: '완료',
  LIMIT_REACHED: '수집 한도 도달',
  REPEATED_BATCH: '중복 응답으로 중단',
  EMPTY_RESPONSE: '응답 없음',
  INVALID_RESPONSE: '응답 형식 오류',
  API_ERROR: 'API 오류',
  FAILED: '요청 또는 저장 실패',
}

export default function KmasImport({onFinished}) {
  const [status, setStatus] = useState(null)
  const [starting, setStarting] = useState(false)
  const [error, setError] = useState('')
  const [statusError, setStatusError] = useState('')
  const running = status?.state === 'RUNNING'

  useEffect(() => {
    if (starting) return
    let cancelled = false
    let timer

    async function refresh() {
      try {
        const result = await fetchKmasStatus()
        if (cancelled) return
        setStatus(result)
        setStatusError('')
        if (result.state === 'RUNNING') timer = setTimeout(refresh, 3000)
        else if (result.state !== 'IDLE') onFinished()
      } catch (error) {
        if (!cancelled) {
          setStatusError(error.message)
          timer = setTimeout(refresh, 5000)
        }
      }
    }

    refresh()
    return () => {
      cancelled = true
      clearTimeout(timer)
    }
  }, [starting, onFinished])

  async function start() {
    setStarting(true)
    setError('')
    try {
      setStatus(await startKmasImport())
    } catch (error) {
      setError(error.message)
    } finally {
      setStarting(false)
    }
  }

  return <section aria-labelledby="kmas-import-title">
    <h2 id="kmas-import-title">KMAS 웹툰 업데이트</h2>
    <p>KMAS에서 작품 정보를 가져와 새 작품만 추가해요. 이미 등록한 작품은 그대로 유지해요.</p>
    <button type="button" disabled={starting || running} onClick={start}>
      {starting || running ? '업데이트 중…' : 'KMAS 데이터 가져오기'}
    </button>
    {(error || statusError) && <p role="alert">{error || statusError}</p>}
    {status && importMessages[status.state] && <p role="status">{importMessages[status.state]}</p>}
    {status?.platforms.length > 0 && <>
      <p>추가 {status.counts.inserted ?? 0}건 · 기존 작품 건너뜀 {status.counts.existing ?? 0}건</p>
      <ul>
        {status.platforms.map(result => <li key={result.platform}>
          {result.platform} · {platformStates[result.status] ?? result.status} · {result.batches}페이지 저장
        </li>)}
      </ul>
    </>}
  </section>
}
