const markerPattern = () => /\[사진 ([1-3])\]/g

export const imageMarker = index => `[사진 ${index + 1}]`

// Only attachment references are interpreted; HTML remains ordinary text.
export function splitPostContent(content = '', images = []) {
  const parts = []
  let start = 0
  for (const match of content.matchAll(markerPattern())) {
    const index = Number(match[1]) - 1
    if (!images[index]) continue
    parts.push({ text: content.slice(start, match.index) })
    parts.push({ image: images[index], index })
    start = match.index + match[0].length
  }
  parts.push({ text: content.slice(start) })
  return parts
}

export function remapImageMarkers(content, previous, next) {
  return content.replace(markerPattern(), (marker, number) => {
    const item = previous[Number(number) - 1]
    if (!item) return marker
    const index = next.indexOf(item)
    return index < 0 ? '' : imageMarker(index)
  })
}

export function insertImageMarkers(content, start, end, indexes) {
  const before = content.slice(0, start)
  const after = content.slice(end)
  const insertion = (before && !before.endsWith('\n') ? '\n' : '') + indexes.map(imageMarker).join('\n') + '\n'
  return { content: before + insertion + after, caret: before.length + insertion.length }
}
