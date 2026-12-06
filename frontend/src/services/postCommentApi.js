import { resourcePath, request } from './apiClient.js'

const postCommentsPath = postId => resourcePath('/posts', postId) + '/comments'
const postCommentPath = commentId => resourcePath('/post-comments', commentId)

export const fetchPostComments = postId => request(postCommentsPath(postId))
export const createPostComment = (postId, content) => request(postCommentsPath(postId), 'POST', { content })
export const updatePostComment = (commentId, content) => request(postCommentPath(commentId), 'PUT', { content })
export const deletePostComment = commentId => request(postCommentPath(commentId), 'DELETE')
