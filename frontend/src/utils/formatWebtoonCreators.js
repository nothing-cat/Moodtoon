export function formatWebtoonCreators({ storyWriter, pictureWriter }) {
  const names = [storyWriter, pictureWriter].map(name => name?.trim()).filter(Boolean)
  return [...new Set(names)].join(' · ') || '정보 없음'
}
