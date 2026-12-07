const seoulDate = new Intl.DateTimeFormat('sv-SE', {
  timeZone: 'Asia/Seoul',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
})

export default function CommentDate({ createdAt }) {
  if (!createdAt) return null

  const date = new Date(createdAt)
  if (Number.isNaN(date.getTime())) return null

  return (
    <small className="muted">
      {' · '}
      <time dateTime={createdAt}>{seoulDate.format(date).replaceAll('-', '.')}</time>
    </small>
  )
}
