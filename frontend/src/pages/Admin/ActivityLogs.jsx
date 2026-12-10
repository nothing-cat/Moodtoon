import {useState} from 'react'
import ProfileLink from '../../components/ProfileLink.jsx'
import RequestStatus from '../../components/ui/RequestStatus.jsx'
import {useData} from '../../hooks/useData.js'
import {request, query} from '../../services/apiClient.js'

const seoulTime = new Intl.DateTimeFormat('ko-KR', {
  timeZone: 'Asia/Seoul', dateStyle: 'medium', timeStyle: 'medium',
})

const actions = {
  CREATE_POST: '게시글 등록',
  UPDATE_POST: '게시글 수정',
  DELETE_POST: '게시글 삭제',
  CREATE_POST_COMMENT: '게시글 댓글 등록',
  UPDATE_POST_COMMENT: '게시글 댓글 수정',
  DELETE_POST_COMMENT: '게시글 댓글 삭제',
  CREATE_WEBTOON_COMMENT: '웹툰 댓글 등록',
  UPDATE_WEBTOON_COMMENT: '웹툰 댓글 수정',
  DELETE_WEBTOON_COMMENT: '웹툰 댓글 삭제',
  BLOCK_USER: '회원 차단',
  UNBLOCK_USER: '회원 차단 해제',
}

export default function ActivityLogs() {
  const [page, setPage] = useState(0)
  const [version, refresh] = useState(0)
  const logs = useData(() => request('/admin/activity-logs' + query({page})),
    'admin-activity-logs:' + page, null, version)

  return (
    <section>
      <h2>활동 기록</h2>
      <button type="button" disabled={logs.loading} onClick={() => {
        setPage(0)
        refresh(value => value + 1)
      }}>새로고침</button>
      <RequestStatus state={logs} errorMessage="활동 기록을 불러오지 못했어요.">
        {logs.data?.items.length ? (
          <ul>
            {logs.data.items.map(entry => (
              <li key={entry.id}>
                <time dateTime={entry.createdAt}>{seoulTime.format(new Date(entry.createdAt))}</time>
                {' · '}{entry.actorRole === 'ADMIN' ? '관리자' : '이용자'}{' '}
                <ProfileLink userId={entry.actorId}>{entry.actorName}</ProfileLink>
                {' · '}{actions[entry.action] ?? entry.action} #{entry.targetId}
              </li>
            ))}
          </ul>
        ) : <p className="muted">활동 기록이 없어요.</p>}
      </RequestStatus>
      {(page > 0 || logs.data?.hasNext) && (
        <nav className="admin-pagination" aria-label="활동 기록 페이지">
          <button type="button" disabled={page === 0 || logs.loading}
            onClick={() => setPage(page - 1)}>이전</button>
          <span>{page + 1}페이지</span>
          <button type="button" disabled={!logs.data?.hasNext || logs.loading}
            onClick={() => setPage(page + 1)}>다음</button>
        </nav>
      )}
    </section>
  )
}
