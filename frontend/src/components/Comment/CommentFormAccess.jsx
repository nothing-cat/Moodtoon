import { useAuth } from '../../context/AuthContext.jsx'

export default function CommentFormAccess({ children, signedOut, className }) {
  const { currentUser } = useAuth()

  if (currentUser?.blocked) {
    return <p className={className}>차단 기간에는 댓글을 작성하거나 수정할 수 없습니다.</p>
  }
  if (!currentUser) {
    return <p className={className}>{signedOut}</p>
  }
  return children
}
