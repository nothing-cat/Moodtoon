import {useLayoutEffect, useState} from 'react'
import {useLocation, useNavigationType, useSearchParams} from 'react-router-dom'
import {useData} from '../../hooks/useData.js'
import {useAuth} from '../../context/AuthContext.jsx'
import {fetchGenres,fetchPlatforms,fetchWebtoonPage} from '../../services/webtoonApi.js'
import {popularGenres} from '../../services/popularGenres.js'
import FilterPanel from '../../components/FilterPanel/FilterPanel.jsx'
import SearchBar from '../../components/SearchBar/SearchBar.jsx'
import WebtoonGrid from '../../components/Webtoon/WebtoonGrid.jsx'
import Button from '../../components/ui/Button.jsx'
import SectionTitle from '../../components/ui/SectionTitle.jsx'
import RequestStatus from '../../components/ui/RequestStatus.jsx'
import './Explore.css'

const PAGE_SIZE = 24
const LOOKUP_MAX_AGE = 10 * 60_000
const SEARCH_MAX_AGE = 60_000
const POPULAR_MAX_AGE = 30_000
const savedExploreViews = new Map()

export default function Explore() {
  const {currentUser, isLoading} = useAuth()
  const {key: locationKey} = useLocation()
  const navigationType = useNavigationType()
  const [params, setParams] = useSearchParams()
  // 주소에 검색 조건을 담아 헤더 검색, 장르 순위, 뒤로 가기가 같은 화면을 사용하게 합니다.
  const keyword = params.get('keyword') || ''
  const genre = params.get('genre') || ''
  const platform = params.get('platform') || ''
  const popular = params.get('popular') === 'true'
  const useGenreGroups = popular && !genre
  const genreGroup = useGenreGroups ? popularGenres.find(item => item.id === params.get('genreGroup')) : undefined
  const rawPage = Number(params.get('page') || 1)
  const page = Number.isInteger(rawPage) && rawPage > 0 && rawPage <= 2147483647 ? rawPage : 1

  const [input, setInput] = useState(null)
  const savedView = navigationType === 'POP' ? savedExploreViews.get(locationKey) : undefined
  const [showFilters, setShowFilters] = useState(savedView?.showFilters ?? true)
  const genres = useData(fetchGenres, 'genres', [], 0, LOOKUP_MAX_AGE)
  const platforms = useData(fetchPlatforms, 'platforms', [], 0, LOOKUP_MAX_AGE)
  const filters = { keyword, genre, genreGroup: genreGroup?.id, platform, popular, page, size: PAGE_SIZE }
  const listKey = isLoading ? null : 'explore:' + JSON.stringify([currentUser?.id ?? null, filters])
  const list = useData(() => fetchWebtoonPage(filters), listKey, null, 0,
    popular ? POPULAR_MAX_AGE : SEARCH_MAX_AGE)

  const loading = isLoading || list.loading || (!list.error && showFilters && (genres.loading || platforms.loading))

  useLayoutEffect(() => {
    if (!savedView || loading) return

    savedExploreViews.delete(locationKey)
    if (!list.error) window.scrollTo({ top: savedView.top, left: 0, behavior: 'instant' })
  }, [locationKey, savedView, loading, list.error])

  function rememberScrollPosition(event) {
    if (event.defaultPrevented || event.button !== 0 || event.metaKey ||
        event.altKey || event.ctrlKey || event.shiftKey) return

    savedExploreViews.set(locationKey, { top: window.scrollY, showFilters })
  }

  function changeFilters(values) {
    // 검색이나 필터를 바꿀 때는 1페이지로 돌아갑니다.
    const next = { ...Object.fromEntries(params), page: '', ...values }
    setParams(Object.fromEntries(Object.entries(next).filter(([, value]) => value)))
  }

  function search() {
    changeFilters({ keyword: (input ?? keyword).trim() })
    setInput(null)
  }

  const genreName = genreGroup?.name || (genres.data || []).find(item => item.id === genre)?.name
  const heading = popular ? (genreName || '전체') + ' 인기 웹툰' : '웹툰 탐색'
  const totalPages = list.data?.totalPages || 0
  const hasFilters = Boolean(keyword || genre || genreGroup || platform)
  const resultsTitle = list.data ? list.data.totalCount.toLocaleString() + '개의 웹툰' : '웹툰 목록'

  return (
    <div className="page">
      <div className="card page-heading">
        <h1>{heading}</h1>
        <p>{popular ? '좋아요 수가 많은 작품부터 표시합니다.' : '작품명, 작가를 검색하고 장르와 플랫폼으로 원하는 웹툰을 찾아보세요.'}</p>
      </div>
      <SectionTitle title="통합 검색" />
      <section className="explore-toolbar">
        <SearchBar keyword={input ?? keyword} onKeywordChange={setInput} onEnter={search} />
        <Button variant="outline" size="medium" onClick={() => setShowFilters(value => !value)}>필터</Button>
        <Button onClick={search}>검색</Button>
      </section>
      {showFilters && (
        <FilterPanel filters={{ genre: useGenreGroups ? genreGroup?.id || '' : genre, platform }}
          genres={useGenreGroups ? popularGenres : genres.data || []} platforms={platforms.data || []}
          onChange={useGenreGroups ? ({genre: group, platform}) => changeFilters({genreGroup: group, platform}) : changeFilters} />
      )}
      <section>
        <SectionTitle title={resultsTitle} compact />
        <RequestStatus state={{...list, loading: isLoading || list.loading}}
          loadingMessage="웹툰을 불러오는 중이에요." errorMessage="웹툰 목록을 불러오지 못했어요.">
          <WebtoonGrid ranked={popular} rankOffset={(page - 1) * PAGE_SIZE}
            emptyMessage={list.data?.totalCount > 0 ? '이 페이지에 웹툰이 없어요.' :
              hasFilters ? '검색 조건에 맞는 웹툰이 없어요.' : undefined}
            webtoons={list.data?.items || []} onOpenWebtoon={rememberScrollPosition} />
          {(totalPages > 1 || page > 1) && (
            <nav className="webtoon-pagination" aria-label="검색 결과 페이지">
              <button disabled={page <= 1} onClick={() => changeFilters({ page: String(page - 1) })}>이전</button>
              <span>{page} / {Math.max(1, totalPages)}</span>
              <button disabled={page >= totalPages} onClick={() => changeFilters({ page: String(page + 1) })}>다음</button>
            </nav>
          )}
        </RequestStatus>
      </section>
    </div>
  )
}
