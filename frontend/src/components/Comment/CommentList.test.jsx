import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { act, cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import CommentList from './CommentList.jsx'
import { fetchComments } from '../../services/commentApi.js'

const auth = vi.hoisted(() => ({ currentUser: null }))
vi.mock('../../context/AuthContext.jsx', () => ({ useAuth: () => auth }))
vi.mock('../../services/commentApi.js', () => ({
  fetchComments: vi.fn(), createComment: vi.fn(), updateComment: vi.fn(),
  deleteComment: vi.fn(), setCommentLike: vi.fn(),
}))

const comment = text => ({
  id: 1, webtoonId: 'a', userId: 'author', username: '독자', text,
  empathyCount: 0, isLiked: false, createdAt: '2026-12-09T00:00:00Z',
})
const page = id => <MemoryRouter><CommentList webtoonId={id} /></MemoryRouter>

beforeEach(() => {
  vi.resetAllMocks()
  auth.currentUser = null
  vi.spyOn(window, 'alert').mockImplementation(() => {})
})
afterEach(cleanup)

describe('작품 댓글 조회', () => {
  it('실패를 빈 결과로 표시하지 않고 같은 작품을 재조회할 수 있다', async () => {
    fetchComments.mockRejectedValueOnce(new Error('네트워크 오류'))
      .mockResolvedValueOnce([comment('재시도 성공')])
    render(page('a'))
    expect((await screen.findByRole('alert')).textContent).toContain('댓글을 불러오지 못했어요')
    expect(screen.queryByText('아직 작성된 댓글이 없습니다.')).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: '댓글 다시 불러오기' }))
    expect(await screen.findByText('재시도 성공')).toBeTruthy()
    expect(fetchComments.mock.calls).toEqual([['a'], ['a']])
    expect(screen.queryByRole('alert')).toBeNull()
  })

  it('성공한 빈 응답에만 빈 결과를 표시한다', async () => {
    fetchComments.mockResolvedValueOnce([])
    render(page('a'))
    expect(await screen.findByText('아직 작성된 댓글이 없습니다.')).toBeTruthy()
    expect(screen.queryByRole('alert')).toBeNull()
  })

  it('다른 작품 조회가 실패해도 이전 작품 댓글을 남기지 않는다', async () => {
    fetchComments.mockResolvedValueOnce([comment('이전 작품 댓글')])
      .mockRejectedValueOnce(new Error('조회 실패'))
    const view = render(page('a'))
    await screen.findByText('이전 작품 댓글')
    view.rerender(page('b'))
    expect(screen.queryByText('이전 작품 댓글')).toBeNull()
    await screen.findByRole('alert')
    expect(screen.queryByText('이전 작품 댓글')).toBeNull()
  })

  it('이전 작품의 늦은 응답이 현재 작품을 덮어쓰지 않는다', async () => {
    let finishOldRequest
    fetchComments.mockImplementationOnce(() => new Promise(resolve => { finishOldRequest = resolve }))
      .mockResolvedValueOnce([comment('현재 작품 댓글')])
    const view = render(page('a'))
    await act(async () => {})
    view.rerender(page('b'))
    await screen.findByText('현재 작품 댓글')
    await act(async () => { finishOldRequest([comment('늦게 도착한 댓글')]) })
    expect(screen.queryByText('늦게 도착한 댓글')).toBeNull()
    expect(screen.getByText('현재 작품 댓글')).toBeTruthy()
  })

  it('사용자가 바뀌면 이전 사용자의 댓글 반응 상태를 재사용하지 않는다', async () => {
    auth.currentUser = { id: 'first' }
    fetchComments.mockResolvedValueOnce([comment('첫 계정 조회')])
      .mockResolvedValueOnce([comment('다른 계정 조회')])
    const view = render(page('a'))
    await screen.findByText('첫 계정 조회')
    auth.currentUser = { id: 'second' }
    view.rerender(page('a'))
    expect(screen.queryByText('첫 계정 조회')).toBeNull()
    expect(await screen.findByText('다른 계정 조회')).toBeTruthy()
    expect(fetchComments).toHaveBeenCalledTimes(2)
  })
})
