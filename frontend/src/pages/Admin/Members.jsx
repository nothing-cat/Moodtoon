import { useEffect, useState } from 'react'
import { useData } from '../../hooks/useData.js'
import RequestStatus from '../../components/ui/RequestStatus.jsx'
import ProfileLink from '../../components/ProfileLink.jsx'
import { adminMembersPath, fetchAdminList, updateMemberBlock } from '../../services/adminApi.js'
import AdminPagination, { ADMIN_PAGE_SIZE } from './AdminPagination.jsx'

const blockDate = new Intl.DateTimeFormat('ko-KR', {
  timeZone: 'Asia/Seoul', dateStyle: 'medium', timeStyle: 'short',
})

function blockLabel(member) {
  return member.blockedUntil ? blockDate.format(new Date(member.blockedUntil)) + '까지 차단' : '영구 차단'
}

export default function Members() {
  const [filter, setFilter] = useState({username: '', page: 0, blockedOnly: false})
  const [duration, setDuration] = useState('24')
  const [version, setVersion] = useState(0)
  const [pending, setPending] = useState(false)
  const [message, setMessage] = useState('')
  const path = adminMembersPath(filter)
  const members = useData(() => fetchAdminList(path), path, [], version)

  // 가장 가까운 차단 만료 시점에 현재 목록을 다시 조회합니다.
  useEffect(() => {
    const expirations = members.data?.filter(member => member.blocked && member.blockedUntil)
      .map(member => Date.parse(member.blockedUntil)) || []
    if (!expirations.length) return
    const delay = Math.max(1000, Math.min(...expirations) - Date.now() + 1000)
    const timer = setTimeout(() => setVersion(value => value + 1), delay)
    return () => clearTimeout(timer)
  }, [members.data])

  async function toggle(member) {
    setPending(true)
    setMessage('')
    try {
      await updateMemberBlock(member.id, {
        blocked: !member.blocked,
        hours: member.blocked || duration === 'permanent' ? null : Number(duration),
      })
      setVersion(value => value + 1)
      setMessage(member.username + (member.blocked ? ' 계정 차단을 해제했어요.' : ' 계정을 차단했어요.'))
    } catch (error) {
      setMessage(error.message)
    } finally {
      setPending(false)
    }
  }

  return <section>
    <h2>회원 관리</h2>
    <form onSubmit={event => {
      event.preventDefault()
      setFilter({...filter, username: new FormData(event.currentTarget).get('username').trim(), page: 0})
    }}>
      <label>로그인 아이디<input type="search" name="username" /></label>
      <button disabled={pending}>검색</button>
    </form>
    <div className="admin-pagination" role="group" aria-label="회원 상태 필터">
      <button type="button" aria-pressed={!filter.blockedOnly}
        onClick={() => setFilter({...filter, blockedOnly: false, page: 0})}>전체 회원</button>
      <button type="button" aria-pressed={filter.blockedOnly}
        onClick={() => setFilter({...filter, blockedOnly: true, page: 0})}>현재 차단 중</button>
    </div>
    <label>차단 기간
      <select value={duration} onChange={event => setDuration(event.target.value)} disabled={pending}>
        <option value="1">1시간</option>
        <option value="24">24시간</option>
        <option value="168">7일</option>
        <option value="permanent">영구 차단</option>
      </select>
    </label>
    {message && <p role="status">{message}</p>}
    <RequestStatus state={members}>
      {members.data?.length === 0 && <p>검색 결과가 없어요.</p>}
      <ul className="admin-members">
        {members.data?.slice(0, ADMIN_PAGE_SIZE).map(member => <li key={member.id}>
          <span><ProfileLink userId={member.id}>{member.username}</ProfileLink> · {member.role === 'ADMIN' ? '관리자' : member.blocked ? blockLabel(member) : '이용 가능'}</span>
          {member.role === 'USER' && <button type="button" disabled={pending} onClick={() => toggle(member)}>
            {member.blocked ? '차단 해제' : '차단'}
          </button>}
        </li>)}
      </ul>
      <AdminPagination
        page={filter.page}
        hasNext={members.data?.length > ADMIN_PAGE_SIZE}
        disabled={pending}
        onPageChange={page => setFilter({ ...filter, page })}
      />
    </RequestStatus>
  </section>
}
