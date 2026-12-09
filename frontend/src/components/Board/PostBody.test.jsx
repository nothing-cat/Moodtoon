import { afterEach, expect, it } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import PostBody from './PostBody.jsx'
import { RICH_PREFIX } from '../../utils/richPostContent.js'
afterEach(cleanup)
it('서식과 사진 폭을 복원하며 HTML 문자열이나 외부 이미지 URL을 실행하지 않는다', () => {
  const doc = { type: 'doc', content: [
    { type: 'paragraph', content: [{ type: 'text', text: '<img src=x onerror=alert(1)>', marks: [{ type: 'bold' }] }] },
    { type: 'image', attrs: { src: 'https://untrusted.invalid/track' } },
    { type: 'attachment', attrs: { index: 0, width: 70, src: 'https://untrusted.invalid/track' } },
  ] }
  const { container } = render(<PostBody content={RICH_PREFIX + JSON.stringify(doc)} images={[{ id: '1', url: '/safe.png' }]} />)
  expect(container.querySelector('strong').textContent).toBe('<img src=x onerror=alert(1)>')
  expect(screen.getAllByRole('img')).toHaveLength(1)
  expect(screen.getByRole('img').getAttribute('src')).toBe('/safe.png')
  expect(screen.getByRole('img').style.width).toBe('70%')
})

it('글-사진-글-사진을 본문 순서대로 표시하고 중복 하단 첨부를 만들지 않는다', () => {
  const { container } = render(<PostBody content={'첫 글\n[사진 2]\n중간 글\n[사진 1]\n마지막 글'} images={[{ id: '1', url: '/one.png' }, { id: '2', url: '/two.png' }]} />)
  expect([...container.querySelector('.post-body').children].map(node => node.tagName)).toEqual(['P', 'FIGURE', 'P', 'FIGURE', 'P'])
  expect(screen.getAllByRole('img').map(img => img.getAttribute('src'))).toEqual(['/two.png', '/one.png'])
  expect(screen.queryByLabelText('본문 아래 첨부 이미지')).toBeNull()
})
it('기존 게시글은 텍스트 아래에 첨부 사진을 표시한다', () => {
  render(<PostBody content="이전 게시글" images={[{ id: '1', url: '/one.png' }]} />)
  expect(screen.getByText('이전 게시글')).toBeTruthy()
  expect(screen.getByLabelText('본문 아래 첨부 이미지')).toBeTruthy()
})
