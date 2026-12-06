import { query, request, resourcePath } from './apiClient.js'

const webtoons = '/admin/webtoons'
const users = '/admin/users'
const kmasImport = webtoons + '/kmas-import'

export const fetchKmasStatus = () => request(kmasImport)
export const startKmasImport = () => request(kmasImport, 'POST')
export const adminWebtoonsPath = filters => webtoons + query(filters)
export const adminMembersPath = filters => users + query(filters)
export const fetchAdminList = path => request(path)
export const deleteAdminWebtoon = id => request(resourcePath(webtoons, id), 'DELETE')
export const updateMemberBlock = (id, input) => request(resourcePath(users, id) + '/block', 'PUT', input)

export function saveAdminWebtoon(id, input) {
  return id == null
    ? request(webtoons, 'POST', input)
    : request(resourcePath(webtoons, id), 'PUT', input)
}
