import { useState } from "react";
import { useAuth } from "../../context/AuthContext.jsx";
import ProfileLink from '../ProfileLink.jsx';
import Button from "../ui/Button.jsx";
import CommentDate from './CommentDate.jsx';

function CommentItem({ comment, title, onDelete, onEdit, onEmpathy, isLiked, }) {
  const { currentUser } = useAuth();
  const isAuthor = Boolean(comment.userId) && comment.userId === currentUser?.id;
  const canEdit = isAuthor && !currentUser?.blocked;

  // 댓글 주정 모드 여부
  const [isEditing, setIsEditing] = useState(false);
  
  // 수정 중인 댓글 내용
  const [editText, setEditText] = useState(comment.text);


  
  return (
    <article className="comment-item">
      {/* 작성자 표시 */}
      <div className="comment-header">
        <div>
          <strong><ProfileLink userId={comment.userId}>{title || comment.username}</ProfileLink></strong>
          <CommentDate createdAt={comment.createdAt} />
        </div>

        <div className="comment-actions">
          {onEdit && canEdit && !isEditing && (
            <button
              type="button"
              onClick={() => setIsEditing(true)}
            >
              수정
            </button>
          )}

          {onDelete && (isAuthor || currentUser?.role === "ADMIN") && !isEditing && (
            <button
              type="button"
              onClick={() => { if(confirm("댓글을 삭제할까요?")) onDelete(comment.id); }}
            >
              삭제
            </button>
          )}
        </div>
      </div>

      {/* 수정 모드일 경우 textarea 표시 */}
      {isEditing ? (
        <textarea
          value={editText}
          onChange={(e) => setEditText(e.target.value)}
        />
      ) : (
        // 일반 모드일 경우 댓글 내용 표시
        <p className="comment-text">{comment.text}</p>
      )}

      {/* 공감 수 표시 버튼 */}
      {onEmpathy && !isEditing && (
        <Button
          variant={isLiked ? "primary" : "outline"}
          size="medium"
          type="button"
          onClick={() => onEmpathy(comment.id)}
          aria-pressed={isLiked}
          disabled={comment.empathyPending}
        >
          {isLiked ? "♥ 공감" : "♡ 공감"} {comment.empathyCount}
        </Button>
      )}



      {/* 수정 모드일 때 저장 버튼 표시 */}
      {isEditing && (
        <div className="comment-save">
          <button
            type="button"
            onClick={async () => {
              if (!editText.trim()) return;
              if (!onEdit) return;

              if(await onEdit(comment.id, editText)) setIsEditing(false);
            }}
          >
            저장
          </button>
        </div>
      )}
    </article>
  );
}

export default CommentItem;
