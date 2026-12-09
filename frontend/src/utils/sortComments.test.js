import { expect, it } from 'vitest'
import { sortComments } from './sortComments.js'

it('같은 시각은 ID로 고정하고 인기 동률은 최신순으로 정렬한다', () => {
  const list = [2, 3, 1].map(id => ({ id, createdAt: '2026-12-09T00:00:00Z', empathyCount: id === 1 ? 5 : 2 }))
  expect(sortComments(list, 'latest').map(x => x.id)).toEqual([3, 2, 1])
  expect(sortComments(list, 'oldest').map(x => x.id)).toEqual([1, 2, 3])
  expect(sortComments(list, 'popular').map(x => x.id)).toEqual([1, 3, 2])
})

it('누락·잘못된 날짜가 있어도 최신 유효 댓글을 먼저 보여준다', () => {
  const list = [{ id: 3, createdAt: 'invalid' }, { id: 2 }, { id: 1, createdAt: '2026-12-09T00:00:00Z' }]
  expect(sortComments(list, 'latest').map(x => x.id)).toEqual([1, 3, 2])
})
