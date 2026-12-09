import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { createMemoryRouter, Link, Route, RouterProvider, Routes } from 'react-router-dom'
import { PostEditor } from './PostEditor.jsx'
import { createPost } from '../../services/boardApi.js'

vi.mock('../../context/AuthContext.jsx', () => ({ useAuth: () => ({ currentUser: { id: 'author', role: 'USER' }, isLoading: false }) }))
vi.mock('../../services/boardApi.js', () => ({ createPost: vi.fn(), updatePost: vi.fn(), fetchPost: vi.fn() }))
// Navigation/unsaved-state tests isolate the editor; real paste/undo tests live with RichPostEditor.
vi.mock('../../components/Board/RichPostEditor.jsx', async () => {
  const { useState } = await import('react')
  return { default: function EditorStub({ onChange }) {
    const [text, setText] = useState('')
    return <textarea aria-label="본문" value={text} onChange={event => { setText(event.target.value); onChange({ content: event.target.value, retainedImages: [], imageFiles: [] }) }} />
  } }
})

// jsdom에는 브라우저의 native dialog 열기/닫기가 구현되어 있지 않습니다.
HTMLDialogElement.prototype.showModal = function () { this.setAttribute('open', '') }
HTMLDialogElement.prototype.close = function () { this.removeAttribute('open') }

beforeEach(() => {
  vi.resetAllMocks()
  vi.spyOn(HTMLDialogElement.prototype, 'showModal').mockImplementation(function () { this.setAttribute('open', '') })
  vi.spyOn(HTMLDialogElement.prototype, 'close').mockImplementation(function () { this.removeAttribute('open') })
})
afterEach(cleanup)

function setup() {
  const router = createMemoryRouter([{ path: '*', element: <>
    <Link to="/board">상단 게시판</Link>
    <Routes>
      <Route path="/board/write" element={<PostEditor params={new URLSearchParams()} />} />
      <Route path="/board" element={<h1>목록 도착</h1>} />
    </Routes>
  </> }], { initialEntries: ['/board', '/board/write'], initialIndex: 1 })
  render(<RouterProvider router={router} />)
  return router
}
function fill() {
  fireEvent.change(screen.getByLabelText('제목'), { target: { value: '작성한 제목' } })
  fireEvent.change(screen.getByLabelText('본문'), { target: { value: '보존할 내용' } })
}

describe('글 작성 중 이탈 보호', () => {
  it('변경 없는 폼은 확인 없이 취소한다', async () => {
    setup()
    fireEvent.click(screen.getByText('취소'))
    expect(await screen.findByText('목록 도착')).toBeTruthy()
  })

  it('메뉴 이동을 막고 계속 작성하거나 내용을 버리고 나갈 수 있다', async () => {
    setup()
    fill()
    fireEvent.click(screen.getByText('상단 게시판'))
    expect(await screen.findByRole('dialog')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: '계속 작성하기' }))
    expect(screen.getByLabelText('본문').value).toBe('보존할 내용')
    fireEvent.click(screen.getByText('취소'))
    fireEvent.click(await screen.findByRole('button', { name: '나가기' }))
    expect(await screen.findByText('목록 도착')).toBeTruthy()
  })

  it('뒤로 가기에도 동일하게 보호하고 취소하면 현재 주소를 유지한다', async () => {
    const router = setup()
    fill()
    await act(async () => { await router.navigate(-1) })
    await screen.findByRole('dialog')
    fireEvent.click(screen.getByRole('button', { name: '계속 작성하기' }))
    expect(router.state.location.pathname).toBe('/board/write')
    expect(screen.getByLabelText('본문').value).toBe('보존할 내용')
  })

  it('입력을 원래대로 돌리면 이탈 안내를 해제한다', async () => {
    setup()
    fireEvent.change(screen.getByLabelText('제목'), { target: { value: '변경' } })
    fireEvent.change(screen.getByLabelText('제목'), { target: { value: '' } })
    fireEvent.click(screen.getByText('취소'))
    expect(await screen.findByText('목록 도착')).toBeTruthy()
  })

  it('저장 실패 후 입력과 이탈 보호를 유지한다', async () => {
    createPost.mockRejectedValueOnce(new Error('저장 실패'))
    setup()
    fill()
    fireEvent.click(screen.getByRole('button', { name: '등록', exact: true }))
    expect((await screen.findByRole('alert')).textContent).toBe('저장 실패')
    expect(screen.getByLabelText('본문').value).toBe('보존할 내용')
    fireEvent.click(screen.getByText('취소'))
    expect(await screen.findByRole('dialog')).toBeTruthy()
  })

  it('저장 성공 후에는 이탈 안내 없이 목록으로 이동한다', async () => {
    createPost.mockResolvedValueOnce({ id: 1 })
    setup()
    fill()
    fireEvent.click(screen.getByRole('button', { name: '등록', exact: true }))
    expect(await screen.findByText('목록 도착')).toBeTruthy()
    expect(createPost).toHaveBeenCalledOnce()
    expect(screen.queryByRole('dialog')).toBeNull()
  })

  it('저장 중 이동과 중복 제출을 막고 성공하면 이동한다', async () => {
    let finish
    createPost.mockImplementationOnce(() => new Promise(resolve => { finish = resolve }))
    setup()
    fill()
    fireEvent.click(screen.getByRole('button', { name: '등록', exact: true }))
    fireEvent.click(screen.getByText('취소'))
    expect((await screen.findByRole('button', { name: '나가기' })).disabled).toBe(true)
    await act(async () => { finish({ id: 1 }) })
    expect(await screen.findByText('목록 도착')).toBeTruthy()
    expect(createPost).toHaveBeenCalledOnce()
  })

  it('새로고침 보호는 수정한 동안만 적용하고 화면 종료 시 해제한다', async () => {
    setup()
    const clean = new Event('beforeunload', { cancelable: true })
    window.dispatchEvent(clean)
    expect(clean.defaultPrevented).toBe(false)
    fill()
    const dirty = new Event('beforeunload', { cancelable: true })
    window.dispatchEvent(dirty)
    expect(dirty.defaultPrevented).toBe(true)
    cleanup()
    await waitFor(() => {
      const exited = new Event('beforeunload', { cancelable: true })
      window.dispatchEvent(exited)
      expect(exited.defaultPrevented).toBe(false)
    })
  })
})
