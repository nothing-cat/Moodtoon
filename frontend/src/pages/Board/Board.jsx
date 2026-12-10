import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext.jsx'
import { useData } from '../../hooks/useData.js'
import { query } from '../../services/apiClient.js'
import * as api from '../../services/boardApi.js'
import { categories } from '../../constants/categories.js'
import PostList from '../../components/Board/PostList.jsx'
import RequestStatus from '../../components/ui/RequestStatus.jsx'
import './Board.css'

export function Board({params}) {
  const navigate = useNavigate()
  // 탭, 인기 정렬, 페이지 번호는 URL에 두어 새로고침해도 같은 목록을 보여줍니다.
  const {currentUser} = useAuth()
  const category = params.get('category') || ''
  const popular = params.get('popular') === 'true'
  const requestedPage = Number(params.get('page'))
  const page = Number.isInteger(requestedPage) && requestedPage > 0 && requestedPage <= 2147483647
    ? requestedPage : 1
  const filters = {category, popular, page}
  const list = useData(() => api.fetchPostPage(filters), JSON.stringify([filters, currentUser?.id]))
  const pageLink = next => '/board' + query({category, popular: popular || '', page: next})

  return (
    <div className="page board-page">
      <header className="board-heading">
        <p className="eyebrow">무드툰 커뮤니티</p>
        <h1>작품 너머의 이야기</h1>
        <p className="muted">좋아하는 장면부터 나만의 감상까지, 독자들과 나눠 보세요.</p>
      </header>
      <div className="board-toolbar">
        <nav className="tabs" aria-label="게시판 분류">
          {[['', '전체'], ...Object.entries(categories)].map(([key, label]) => (
            <Link className={key === category ? 'active' : ''} aria-current={key === category ? 'page' : undefined} key={key}
               to={'/board' + query({category: key, popular: popular || ''})}>{label}</Link>
          ))}
        </nav>
        <div className="board-controls">
          <label className="switch-label">
            인기글
            <input className="switch" type="checkbox" checked={popular}
              onChange={event => navigate('/board' + query({category, popular: event.target.checked || ''}))} />
          </label>
          {currentUser?.blocked ? (
            <button type="button" disabled title="차단 기간에는 글을 작성할 수 없습니다.">글쓰기</button>
          ) : (
            <Link className="button" to={currentUser ? '/board/write' : '/login'}>글쓰기</Link>
          )}
        </div>
      </div>
      <div className="board-list-heading"><h2>{categories[category] || '전체 게시글'}</h2>
        <span className="muted">{popular ? '인기글 모아보기' : '새로운 이야기부터'} · {page}페이지</span></div>
      <RequestStatus state={list} loadingMessage="게시글을 불러오는 중이에요."
        errorMessage="게시글을 불러오지 못했어요.">
        {list.data && <>
          <PostList posts={list.data.items}
            emptyMessage={popular ? '표시할 인기글이 없어요.' : page > 1 ? '이 페이지에 게시글이 없어요.' : '아직 등록된 게시글이 없어요.'} />
          {(page > 1 || list.data.hasNext) && (
            <nav className="board-controls" aria-label="게시글 목록 페이지">
              {page > 1 && <Link className="button" to={pageLink(page - 1)}>이전</Link>}
              <span>{page}페이지</span>
              {list.data.hasNext && <Link className="button" to={pageLink(page + 1)}>다음</Link>}
            </nav>
          )}
        </>}
      </RequestStatus>
    </div>
  )
}
