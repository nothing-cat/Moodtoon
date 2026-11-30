import {Link} from 'react-router-dom'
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
import './Home.css'

function HomeBanner({banner}) {
  const image = <img className="home-banner-image" src={banner.imageUrl} alt={banner.altText} />
  return banner.linkUrl ? <a href={banner.linkUrl}>{image}</a> : image
}
export default function Home() {
  const { currentUser } = useAuth()
  const banner = useData(() => request('/banner'), 'home-banner')
  // 섹션별로 조회해서 게시판 요청이 실패해도 인기 웹툰은 표시할 수 있습니다.
  const favorites = useData(fetchFavorites, currentUser ? 'favorites:' + currentUser.id : null, [])
  const popular = useData(() => fetchPopularWebtoons({ size: 4 }), 'popular-webtoons', [])
  const posts = useData(() => fetchPostPage({ popular: true, excludeNotices: true, size: 2 }), 'popular-posts')

  return (
    <div className="page">
      {banner.data ? <HomeBanner banner={banner.data} /> : (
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
          <RequestStatus state={favorites}><WebtoonGrid webtoons={(favorites.data || []).slice(0, 4)} /></RequestStatus>
        </section>
      )}
      <section>
        <SectionTitle title="인기 웹툰" eyebrow="좋아요 수 기준">
          <Link className="text-link" to="/explore?popular=true">전체 보기 →</Link>
        </SectionTitle>
        <RequestStatus state={popular}><WebtoonGrid ranked webtoons={(popular.data || []).slice(0, 4)} /></RequestStatus>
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
