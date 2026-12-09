import { useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext.jsx'
import { useData } from '../../hooks/useData.js'
import * as api from '../../services/boardApi.js'
import ReviewWebtoonPicker from '../../components/Board/ReviewWebtoonPicker.jsx'
import RichPostEditor from '../../components/Board/RichPostEditor.jsx'
import { normalizePostContent } from '../../utils/richPostContent.js'
import { categories } from '../../constants/categories.js'
import RequestStatus from '../../components/ui/RequestStatus.jsx'
import { useUnsavedChanges } from '../../hooks/useUnsavedChanges.js'
import UnsavedChangesDialog from '../../components/Board/UnsavedChangesDialog.jsx'

function Editor({ post, id, params }) {
  const navigate = useNavigate()
  const { currentUser, isLoading } = useAuth()
  const [category, setCategory] = useState(post?.category || params.get('category') || 'GENERAL')
  const [title, setTitle] = useState(post?.title || '')
  const [content, setContent] = useState(() => normalizePostContent(post?.content || '', post?.images || []))
  const [webtoonIds, setWebtoonIds] = useState(() => post?.webtoons?.length ? post.webtoons.map(work => work.id) : (post?.webtoonId || params.get('webtoonId')) ? [post?.webtoonId || params.get('webtoonId')] : [])
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [retainedImages, setRetainedImages] = useState(post?.images || [])
  const [imageFiles, setImageFiles] = useState([])
  const pending = useRef(false)
  const returnPath = id ? '/board/' + id : '/board'
  const [initial] = useState({ category, title, content, webtoonIds })
  const dirty = category !== initial.category || title !== initial.title || content !== initial.content || webtoonIds.join() !== initial.webtoonIds.join() || imageFiles.length > 0 || retainedImages.map(image => image.id).join() !== (post?.images || []).map(image => image.id).join()
  const canEdit = currentUser && !currentUser.blocked && (!post || post.userId === currentUser.id)
  const { blocker, allowNavigation } = useUnsavedChanges(Boolean(canEdit && (dirty || busy)))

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
    if (pending.current) return
    if (!content) { setError('본문에 글이나 사진을 넣어 주세요.'); return }
    pending.current = true
    setBusy(true)
    setError('')
    // 작품 연결이 없는 리뷰는 null을 보냅니다. 일반 글로 바꾸면 기존 연결도 해제됩니다.
    const body = {
      category: selectedCategory,
      title,
      content,
      webtoonId: selectedCategory === 'REVIEW' ? webtoonIds[0] || null : null,
      webtoonIds: selectedCategory === 'REVIEW' ? webtoonIds : [],
      retainedImageIds: retainedImages.map(image => image.id),
    }
    try {
      if (id) await api.updatePost(id, body, imageFiles)
      else await api.createPost(body, imageFiles)
      allowNavigation()
      navigate(returnPath)
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      pending.current = false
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
              disabled={busy}
              className={selectedCategory === key ? 'active' : 'secondary'}
              aria-pressed={selectedCategory === key}
              onClick={() => setCategory(key)}
            >
              {label}
            </button>
          ))}
        </div>
        {selectedCategory === 'REVIEW' && <ReviewWebtoonPicker webtoonIds={webtoonIds} onChange={setWebtoonIds} disabled={busy} />}
        <label>제목<input placeholder="이야기의 제목을 입력해 주세요" required value={title} disabled={busy}
          onChange={event => setTitle(event.target.value)} /></label>
        <RichPostEditor initialContent={initial.content} initialImages={post?.images || []} disabled={busy} onChange={draft => {
          setContent(draft.content); setRetainedImages(draft.retainedImages); setImageFiles(draft.imageFiles)
        }} />
        {error && <p className="error" role="alert">{error}</p>}
        <div className="editor-actions">
          <Link className="button secondary" to={returnPath}>취소</Link>
          <button disabled={busy}>{busy ? '저장 중…' : id ? '저장' : '등록'}</button>
        </div>
      </form>
      <UnsavedChangesDialog blocker={blocker} busy={busy} />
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
