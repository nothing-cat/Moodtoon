import { expect, it } from 'vitest'
import { editorDocument, normalizePostContent, readRichDocument, serializeEditor, validateImageFiles } from './richPostContent.js'

it('기존 글과 사진 배치를 편집 문서로 복원하고 안전하게 저장한다', () => {
  const images = [{ id: 'a', key: 'a', url: '/a' }, { id: 'b', key: 'b', url: '/b' }]
  const doc = editorDocument('앞[사진 2]중간[사진 1]뒤', images)
  const saved = serializeEditor(doc, images)
  expect(saved.retainedImages.map(image => image.id)).toEqual(['a', 'b'])
  expect(readRichDocument(saved.content).content.filter(node => node.type === 'attachment').map(node => node.attrs.index)).toEqual([1, 0])
  expect(saved.content).not.toContain('/a')
})
it('새 사진을 기존 사진 앞에 배치해도 서버 첨부 순서와 맞춰 참조한다', () => {
  const file = new File(['x'], 'a.png', { type: 'image/png' })
  const inventory = [{ key: 'old', id: 'old' }, { key: 'new', file, preview: 'blob:secret' }]
  const doc = { type: 'doc', content: [{ type: 'attachment', attrs: { key: 'new', width: 70 } }, { type: 'attachment', attrs: { key: 'old', width: 100 } }] }
  const result = serializeEditor(doc, inventory)
  expect(readRichDocument(result.content).content.map(node => node.attrs.index)).toEqual([1, 0])
  expect(result.content).not.toContain('blob:')
  expect(result.imageFiles).toEqual([file])
  doc.content.pop()
  expect(serializeEditor(doc, inventory).retainedImages).toEqual([])
})
it('빈 서식은 본문으로 취급하지 않고 외부 URL과 실행 속성은 제거한다', () => {
  expect(normalizePostContent('', [])).toBe('')
  const doc = { type: 'doc', content: [{ type: 'paragraph', content: [{ type: 'text', text: '<script>alert(1)</script>', marks: [{ type: 'link', attrs: { href: 'javascript:x' } }, { type: 'bold' }] }] }] }
  const saved = serializeEditor(doc, [])
  expect(saved.content).not.toContain('javascript:')
  expect(readRichDocument(saved.content).content[0].content[0].marks).toEqual([{ type: 'bold' }])
})
it('붙여넣기와 파일 선택에 동일한 파일 제한을 적용한다', () => {
  const file = new File(['x'], 'a.png', { type: 'image/png' })
  expect(validateImageFiles([file], 2)).toBe('')
  expect(validateImageFiles([file], 3)).toContain('최대 3장')
  expect(validateImageFiles([new File(['svg'], 'a.svg', { type: 'image/svg+xml' })], 0)).toContain('JPG')
})
