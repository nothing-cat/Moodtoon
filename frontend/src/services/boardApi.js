import { setReaction, resourcePath, request, query } from './apiClient.js'

const postPath = id => resourcePath('/posts', id)

export const fetchPostPage = (filters = {}) => request('/posts/page' + query(filters))
export const fetchPost = id => request(postPath(id))
export const recordPostView = id => request(postPath(id) + '/views', 'POST')
function postBody(body, images) {
  if (!images.length) return body
  const form = new FormData()
  form.append('post', new Blob([JSON.stringify(body)], { type: 'application/json' }))
  images.forEach(file => form.append('images', file))
  return form
}
export const createPost = (body, images = []) => request('/posts', 'POST', postBody(body, images))
export const updatePost = (id, body, images = []) => request(postPath(id), 'PUT', postBody(body, images))
export const deletePost = id => request(postPath(id), 'DELETE')
export const setPostLike = (id, liked) => setReaction(postPath(id) + '/like', liked)
