import { setReaction, resourcePath, request, query } from './apiClient.js'

const postPath = id => resourcePath('/posts', id)

export const fetchPostPage = (filters = {}) => request('/posts/page' + query(filters))
export const fetchPost = id => request(postPath(id))
export const recordPostView = id => request(postPath(id) + '/views', 'POST')
export const createPost = body => request('/posts', 'POST', body)
export const updatePost = (id, body) => request(postPath(id), 'PUT', body)
export const deletePost = id => request(postPath(id), 'DELETE')
export const setPostLike = (id, liked) => setReaction(postPath(id) + '/like', liked)
