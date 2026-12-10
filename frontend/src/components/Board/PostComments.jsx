import { useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import ProfileLink from '../ProfileLink.jsx'
import CommentDate from '../Comment/CommentDate.jsx'
import CommentSort from '../Comment/CommentSort.jsx'
import { sortComments } from '../../utils/sortComments.js'
import CommentFormAccess from '../Comment/CommentFormAccess.jsx'
import RequestStatus from '../ui/RequestStatus.jsx'
import { useAuth } from '../../context/AuthContext.jsx'
import { useData } from '../../hooks/useData.js'
import { createPostComment, deletePostComment, fetchPostComments, updatePostComment } from '../../services/postCommentApi.js'

export default function PostComments({ postId, onChange }) {
  const { currentUser } = useAuth()
  const [version, refresh] = useState(0)
  const [sort, setSort] = useState('oldest')
  const [commentText, setCommentText] = useState('')
  const [editingId, setEditingId] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const pendingChange = useRef(false)
  const list = useData(() => fetchPostComments(postId), 'post-comments:' + postId, [], version)
  const comments = sortComments(list.data || [], sort)

  function resetForm() {
    setEditingId(null)
    setCommentText('')
  }

  async function saveChange(change) {
    if (pendingChange.current) return
    pendingChange.current = true
    setBusy(true)
    setError('')
    try {
      await change()
      resetForm()
      refresh(value => value + 1)
      // 댓글 목록과 게시글 상세의 댓글 수를 함께 갱신합니다.
      onChange?.()
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      pendingChange.current = false
      setBusy(false)
    }
  }

  function handleSubmit(event) {
    event.preventDefault()
    const content = commentText.trim()
    if (!content) return
    return saveChange(() => editingId
      ? updatePostComment(editingId, content)
      : createPostComment(postId, content))
  }

  function handleDelete(commentId) {
    if (confirm('댓글을 삭제할까요?')) return saveChange(() => deletePostComment(commentId))
  }

  return (
    <>
      <div className="board-comments-toolbar">
        <p className="muted">{list.loading ? '댓글을 불러오는 중이에요.' : list.error ? '댓글을 확인할 수 없어요.' : `댓글 ${comments.length}개`}</p>
        <CommentSort value={sort} onChange={setSort} />
      </div>
      <CommentFormAccess
        className="muted"
        signedOut={<>댓글 작성은 <Link to="/login">로그인</Link> 후 가능합니다.</>}
      >
        <form className="board-comment-form" onSubmit={handleSubmit}>
          <textarea
            disabled={busy}
            aria-label="댓글"
            required
            value={commentText}
            onChange={event => setCommentText(event.target.value)}
            placeholder="댓글을 입력해 주세요."
          />
          <div className="comment-form-actions">
            {editingId && (
              <button className="secondary" type="button" disabled={busy} onClick={() => {
                resetForm()
                setError('')
              }}>취소</button>
            )}
            <button disabled={busy} className="secondary">
              {editingId ? '수정 완료' : '등록'}
            </button>
          </div>
        </form>
      </CommentFormAccess>
      {error && <p className="error" role="alert">{error}</p>}
      <RequestStatus state={list}>
        {!comments.length && <p className="muted">아직 댓글이 없습니다.</p>}
        {comments.map(comment => {
          const isAuthor = currentUser?.id === comment.userId
          const canDelete = currentUser && (isAuthor || currentUser.role === 'ADMIN')

          return (
            <article className="board-comment" key={comment.id}>
              <div className="board-comment-head">
                <div>
                  <strong><ProfileLink userId={comment.userId}>{comment.username}</ProfileLink></strong>
                  <CommentDate createdAt={comment.createdAt} />
                </div>
                <div className="text-actions">
                  {isAuthor && !currentUser?.blocked && (
                    <button disabled={busy} onClick={() => {
                      setEditingId(comment.id)
                      setCommentText(comment.content)
                    }}>수정</button>
                  )}
                  {canDelete && (
                    <button disabled={busy} onClick={() => handleDelete(comment.id)}>삭제</button>
                  )}
                </div>
              </div>
              <p>{comment.content}</p>
            </article>
          )
        })}
      </RequestStatus>
    </>
  )
}
