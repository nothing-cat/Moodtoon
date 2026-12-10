import ChoiceButton from '../ui/ChoiceButton.jsx'

export default function CommentSort({ value, onChange, popular = false }) {
  const options = [...(popular ? [['popular', '인기순']] : []), ['latest', '최신순'], ['oldest', '등록순']]
  return (
    <div className="segmented comment-sort" role="group" aria-label="댓글 정렬">
      {options.map(([key, label]) => (
        <ChoiceButton key={key} type="button" selected={value === key}
          aria-pressed={value === key} title={key === 'oldest' ? '먼저 등록한 댓글부터' : undefined}
          onClick={() => onChange(key)}>{label}</ChoiceButton>
      ))}
    </div>
  )
}
