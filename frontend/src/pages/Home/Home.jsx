import {useLayoutEffect} from 'react'
import {Link, useLocation, useNavigationType} from 'react-router-dom'
import {useAuth} from '../../context/AuthContext.jsx'
import {useData} from '../../hooks/useData.js'
import {fetchPopularWebtoons} from '../../services/webtoonApi.js'
import {fetchFavorites} from '../../services/userApi.js'
import {fetchPostPage} from '../../services/boardApi.js'
import WebtoonGrid from '../../components/Webtoon/WebtoonGrid.jsx'
import SectionTitle from '../../components/ui/SectionTitle.jsx'
import PostList from '../../components/Board/PostList.jsx'
import RequestStatus from '../../components/ui/RequestStatus.jsx'
import {request} from '../../services/apiClient.js'
import HomeBanners from './HomeBanners.jsx'
import './Home.css'

const savedScrollPositions = new Map()

export default function Home() {
  const {key: locationKey} = useLocation()
  const navigationType = useNavigationType()
  const { currentUser, isLoading } = useAuth()
  const banners = useData(() => request('/banners'), 'home-banners', [])
  // 섹션별로 조회해서 게시판 요청이 실패해도 인기 웹툰은 표시할 수 있습니다.
  const favorites = useData(fetchFavorites, currentUser ? 'favorites:' + currentUser.id : null, [])
  const popular = useData(() => fetchPopularWebtoons({ size: 4 }), 'popular-webtoons', [])
  const posts = useData(() => fetchPostPage({ popular: true, excludeNotices: true, size: 2 }), 'popular-posts')

  const loading = isLoading || banners.loading || favorites.loading || popular.loading || posts.loading

  useLayoutEffect(() => {
    if (navigationType !== 'POP' || loading) return

    const top = savedScrollPositions.get(locationKey)
    if (top === undefined) return

    savedScrollPositions.delete(locationKey)
    window.scrollTo({ top, left: 0, behavior: 'instant' })
  }, [locationKey, navigationType, loading])

  function rememberScrollPosition(event) {
    if (event.defaultPrevented || event.button !== 0 || event.metaKey ||
        event.altKey || event.ctrlKey || event.shiftKey) return

    savedScrollPositions.set(locationKey, window.scrollY)
  }

  return (
    <div className="page">
      {banners.data?.length ? <HomeBanners banners={banners.data} /> : (
        <section className="hero-section">
          <div>
            <h1>좋아하는 웹툰을 한곳에서</h1>
            <p>다양한 플랫폼의 웹툰을 찾고 독자들과 이야기를 나눠보세요.</p>
          </div>
        </section>
      )}
      {currentUser && (
        <section>
          <SectionTitle title="좋아하는 웹툰" eyebrow="최근 클릭한 순">
            <Link className="text-link" to="/profile?tab=favorites">전체 보기 →</Link>
          </SectionTitle>
          <RequestStatus state={favorites}>
            <WebtoonGrid webtoons={(favorites.data || []).slice(0, 4)} onOpenWebtoon={rememberScrollPosition} />
          </RequestStatus>
        </section>
      )}
      <section>
        <SectionTitle title="인기 웹툰" eyebrow="좋아요 수 기준">
          <Link className="text-link" to="/explore?popular=true">전체 보기 →</Link>
        </SectionTitle>
        <RequestStatus state={popular}>
          <WebtoonGrid ranked webtoons={(popular.data || []).slice(0, 4)} onOpenWebtoon={rememberScrollPosition} />
        </RequestStatus>
      </section>
      <section>
        <SectionTitle title="게시판 인기글">
          <Link className="text-link" to="/board">게시판 바로가기 →</Link>
        </SectionTitle>
        <RequestStatus state={posts}><PostList compact posts={posts.data?.items || []} /></RequestStatus>
      </section>
    </div>
  )
}
