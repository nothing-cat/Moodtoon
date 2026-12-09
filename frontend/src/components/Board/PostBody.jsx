import { useEffect, useState } from 'react'
import { apiUrl } from '../../services/apiClient.js'
import { splitPostContent } from '../../utils/postContent.js'
import { readRichDocument } from '../../utils/richPostContent.js'

export function AttachmentImage({ image, index, preview = false, width = 100 }) {
  const [localUrl, setLocalUrl] = useState('')
  useEffect(() => {
    if (!image.file) return
    const url = URL.createObjectURL(image.file)
    setLocalUrl(url)
    return () => URL.revokeObjectURL(url)
  }, [image.file])
  const url = image.file ? localUrl : apiUrl(image.url)
  if (!url) return null
  const picture = <img src={url} alt={`게시글 첨부 이미지 ${index + 1}`} loading="lazy" style={{ width: `${width}%` }} />
  return <figure className="post-inline-image">{preview ? picture : <a href={url} target="_blank" rel="noopener noreferrer" aria-label={`첨부 이미지 ${index + 1} 원본 보기`}>{picture}</a>}</figure>
}

export default function PostBody({ content, images = [], preview = false }) {
  const rich = readRichDocument(content)
  if (rich) return <div className="post-body rich-post-body">{renderRich(rich, images, preview)}</div>
  const parts = splitPostContent(content, images)
  const placed = new Set(parts.filter(part => part.image).map(part => part.index))
  return <div className="post-body">
    {parts.map((part, index) => part.image
      ? <AttachmentImage key={index} image={part.image} index={part.index} preview={preview} />
      : part.text && <p className="body-text" key={index}>{part.text}</p>)}
    {images.some((_, index) => !placed.has(index)) && <div className="post-image-gallery" aria-label="본문 아래 첨부 이미지">
      {images.map((image, index) => !placed.has(index) && <AttachmentImage key={image.id || index} image={image} index={index} preview={preview} />)}
    </div>}
  </div>
}

function renderRich(node, images, preview, key = 'root') {
  const children = node.content?.map((child, index) => renderRich(child, images, preview, key + '-' + index))
  if (node.type === 'text') {
    let text = node.text
    for (const mark of node.marks || []) {
      if (mark.type === 'bold') text = <strong>{text}</strong>
      if (mark.type === 'italic') text = <em>{text}</em>
      if (mark.type === 'strike') text = <s>{text}</s>
      if (mark.type === 'code') text = <code>{text}</code>
    }
    return <span key={key}>{text}</span>
  }
  if (node.type === 'attachment') return images[node.attrs.index] ? <AttachmentImage key={key} image={images[node.attrs.index]} index={node.attrs.index} width={node.attrs.width} preview={preview} /> : null
  if (node.type === 'doc') return children
  if (node.type === 'hardBreak') return <br key={key} />
  if (node.type === 'horizontalRule') return <hr key={key} />
  if (node.type === 'heading') return node.attrs.level === 3 ? <h3 key={key}>{children}</h3> : <h2 key={key}>{children}</h2>
  if (node.type === 'bulletList') return <ul key={key}>{children}</ul>
  if (node.type === 'orderedList') return <ol key={key}>{children}</ol>
  if (node.type === 'listItem') return <li key={key}>{children}</li>
  if (node.type === 'blockquote') return <blockquote key={key}>{children}</blockquote>
  return <p key={key}>{children?.length ? children : <br />}</p>
}
