import { resourcePath, setReaction } from './apiClient.js'
import { invalidateExploreResponses } from './responseCache.js'

export async function setFavorite(id, liked) {
  const result = await setReaction(resourcePath('/webtoons', id) + '/favorite', liked)
  invalidateExploreResponses()
  return result
}
