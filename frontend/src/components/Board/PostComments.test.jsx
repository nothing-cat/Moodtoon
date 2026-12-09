import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import PostComments from './PostComments.jsx'
import { fetchPostComments } from '../../services/postCommentApi.js'

vi.mock('../../context/AuthContext.jsx', () => ({ useAuth: () => ({ currentUser: null }) }))
vi.mock('../../services/postCommentApi.js', () => ({
  fetchPostComments: vi.fn(), createPostComment: vi.fn(), deletePostComment: vi.fn(), updatePostComment: vi.fn(),
}))
beforeEach(() => vi.resetAllMocks())
afterEach(cleanup)

it('등록순과 최신순을 전환하되 API를 다시 호출하거나 원본을 변경하지 않는다', async () => {
  const response = [
    { id: 1, content: '최근 댓글', createdAt: '2026-12-09T00:00:00Z', username: '독자' },
    { id: 3, content: '이전 댓글', createdAt: '2026-12-08T00:00:00Z', username: '독자' },
  ]
  fetchPostComments.mockResolvedValueOnce(response)
  render(<MemoryRouter><PostComments postId={1} /></MemoryRouter>)
  await screen.findByText('최근 댓글')
  const texts = () => screen.getAllByRole('article').map(el => el.querySelector('p').textContent)
  expect(texts()).toEqual(['이전 댓글', '최근 댓글'])
  fireEvent.click(screen.getByRole('button', { name: '최신순' }))
  expect(texts()).toEqual(['최근 댓글', '이전 댓글'])
  expect(screen.getByRole('button', { name: '최신순' }).getAttribute('aria-pressed')).toBe('true')
  expect(fetchPostComments).toHaveBeenCalledTimes(1)
  expect(response.map(item => item.id)).toEqual([1, 3])
})
