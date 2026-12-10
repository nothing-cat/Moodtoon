import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import ProfileLink from '../../components/ProfileLink.jsx'
import { useAuth } from '../../context/AuthContext.jsx'
import { useData } from '../../hooks/useData.js'
import { useOptimisticReaction } from '../../hooks/useOptimisticReaction.js'
import * as api from '../../services/boardApi.js'
import { categories } from '../../constants/categories.js'
import PostComments from '../../components/Board/PostComments.jsx'
import RequestStatus from '../../components/ui/RequestStatus.jsx'
import { apiUrl } from '../../services/apiClient.js'

export function PostDetail({ id }) {
  const navigate = useNavigate()
  const { currentUser } = useAuth()
  const [version, refresh] = useState(0)
  const viewedPost = useRef(null)
  const state = useData(() => api.fetchPost(id), JSON.stringify([id, currentUser?.id]), null, version)
  const post = state.data
  const likes = useOptimisticReaction(id, currentUser?.id)
  const reaction = likes.reactionFor(id, post?.isLiked, post?.likeCount)

  // React의 개발 모드에서 이 effect가 다시 실행돼도 조회수 요청을 한 번만 보냅니다.
  useEffect(() => {
    if (viewedPost.current?.id !== id) {
      viewedPost.current = { id, promise: api.recordPostView(id) }
    }
    let active = true
    viewedPost.current.promise
      .then(() => { if (active) refresh(value => value + 1) })
      .catch(error => { if (active) console.error(error.message) })
    return () => { active = false }
  }, [id])

  function toggleLike() {
    if (!currentUser) {
      navigate('/login')
      return
    }
    return likes.toggle(id, reaction, active => api.setPostLike(id, active))
  }

  async function deletePost() {
    if (!confirm('게시글을 삭제할까요?')) return
    try {
      await api.deletePost(id)
      navigate('/board')
    } catch (error) {
      alert(error.message)
    }
  }

  return (
    <div className="page board-page">
      <RequestStatus state={state}>
        {post && (
          <>
            <article className="post-detail">
              <div className="post-title-row">
                <h1>{post.title}</h1>
                <div className="text-actions">
                  {currentUser?.id === post.userId && !currentUser.blocked && <Link to={'/board/' + id + '/edit'}>수정</Link>}
                  {currentUser && (currentUser.id === post.userId || currentUser.role === 'ADMIN') && (
                    <button onClick={deletePost}>삭제</button>
                  )}
                </div>
              </div>
              <div className="post-meta">
                <span>{categories[post.category]} · <ProfileLink userId={post.userId}>{post.username}</ProfileLink> · {post.createdAt?.slice(0, 10).replaceAll('-', '.')}</span>
                <small>조회 {post.viewCount || 0} · 좋아요 {reaction.count} · 댓글 {post.commentCount || 0}</small>
              </div>
              {post.category === 'REVIEW' && post.webtoonId && post.webtoonTitle && (
                <Link className="review-selected review-link" to={'/webtoon/' + encodeURIComponent(post.webtoonId)}>
                  {post.webtoonThumbnailUrl && <img src={post.webtoonThumbnailUrl} alt="" />}
                  <span><small>리뷰 대상 웹툰</small><strong>{post.webtoonTitle}</strong><small>작품 상세 보기 →</small></span>
                </Link>
              )}
              <p className="body-text">{post.content}</p>
              {!!post.images?.length && <div className="post-image-gallery" aria-label="게시글 첨부 이미지">
                {post.images.map((image, index) => <a key={image.id} href={apiUrl(image.url)} target="_blank" rel="noopener noreferrer" aria-label={`첨부 이미지 ${index + 1} 원본 보기`}>
                  <img src={apiUrl(image.url)} alt={`게시글 첨부 이미지 ${index + 1}`} loading="lazy" />
                </a>)}
              </div>}
              <div className="like-center">
                <button className="secondary" onClick={toggleLike} disabled={reaction.pending} aria-pressed={reaction.active}>
                  {reaction.active ? '♥' : '♡'} 좋아요 {reaction.count}
                </button>
              </div>
            </article>
            <section>
              <h2>게시글 댓글</h2>
              <PostComments postId={id} onChange={() => refresh(value => value + 1)} />
            </section>
            <Link className="muted" to="/board">← 게시판 목록</Link>
          </>
        )}
      </RequestStatus>
    </div>
  )
}
