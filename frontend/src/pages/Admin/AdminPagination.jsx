export const ADMIN_PAGE_SIZE = 30

export default function AdminPagination({ page, hasNext, disabled = false, onPageChange }) {
  if (page === 0 && !hasNext) return null

  return (
    <div className="admin-pagination">
      <button type="button" disabled={disabled || page === 0} onClick={() => onPageChange(page - 1)}>이전</button>
      <span>{page + 1}페이지</span>
      <button type="button" disabled={disabled || !hasNext} onClick={() => onPageChange(page + 1)}>다음</button>
    </div>
  )
}
