import {request} from './apiClient.js'
import {invalidateExploreResponses} from './responseCache.js'

export async function setFavorite(id, liked) {
  const result = await request('/webtoons/' + encodeURIComponent(id) + '/favorite', liked ? 'POST' : 'DELETE')
  invalidateExploreResponses()
  return result
}
