import { setReaction, resourcePath, request } from './apiClient.js'

const webtoonCommentsPath = webtoonId => resourcePath('/webtoons', webtoonId) + '/comments'
const commentPath = commentId => resourcePath('/comments', commentId)

export const fetchComments = webtoonId => request(webtoonCommentsPath(webtoonId))
export const createComment = (webtoonId, text) => request(webtoonCommentsPath(webtoonId), 'POST', { text })
export const updateComment = (commentId, text) => request(commentPath(commentId), 'PUT', { text })
export const deleteComment = commentId => request(commentPath(commentId), 'DELETE')
export const setCommentLike = (commentId, liked) => setReaction(commentPath(commentId) + '/like', liked)
