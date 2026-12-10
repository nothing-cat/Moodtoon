import {useRef, useState} from 'react'
import {useNavigate} from 'react-router-dom'
import Button from '../../components/ui/Button.jsx'

export default function PasswordForm({changePassword}) {
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const [busy, setBusy] = useState(false)
  const submitting = useRef(false)
  const [error, setError] = useState('')

  async function submit(event) {
    event.preventDefault()
    if (submitting.current) return
    const fields = new FormData(event.currentTarget)
    const currentPassword = fields.get('currentPassword')
    const newPassword = fields.get('newPassword')
    if (newPassword !== fields.get('confirmPassword')) {
      setError('새 비밀번호가 서로 일치하지 않아요.')
      return
    }
    if (newPassword.length < 8 || new TextEncoder().encode(newPassword).length > 72) {
      setError('새 비밀번호는 8자 이상, 72바이트 이하로 입력해 주세요.')
      return
    }

    submitting.current = true
    setBusy(true)
    setError('')
    try {
      await changePassword({currentPassword, newPassword})
      navigate('/login', {replace: true, state: {passwordChanged: true}})
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      submitting.current = false
      setBusy(false)
    }
  }

  if (!open) {
    return <Button type="button" onClick={() => setOpen(true)}>비밀번호 변경</Button>
  }

  return (
    <form className="profile-nickname" onSubmit={submit}>
      <label htmlFor="current-password">현재 비밀번호</label>
      <input id="current-password" name="currentPassword" type="password" autoComplete="current-password" required />
      <label htmlFor="new-password">새 비밀번호</label>
      <input id="new-password" name="newPassword" type="password" autoComplete="new-password"
        aria-describedby="new-password-hint" required />
      <small id="new-password-hint">8자 이상, 72바이트 이하</small>
      <label htmlFor="confirm-password">새 비밀번호 확인</label>
      <input id="confirm-password" name="confirmPassword" type="password" autoComplete="new-password" required />
      {error && <p role="alert">{error}</p>}
      <div>
        <Button type="submit" disabled={busy}>{busy ? '변경 중…' : '변경'}</Button>
        <Button type="button" disabled={busy} onClick={() => {
          setError('')
          setOpen(false)
        }}>취소</Button>
      </div>
    </form>
  )
}
