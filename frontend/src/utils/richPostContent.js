import { splitPostContent } from './postContent.js'

export const RICH_PREFIX = 'MOODTOON_RICH_V1:'
const blocks = new Set(['doc', 'paragraph', 'heading', 'bulletList', 'orderedList', 'listItem', 'blockquote', 'hardBreak', 'horizontalRule'])
const marks = new Set(['bold', 'italic', 'strike', 'code'])

// Keep only supported document data. Never render or persist pasted HTML/URLs.
export function cleanDocument(node, depth = 0) {
  if (!node || depth > 30) return null
  if (node.type === 'text') return { type: 'text', text: String(node.text || ''), ...(node.marks?.length ? { marks: node.marks.filter(mark => marks.has(mark.type)).map(mark => ({ type: mark.type })) } : {}) }
  if (node.type === 'attachment') return { type: 'attachment', attrs: { index: Number(node.attrs?.index), width: [40, 70, 100].includes(node.attrs?.width) ? node.attrs.width : 100 } }
  if (!blocks.has(node.type)) return null
  const result = { type: node.type }
  if (node.type === 'heading') result.attrs = { level: node.attrs?.level === 3 ? 3 : 2 }
  if (node.content) result.content = node.content.map(child => cleanDocument(child, depth + 1)).filter(Boolean)
  return result
}

export function readRichDocument(content) {
  if (!content?.startsWith(RICH_PREFIX)) return null
  try {
    const doc = cleanDocument(JSON.parse(content.slice(RICH_PREFIX.length)))
    return doc?.type === 'doc' ? doc : null
  } catch { return null }
}

export function storedDocument(content = '', images = []) {
  const rich = readRichDocument(content)
  if (rich) return rich
  const parts = splitPostContent(content, images)
  const used = new Set()
  const nodes = parts.flatMap(part => {
    if (part.image) { used.add(part.index); return [{ type: 'attachment', attrs: { index: part.index, width: 100 } }] }
    return part.text ? part.text.split('\n').map(text => ({ type: 'paragraph', ...(text ? { content: [{ type: 'text', text }] } : {}) })) : []
  })
  images.forEach((_, index) => { if (!used.has(index)) nodes.push({ type: 'attachment', attrs: { index, width: 100 } }) })
  return { type: 'doc', content: nodes.length ? nodes : [{ type: 'paragraph' }] }
}

export function meaningfulDocument(doc) {
  return doc?.type === 'attachment' || (doc?.type === 'text' && Boolean(doc.text?.trim())) || Boolean(doc?.content?.some(meaningfulDocument))
}

export function normalizePostContent(content, images) {
  const doc = storedDocument(content, images)
  return meaningfulDocument(doc) ? RICH_PREFIX + JSON.stringify(doc) : ''
}

export function editorDocument(content, attachments) {
  function hydrate(node) {
    if (node.type === 'attachment') {
      const image = attachments[node.attrs.index]
      return image ? { type: 'attachment', attrs: { key: image.key, width: node.attrs.width } } : { type: 'paragraph' }
    }
    return { ...node, ...(node.content ? { content: node.content.map(hydrate) } : {}) }
  }
  return hydrate(storedDocument(content, attachments))
}

export function attachmentKeys(doc) {
  const keys = new Set()
  function visit(node) {
    if (node.type === 'attachment') keys.add(node.attrs.key)
    node.content?.forEach(visit)
  }
  visit(doc)
  return keys
}

export function serializeEditor(doc, inventory) {
  const keys = attachmentKeys(doc)
  // Backend stores retained attachments first, then uploads, regardless of display order.
  const used = inventory.filter(image => keys.has(image.key))
  const ordered = [...used.filter(image => !image.file), ...used.filter(image => image.file)]
  function serialize(node) {
    if (node.type === 'attachment') return { type: 'attachment', attrs: { index: ordered.findIndex(image => image.key === node.attrs.key), width: node.attrs.width } }
    return { ...node, ...(node.content ? { content: node.content.map(serialize) } : {}) }
  }
  const clean = cleanDocument(serialize(doc))
  return {
    content: meaningfulDocument(clean) ? RICH_PREFIX + JSON.stringify(clean) : '',
    retainedImages: ordered.filter(image => !image.file),
    imageFiles: ordered.filter(image => image.file).map(image => image.file),
  }
}

export function validateImageFiles(files, count) {
  if (count + files.length > 3) return '사진은 최대 3장까지 넣을 수 있어요. 기존 사진을 삭제한 뒤 추가해 주세요.'
  if (files.some(file => !['image/jpeg', 'image/png'].includes(file.type))) return 'JPG 또는 PNG 사진만 넣을 수 있어요.'
  if (files.some(file => !file.size || file.size > 2 * 1024 * 1024)) return '사진은 빈 파일이 아닌 장당 2MB 이하 파일이어야 해요.'
  return ''
}
