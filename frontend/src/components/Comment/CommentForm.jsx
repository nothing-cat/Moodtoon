import { useRef, useState } from "react";
import Button from "../ui/Button.jsx";

function CommentForm({ onSubmit }) {
  const [commentText, setCommentText] = useState("");
  const [pending, setPending] = useState(false);
  const submitting = useRef(false);

  const handleSubmit = async () => {
    // 공백만 입력한 댓글은 등록 방지
    if (submitting.current || !commentText.trim()) return;
    submitting.current = true;
    setPending(true);
    try {
      if (await onSubmit(commentText)) setCommentText("");
    } finally {
      submitting.current = false;
      setPending(false);
    }
  };

  const handleKeyDown = (e) => {
    if (e.key === "Enter" && !e.shiftKey && !e.nativeEvent.isComposing) {
      e.preventDefault(); // 줄바꿈 방지
      handleSubmit();
    }
  };

  return (
    <div className="comment-form">
      <textarea
        disabled={pending}
        placeholder="댓글을 작성해주세요..."
        value={commentText}
        onChange={(e) => setCommentText(e.target.value)}
        onKeyDown={handleKeyDown}
      />

      <Button type="button" disabled={pending} onClick={handleSubmit}>
        댓글 작성
      </Button>
    </div>
  );
}

export default CommentForm;
