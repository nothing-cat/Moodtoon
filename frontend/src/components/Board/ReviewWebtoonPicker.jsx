import { useState } from 'react'
import { useData } from '../../hooks/useData.js'
import { fetchWebtoonById, searchWebtoons } from '../../services/webtoonApi.js'

export default function ReviewWebtoonPicker({ webtoonId, onSelect, disabled }) {
  const [keyword, setKeyword] = useState('')
  const [search, setSearch] = useState(null)
  const [version, refresh] = useState(0)
  const results = useData(() => searchWebtoons({ keyword: search }).then(items => items.slice(0, 20)), search === null ? null : 'review-search:' + search, [], version)
  const selected = useData(() => fetchWebtoonById(webtoonId), webtoonId ? 'review-selected:' + webtoonId : null)

  function runSearch() {
    if (disabled || !keyword.trim()) return
    setSearch(keyword.trim())
    refresh(value => value + 1)
  }

  return (
    <fieldset className="review-picker" disabled={disabled}>
      <legend>리뷰할 웹툰 연결 (선택)</legend>
      <p className="muted">작품을 검색해 선택하면 글에 표지와 제목이 함께 표시됩니다.</p>
      {webtoonId && <div className="review-selected">
        {selected.data?.thumbnailUrl && <img src={selected.data.thumbnailUrl} alt="" />}
        <div><small>선택한 작품</small><strong>{selected.data?.title || (selected.loading ? '작품 확인 중…' : '연결된 작품')}</strong>
          {selected.error && <p role="alert">작품 정보를 불러오지 못했어요. 기존 연결은 유지됩니다.</p>}</div>
        <button type="button" className="secondary" onClick={() => onSelect('')}>연결 해제</button>
      </div>}
      <div className="search-box">
        <input aria-label="리뷰할 작품 검색" placeholder="작품명 또는 작가 입력" value={keyword}
          onChange={event => setKeyword(event.target.value)} onKeyDown={event => {
            if (event.key === 'Enter') {
              event.preventDefault()
              if (!event.nativeEvent.isComposing) runSearch()
            }
          }} />
        <button type="button" disabled={disabled || !keyword.trim()} onClick={runSearch}>작품 검색</button>
      </div>
      {search !== null && results.loading && <p role="status">작품을 찾는 중이에요.</p>}
      {results.error && <p className="error" role="alert">{results.error} 검색 버튼으로 다시 시도해 주세요.</p>}
      {search !== null && !results.loading && !results.error && (
        results.data?.length ? <>
          <p className="muted">검색 결과 {results.data.length}개 · 최대 20개 표시</p>
          <div className="review-results" role="group" aria-label="작품 검색 결과">
            {results.data.map(work => <button type="button" className="review-result" key={work.id}
              aria-pressed={webtoonId === work.id} onClick={() => onSelect(work.id)}>
              {work.thumbnailUrl ? <img src={work.thumbnailUrl} alt="" loading="lazy" /> : <span className="review-cover-placeholder" aria-hidden="true">표지 없음</span>}
              <span><strong>{work.title}</strong><small>{[work.pictureWriter, work.storyWriter].filter(Boolean).filter((v, i, a) => a.indexOf(v) === i).join(' · ') || '작가 정보 없음'}</small></span>
              <span>{webtoonId === work.id ? '선택됨' : '선택'}</span>
            </button>)}
          </div>
        </> : <p role="status">검색 결과가 없어요. 다른 작품명이나 작가로 검색해 보세요.</p>
      )}
    </fieldset>
  )
}
