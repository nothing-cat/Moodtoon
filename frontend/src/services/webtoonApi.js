import { resourcePath, request, query } from './apiClient.js'

const webtoonPath = id => resourcePath('/webtoons', id)

export const searchWebtoons = (filters = {}) => request('/webtoons' + query(filters))
export const fetchPopularWebtoons = async (filters = {}) => {
  const webtoons = await request('/webtoons/popular' + query(filters))
  return webtoons
    .filter(webtoon => webtoon.likeCount > 0)
    .sort((a, b) => b.likeCount - a.likeCount || String(a.id).localeCompare(String(b.id)))
}
export const fetchWebtoonById = id => request(webtoonPath(id))
export const fetchReviews = id => request(webtoonPath(id) + '/reviews')
export const fetchAlsoLikedWebtoons = id => request(webtoonPath(id) + '/also-liked')
export const fetchGenres = () => request('/genres')
export const fetchPlatforms = () => request('/platforms')

export const fetchWebtoonPage = (filters = {}) => request('/webtoons/page' + query(filters))
