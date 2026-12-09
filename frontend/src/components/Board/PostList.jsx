import { Link } from 'react-router-dom'
import ProfileLink from '../ProfileLink.jsx'
import CommentDate from '../Comment/CommentDate.jsx'
import { categories } from '../../constants/categories.js'

export default function PostList({ posts = [], compact = false, emptyMessage = '게시글이 없습니다.' }) {
  if (!posts.length) return <div className="board-empty"><strong>{emptyMessage}</strong><p className="muted">다른 게시판을 둘러보거나 첫 이야기를 남겨 보세요.</p></div>

  return (
    <div className={compact ? 'post-list compact' : 'post-list'}>
      {posts.map(post => (
        <article className="post-row" key={post.id}>
          <div className="post-row-main">
            <span className={'post-category post-category-' + post.category?.toLowerCase()}>{categories[post.category] || post.category}</span>
            <Link className="post-title-link" to={'/board/' + post.id}><strong>{post.title}</strong></Link>
            <div className="post-row-meta">
              <ProfileLink userId={post.userId}>{post.username}</ProfileLink>
              <CommentDate createdAt={post.createdAt} />
            </div>
          </div>
          <div className="post-row-stats">
            <span>좋아요 <strong>{post.likeCount || 0}</strong></span>
            <span>댓글 <strong>{post.commentCount || 0}</strong></span>
          </div>
        </article>
      ))}
    </div>
  )
}
