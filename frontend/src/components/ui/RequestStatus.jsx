export default function RequestStatus({ state, children, loadingMessage = '불러오는 중…', errorMessage }) {
  if (state.loading) return <p role="status">{loadingMessage}</p>
  if (state.error) return <p role="alert" className="error">{errorMessage ?? state.error}</p>
  return children
}
