import { useMemo, useState } from 'react'
import { useComments } from '../../hooks/useComments.js'
import CommentSort from './CommentSort.jsx'
import { sortComments } from '../../utils/sortComments.js'
import Button from '../ui/Button.jsx'
import CommentItem from './CommentItem.jsx'
import CommentForm from './CommentForm.jsx'
import CommentFormAccess from './CommentFormAccess.jsx'
import SectionTitle from '../ui/SectionTitle.jsx'
import './CommentList.css'

function CommentList({ webtoonId }) {

  // 정렬 선택은 조회 요청 없이 현재 댓글에 적용합니다.
  const [sortType, setSortType] = useState('popular')

  const {
    commentList,
    addComment,
    deleteComment,
    editComment,
    isLoading,
    error,
    retry,
    toggleEmpathy
  } = useComments(webtoonId)

  const sortedComments = useMemo(() => sortComments(commentList, sortType), [commentList, sortType])


  return (
    <section className="card comment-section">
      <SectionTitle eyebrow="댓글" title="작품 감상" compact>

        <CommentSort value={sortType} onChange={setSortType} popular />
      </SectionTitle>

      {/* 댓글 작성 폼 */}
      <CommentFormAccess signedOut="댓글 작성은 로그인 후 가능합니다.">
        <CommentForm onSubmit={addComment} />
      </CommentFormAccess>

      {/* 댓글 목록 렌더링 */}
      <div className="comment-list">
        {isLoading ? (
          <p role="status">댓글을 불러오는 중입니다.</p>
        ) : error ? (
          <div>
            <p className="error" role="alert">댓글을 불러오지 못했어요. {error}</p>
            <Button type="button" variant="outline" onClick={retry}>댓글 다시 불러오기</Button>
          </div>
        ) : sortedComments.length === 0 ? (
          <p>아직 작성된 댓글이 없습니다.</p>
        ) : sortedComments.map((comment) => (
          <CommentItem
            key={comment.id}
            comment={comment}
            onDelete={deleteComment}
            onEdit={editComment}
            onEmpathy={toggleEmpathy}
            isLiked={comment.isLiked}
          />
        ))}
      </div>
    </section>
  )
}

export default CommentList
