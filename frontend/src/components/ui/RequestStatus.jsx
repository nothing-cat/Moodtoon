export default function RequestStatus({ state, children }) {
  if (state.loading) return <p role="status">불러오는 중…</p>
  if (state.error) return <p role="alert" className="error">{state.error}</p>
  return children
}
