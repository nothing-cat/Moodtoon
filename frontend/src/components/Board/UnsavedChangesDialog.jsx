import { useEffect, useRef } from 'react'

export default function UnsavedChangesDialog({ blocker, busy }) {
  const dialog = useRef(null)
  const blocked = blocker.state === 'blocked'
  useEffect(() => {
    if (blocked) dialog.current.showModal()
    else dialog.current.close()
  }, [blocked])

  return (
    <dialog ref={dialog} className="leave-dialog" aria-labelledby="leave-title"
      aria-describedby="leave-description" onCancel={event => {
        event.preventDefault()
        blocker.reset?.()
      }}>
      <h2 id="leave-title">작성 중인 글이 있어요</h2>
      <p id="leave-description">{busy ? '저장 중이에요. 요청이 끝날 때까지 기다려 주세요.' : '이동하면 저장하지 않은 내용이 사라져요. 이 페이지를 나갈까요?'}</p>
      <div className="leave-dialog-actions">
        <button type="button" autoFocus onClick={() => blocker.reset?.()}>계속 작성하기</button>
        <button className="leave-confirm" type="button" disabled={busy} onClick={() => blocker.proceed?.()}>나가기</button>
      </div>
    </dialog>
  )
}
