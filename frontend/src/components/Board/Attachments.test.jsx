import { useState } from 'react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import ReviewWebtoonPicker from './ReviewWebtoonPicker.jsx'
import PostImagePicker from './PostImagePicker.jsx'
import { searchWebtoons, fetchWebtoonById } from '../../services/webtoonApi.js'
vi.mock('../../services/webtoonApi.js', () => ({ searchWebtoons: vi.fn(), fetchWebtoonById: vi.fn() }))
beforeEach(() => {
  vi.clearAllMocks()
  URL.createObjectURL = vi.fn(() => 'blob:preview')
  URL.revokeObjectURL = vi.fn()
})
afterEach(cleanup)
it('검색 후 작품을 연결하고 Enter 검색이 글 제출을 일으키지 않는다', async () => {
  searchWebtoons.mockResolvedValue([{ id: 'work1', title: '테스트 웹툰', storyWriter: '작가' }])
  fetchWebtoonById.mockResolvedValue({ id: 'work1', title: '테스트 웹툰' })
  const submit = vi.fn(event => event.preventDefault())
  function Form() {
    const [id, setId] = useState('')
    return <form onSubmit={submit}><ReviewWebtoonPicker webtoonId={id} onSelect={setId} /></form>
  }
  render(<Form />)
  expect(searchWebtoons).not.toHaveBeenCalled()
  fireEvent.change(screen.getByLabelText('리뷰할 작품 검색'), { target: { value: '테스트' } })
  fireEvent.keyDown(screen.getByLabelText('리뷰할 작품 검색'), { key: 'Enter' })
  fireEvent.click(await screen.findByRole('button', { name: /테스트 웹툰/ }))
  await waitFor(() => expect(fetchWebtoonById).toHaveBeenCalledWith('work1'))
  expect(screen.getByText('선택한 작품')).toBeTruthy()
  expect(submit).not.toHaveBeenCalled()
  fireEvent.click(screen.getByText('연결 해제'))
  expect(screen.queryByText('선택한 작품')).toBeNull()
})
it('이미지 미리보기와 제거, 기존 이미지 포함 개수 제한을 제공한다', () => {
  function Picker() {
    const [files, setFiles] = useState([])
    const [existing, setExisting] = useState([{ id: 'old', url: '/api/posts/1/images/old' }])
    return <PostImagePicker existing={existing} files={files} onExistingChange={setExisting} onFilesChange={setFiles} />
  }
  render(<Picker />)
  const file = new File(['png'], 'test.png', { type: 'image/png' })
  fireEvent.change(screen.getByLabelText('게시글 이미지 선택'), { target: { files: [file] } })
  expect(screen.getByAltText('test.png 미리보기')).toBeTruthy()
  fireEvent.change(screen.getByLabelText('게시글 이미지 선택'), { target: { files: [file, file] } })
  expect(screen.getByRole('alert').textContent).toContain('최대 3장')
  fireEvent.click(screen.getByLabelText('새 이미지 1 제거'))
  expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:preview')
  fireEvent.click(screen.getByLabelText('기존 이미지 1 제거'))
  expect(screen.queryByAltText('기존 첨부 이미지 1')).toBeNull()
})
it('지원하지 않는 파일은 선택 목록에 추가하지 않는다', () => {
  const change = vi.fn()
  render(<PostImagePicker existing={[]} files={[]} onExistingChange={vi.fn()} onFilesChange={change} />)
  fireEvent.change(screen.getByLabelText('게시글 이미지 선택'), { target: { files: [new File(['text'], 'file.svg', { type: 'image/svg+xml' })] } })
  expect(screen.getByRole('alert').textContent).toContain('JPG 또는 PNG')
  expect(change).not.toHaveBeenCalled()
})
