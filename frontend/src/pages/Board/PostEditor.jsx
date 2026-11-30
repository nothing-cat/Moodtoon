import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext.jsx'
import { useData } from '../../hooks/useData.js'
import * as api from '../../services/boardApi.js'
import { searchWebtoons } from '../../services/webtoonApi.js'
import { categories } from '../../constants/categories.js'
import RequestStatus from '../../components/ui/RequestStatus.jsx'

function ReviewWebtoonPicker({ webtoonId, onSelect }) {
  const [keyword, setKeyword] = useState('')
  const [search, setSearch] = useState('')
  const results = useData(() => searchWebtoons({ keyword: search, size: 50 }), search, [])
  const webtoons = results.data || []

  return (
    <div className="review-picker">
      <label htmlFor="review-webtoon">리뷰 대상 웹툰 (선택)</label>
      <div className="search-box">
        <input
          aria-label="작품 검색"
          placeholder="작품명 또는 작가 (최대 50개 결과)"
          value={keyword}
          onChange={event => setKeyword(event.target.value)}
        />
        <button type="button" onClick={() => setSearch(keyword.trim())}>작품 검색</button>
      </div>
      <select id="review-webtoon" value={webtoonId} onChange={event => onSelect(event.target.value)}>
        <option value="">연결할 작품 없음</option>
        {/* 기존에 선택한 작품은 이번 검색 결과에 없어도 선택 상태를 유지합니다. */}
        {webtoonId && !webtoons.some(webtoon => webtoon.id === webtoonId) && (
          <option value={webtoonId}>{webtoonId}</option>
        )}
        {webtoons.map(webtoon => <option key={webtoon.id} value={webtoon.id}>{webtoon.title}</option>)}
      </select>
      {results.error && <p className="error" role="alert">{results.error}</p>}
    </div>
  )
}

function Editor({ post, id, params }) {
  const navigate = useNavigate()
  const { currentUser, isLoading } = useAuth()
  const [category, setCategory] = useState(post?.category || params.get('category') || 'GENERAL')
  const [title, setTitle] = useState(post?.title || '')
  const [content, setContent] = useState(post?.content || '')
  const [webtoonId, setWebtoonId] = useState(post ? post.webtoonId || '' : params.get('webtoonId') || '')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const returnPath = id ? '/board/' + id : '/board'

  if (isLoading) return <p role="status">불러오는 중…</p>
  if (!currentUser) return <p><Link to="/login">로그인</Link>이 필요합니다.</p>
  if (currentUser.blocked) return <p>차단 기간에는 글을 작성하거나 수정할 수 없습니다.</p>
  if (post && post.userId !== currentUser.id) return <p>수정 권한이 없습니다.</p>

  const availableCategories = Object.entries(categories).filter(([key]) => (
    key !== 'NOTICE' || currentUser.role === 'ADMIN'
  ))
  const selectedCategory = availableCategories.some(([key]) => key === category) ? category : 'GENERAL'

  async function submit(event) {
    event.preventDefault()
    if (busy) return
    setBusy(true)
    setError('')
    // 작품 연결이 없는 리뷰는 null을 보냅니다. 일반 글로 바꾸면 기존 연결도 해제됩니다.
    const body = {
      category: selectedCategory,
      title,
      content,
      webtoonId: selectedCategory === 'REVIEW' && webtoonId ? webtoonId : null,
    }
    try {
      if (id) await api.updatePost(id, body)
      else await api.createPost(body)
      navigate(returnPath)
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="page board-page">
      <h1>{id ? '글 수정' : '글쓰기'}</h1>
      <form className="editor" onSubmit={submit}>
        <strong>게시판 유형</strong>
        <div className="tabs category-tabs">
          {availableCategories.map(([key, label]) => (
            <button
              key={key}
              type="button"
              className={selectedCategory === key ? 'active' : 'secondary'}
              aria-pressed={selectedCategory === key}
              onClick={() => setCategory(key)}
            >
              {label}
            </button>
          ))}
        </div>
        {selectedCategory === 'REVIEW' && <ReviewWebtoonPicker webtoonId={webtoonId} onSelect={setWebtoonId} />}
        <input aria-label="제목" placeholder="제목을 입력하세요" required value={title}
          onChange={event => setTitle(event.target.value)} />
        <textarea aria-label="본문" placeholder="본문을 입력하세요" required rows={9} value={content}
          onChange={event => setContent(event.target.value)} />
        {error && <p className="error" role="alert">{error}</p>}
        <div className="editor-actions">
          <Link className="button secondary" to={returnPath}>취소</Link>
          <button disabled={busy}>{id ? '저장' : '등록'}</button>
        </div>
      </form>
    </div>
  )
}

export function PostEditor({ id, params }) {
  const post = useData(() => api.fetchPost(id), id ? 'edit:' + id : null)

  // 새 글은 바로 열고, 수정 폼은 서버에서 원본을 받은 뒤 초기화합니다.
  if (!id) return <Editor params={params} />
  return (
    <RequestStatus state={post}>
      {post.data && <Editor key={id} post={post.data} id={id} params={params} />}
    </RequestStatus>
  )
}
