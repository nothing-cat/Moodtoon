import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import RichPostEditor from './RichPostEditor.jsx'
import { readRichDocument } from '../../utils/richPostContent.js'

beforeEach(() => {
  URL.createObjectURL = vi.fn(() => 'blob:picture')
  URL.revokeObjectURL = vi.fn()
  Range.prototype.getClientRects = () => []
  Range.prototype.getBoundingClientRect = () => ({ top: 0, left: 0, bottom: 0, right: 0, width: 0, height: 0 })
  HTMLElement.prototype.getClientRects = () => []
})
afterEach(cleanup)
it('본문에 이미지를 붙여넣고 삭제·되돌리기해도 원본 파일을 유지한다', async () => {
  const changed = vi.fn()
  render(<RichPostEditor initialContent="첫 글" onChange={changed} />)
  const file = new File(['image'], 'clipboard.png', { type: 'image/png' })
  fireEvent.paste(screen.getByRole('textbox', { name: '본문' }), { clipboardData: { files: [file], getData: () => '', types: ['Files'] } })
  expect(await screen.findByAltText('본문 사진')).toBeTruthy()
  await waitFor(() => expect(changed).toHaveBeenCalled())
  expect(changed.mock.lastCall[0].imageFiles).toEqual([file])
  expect(readRichDocument(changed.mock.lastCall[0].content).content.some(node => node.type === 'attachment')).toBe(true)
  fireEvent.click(screen.getByRole('button', { name: '사진 삭제' }))
  await waitFor(() => expect(changed.mock.lastCall[0].imageFiles).toEqual([]))
  fireEvent.click(screen.getByRole('button', { name: '되돌리기' }))
  expect(await screen.findByAltText('본문 사진')).toBeTruthy()
  expect(changed.mock.lastCall[0].imageFiles).toEqual([file])
})
it('잘못된 붙여넣기 파일은 본문에 추가하지 않는다', () => {
  const changed = vi.fn()
  render(<RichPostEditor initialContent="" onChange={changed} />)
  fireEvent.paste(screen.getByRole('textbox', { name: '본문' }), { clipboardData: { files: [new File(['x'], 'bad.svg', { type: 'image/svg+xml' })], getData: () => '', types: ['Files'] } })
  expect(screen.getByRole('alert').textContent).toContain('JPG')
  expect(screen.queryByAltText('본문 사진')).toBeNull()
  expect(changed).not.toHaveBeenCalled()
})

it('파일 끌어놓기도 같은 저장 경로로 처리한다', async () => {
  const changed = vi.fn()
  render(<RichPostEditor initialContent="" onChange={changed} />)
  const body = screen.getByRole('textbox', { name: '본문' })
  document.elementFromPoint = () => body
  const file = new File(['image'], 'drop.png', { type: 'image/png' })
  fireEvent.drop(body, { clientX: 0, clientY: 0, dataTransfer: { files: [file], getData: () => '', types: ['Files'] } })
  expect(await screen.findByAltText('본문 사진')).toBeTruthy()
  expect(changed.mock.lastCall[0].imageFiles).toEqual([file])
})
