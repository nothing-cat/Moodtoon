import { expect, it } from 'vitest'
import { insertImageMarkers, remapImageMarkers, splitPostContent } from './postContent.js'

it('커서 위치에 사진을 넣어 글-사진-글 순서를 유지한다', () => {
  const inserted = insertImageMarkers('앞글뒷글', 2, 2, [0])
  expect(inserted.content).toBe('앞글\n[사진 1]\n뒷글')
  expect(inserted.caret).toBe('앞글\n[사진 1]\n'.length)
  const image = { id: 'a' }
  expect(splitPostContent(inserted.content, [image])).toEqual([
    { text: '앞글\n' }, { image, index: 0 }, { text: '\n뒷글' },
  ])
})
it('사진 삭제 시 해당 배치만 없애고 남은 사진 번호를 함께 바꾼다', () => {
  const first = {}, second = {}, third = {}
  const content = '앞[사진 1]중간[사진 2]뒤[사진 3]끝'
  expect(remapImageMarkers(content, [first, second, third], [second, third]))
    .toBe('앞중간[사진 1]뒤[사진 2]끝')
})
it('연결할 사진이 없는 표시와 HTML은 원문 텍스트로 유지한다', () => {
  const content = '<script>alert(1)</script>[사진 1]'
  expect(splitPostContent(content)).toEqual([{ text: content }])
})
