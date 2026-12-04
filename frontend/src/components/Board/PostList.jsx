import { Link } from 'react-router-dom'
import ProfileLink from '../ProfileLink.jsx'
import { categories } from '../../constants/categories.js'

export default function PostList({ posts = [], compact = false, emptyMessage = '게시글이 없습니다.' }) {
  if (!posts.length) return <p className="muted">{emptyMessage}</p>

  return (
    <div className={compact ? 'post-list compact' : 'post-list'}>
      {posts.map(post => (
        <article className="post-row" key={post.id}>
          <Link className="post-title-link" to={'/board/' + post.id}>
            <strong>{post.title}</strong>
          </Link>
          <small>
            {categories[post.category] || post.category} ·{' '}
            <ProfileLink userId={post.userId}>{post.username}</ProfileLink> ·{' '}
            {post.category === 'NOTICE'
              ? (post.createdAt || '').slice(0, 10).replaceAll('-', '.')
              : '좋아요 ' + (post.likeCount || 0)}
          </small>
        </article>
      ))}
    </div>
  )
}
