import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext.jsx'
import Button from '../../components/ui/Button.jsx'
import './auth.css'

// 아이디 입력 규칙은 서버의 가입 검증과 함께 관리합니다.
export default function Signup() {
  const navigate = useNavigate()
  const { signup } = useAuth()
  const [form, setForm] = useState({ username: '', password: '' })
  const [showPassword, setShowPassword] = useState(false)
  const [message, setMessage] = useState('')
  const [busy, setBusy] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    setBusy(true)
    setMessage('')

    const result = await signup(form)
    setBusy(false)

    if (result.ok) navigate('/login')
    else setMessage(result.message)
  }

  return (
    <div className="page auth-page">
      <section className="card auth-card signup-card">
        <h1>회원가입</h1>
        <form onSubmit={handleSubmit}>
          <label>
            아이디
            <input
              required
              pattern="[a-z0-9_]{4,20}"
              autoComplete="username"
              placeholder="아이디를 입력하세요."
              value={form.username}
              onChange={event => setForm({ ...form, username: event.target.value })}
            />
            <small>영문 소문자, 숫자, 밑줄 4~20자</small>
          </label>

          <label htmlFor="signup-password">비밀번호</label>
          <div className="password-field">
            <input
              id="signup-password"
              required
              type={showPassword ? 'text' : 'password'}
              autoComplete="new-password"
              placeholder="비밀번호를 입력하세요."
              value={form.password}
              onChange={event => setForm({ ...form, password: event.target.value })}
            />
            <button
              type="button"
              className="password-toggle"
              aria-label={showPassword ? '비밀번호 숨기기' : '비밀번호 표시'}
              onClick={() => setShowPassword(visible => !visible)}
            >
              <svg width="22" height="22" viewBox="0 0 24 24" fill="none"
                stroke="currentColor" strokeWidth="1.6" aria-hidden="true">
                <path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6S2 12 2 12Z" />
                <circle cx="12" cy="12" r="2.5" />
                {!showPassword && <path d="m3 3 18 18" />}
              </svg>
            </button>
          </div>

          {message && <p className="form-message">{message}</p>}
          <Button shine type="submit" disabled={busy}>
            {busy ? '가입 중...' : '회원가입'}
          </Button>
        </form>
        <p className="signup-bottom">
          이미 계정이 있으신가요? <Link to="/login">로그인</Link>
        </p>
      </section>
    </div>
  )
}
