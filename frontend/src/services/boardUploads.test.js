import { afterEach, expect, it, vi } from 'vitest'
import { createPost, updatePost } from './boardApi.js'
afterEach(() => vi.unstubAllGlobals())
it('파일 전송은 multipart 경계를 브라우저에 맡기고 CSRF 토큰을 유지한다', async () => {
  const fetchMock = vi.fn().mockResolvedValueOnce({ ok: true, json: async () => ({ headerName: 'X-CSRF-TOKEN', token: 'token' }) })
    .mockResolvedValueOnce({ ok: true, status: 201, json: async () => ({ id: 1 }) })
  vi.stubGlobal('fetch', fetchMock)
  const file = new File(['png'], 'test.png', { type: 'image/png' })
  await createPost({ title: '리뷰', webtoonId: '1' }, [file])
  const options = fetchMock.mock.calls[1][1]
  expect(options.body).toBeInstanceOf(FormData)
  expect(options.body.getAll('images')).toHaveLength(1)
  expect(options.headers.has('Content-Type')).toBe(false)
  expect(options.headers.get('X-CSRF-TOKEN')).toBe('token')
})
it('파일 없이 수정해도 이미지 삭제 목록을 JSON으로 전송한다', async () => {
  const fetchMock = vi.fn().mockResolvedValueOnce({ ok: true, json: async () => ({ headerName: 'X-CSRF-TOKEN', token: 'token' }) })
    .mockResolvedValueOnce({ ok: true, status: 200, json: async () => ({ id: 1 }) })
  vi.stubGlobal('fetch', fetchMock)
  await updatePost(1, { title: '수정', retainedImageIds: [] })
  expect(JSON.parse(fetchMock.mock.calls[1][1].body).retainedImageIds).toEqual([])
})
