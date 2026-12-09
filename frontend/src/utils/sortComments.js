// 날짜가 같으면 ID로 순서를 고정합니다. 원본 응답 배열은 변경하지 않습니다.
export function sortComments(comments, order) {
  const time = comment => Date.parse(comment.createdAt) || 0
  const byDate = (a, b) => time(a) - time(b) || Number(a.id) - Number(b.id)
  return [...comments].sort((a, b) => {
    if (order === 'oldest') return byDate(a, b)
    if (order === 'popular') {
      return (b.empathyCount || 0) - (a.empathyCount || 0) || byDate(b, a)
    }
    return byDate(b, a)
  })
}
