import { useEffect, useRef, useState } from 'react'
import { Node } from '@tiptap/core'
import { EditorContent, NodeViewWrapper, ReactNodeViewRenderer, useEditor } from '@tiptap/react'
import StarterKit from '@tiptap/starter-kit'
import { closeHistory } from '@tiptap/pm/history'
import { apiUrl } from '../../services/apiClient.js'
import { attachmentKeys, editorDocument, serializeEditor, validateImageFiles } from '../../utils/richPostContent.js'

function PictureNode({ node, extension, updateAttributes, deleteNode, editor }) {
  const image = extension.options.inventory.current.find(item => item.key === node.attrs.key)
  return <NodeViewWrapper className="rich-picture" data-drag-handle contentEditable={false}>
    {image && <img src={image.preview || apiUrl(image.url)} alt="본문 사진" style={{ width: `${node.attrs.width}%` }} />}
    {editor.isEditable && <div className="rich-picture-controls">
      <span>사진을 끌어서 이동</span>
      {[40, 70, 100].map(width => <button type="button" key={width} aria-label={`사진 너비 ${width}%`} aria-pressed={node.attrs.width === width} onClick={() => { if (editor.isEditable) updateAttributes({ width }) }}>{width}%</button>)}
      <button type="button" onClick={() => { if (!editor.isEditable) return; editor.view.dispatch(closeHistory(editor.state.tr)); deleteNode() }}>사진 삭제</button>
    </div>}
  </NodeViewWrapper>
}

const Attachment = Node.create({
  name: 'attachment', group: 'block', atom: true, draggable: true,
  addOptions() { return { inventory: { current: [] } } },
  addAttributes() { return { key: { default: '' }, width: { default: 100 } } },
  parseHTML() {
    return [{ tag: 'div[data-post-attachment]', getAttrs: element => {
      const key = element.getAttribute('data-post-attachment')
      return this.options.inventory.current.some(item => item.key === key) ? { key, width: 100 } : false
    } }]
  },
  renderHTML({ node }) { return ['div', { 'data-post-attachment': node.attrs.key }, '사진'] },
  addNodeView() { return ReactNodeViewRenderer(PictureNode) },
})

export default function RichPostEditor({ initialContent, initialImages = [], onChange, disabled }) {
  const inventory = useRef(initialImages.map(image => ({ ...image, key: image.id })))
  const change = useRef(onChange)
  change.current = onChange
  const [error, setError] = useState('')
  const fileInput = useRef(null)
  const editorRef = useRef(null)
  function addFiles(files, position) {
    const current = editorRef.current
    if (!current?.isEditable || !files.length) return
    const message = validateImageFiles(files, attachmentKeys(current.getJSON()).size)
    setError(message)
    if (message) return
    const added = files.map(file => ({ key: crypto.randomUUID(), file, preview: URL.createObjectURL(file) }))
    inventory.current.push(...added)
    const nodes = added.map(image => ({ type: 'attachment', attrs: { key: image.key, width: 100 } }))
    nodes.push({ type: 'paragraph' })
    const chain = current.chain().focus()
    if (position != null) chain.insertContentAt(position, nodes).run()
    else chain.insertContent(nodes).run()
  }
  const editor = useEditor({
    extensions: [StarterKit.configure({ link: false, underline: false, codeBlock: false, heading: { levels: [2, 3] } }), Attachment.configure({ inventory })],
    content: editorDocument(initialContent, inventory.current),
    shouldRerenderOnTransaction: true,
    editorProps: {
      attributes: { role: 'textbox', 'aria-label': '본문', 'aria-multiline': 'true', 'data-placeholder': '이야기를 쓰고 사진을 붙여넣어 보세요…' },
      handlePaste(view, event) {
        const files = Array.from(event.clipboardData?.files || [])
        if (!files.length) return false
        event.preventDefault(); addFiles(files); return true
      },
      handleDrop(view, event, slice, moved) {
        const files = Array.from(event.dataTransfer?.files || [])
        if (moved || !files.length) return false
        event.preventDefault()
        addFiles(files, view.posAtCoords({ left: event.clientX, top: event.clientY })?.pos)
        return true
      },
    },
    onUpdate({ editor: current }) { change.current(serializeEditor(current.getJSON(), inventory.current)) },
  })
  editorRef.current = editor
  useEffect(() => { editor?.setEditable(!disabled, false) }, [editor, disabled])
  useEffect(() => () => { inventory.current.forEach(image => { if (image.preview) URL.revokeObjectURL(image.preview) }) }, [])
  if (!editor) return null
  const actions = [
    ['굵게', 'bold', () => editor.chain().focus().toggleBold().run()],
    ['기울임', 'italic', () => editor.chain().focus().toggleItalic().run()],
    ['취소선', 'strike', () => editor.chain().focus().toggleStrike().run()],
    ['소제목', 'heading', () => editor.chain().focus().toggleHeading({ level: 2 }).run()],
    ['글머리 목록', 'bulletList', () => editor.chain().focus().toggleBulletList().run()],
    ['번호 목록', 'orderedList', () => editor.chain().focus().toggleOrderedList().run()],
    ['인용', 'blockquote', () => editor.chain().focus().toggleBlockquote().run()],
  ]
  return <section className="rich-editor-section" aria-label="본문 편집기">
    <strong>본문</strong>
    <div className="rich-toolbar" role="toolbar" aria-label="본문 편집 도구">
      {actions.map(([label, active, action]) => <button type="button" key={label} disabled={disabled} aria-pressed={editor.isActive(active)} onMouseDown={event => event.preventDefault()} onClick={action}>{label}</button>)}
      <button type="button" disabled={disabled || !editor.can().undo()} onClick={() => editor.chain().focus().undo().run()}>되돌리기</button>
      <button type="button" disabled={disabled || !editor.can().redo()} onClick={() => editor.chain().focus().redo().run()}>다시 실행</button>
      <button type="button" disabled={disabled} onClick={() => fileInput.current?.click()}>사진 넣기</button>
      <input ref={fileInput} type="file" aria-label="게시글 이미지 선택" accept="image/jpeg,image/png" multiple hidden disabled={disabled} onChange={event => { addFiles(Array.from(event.target.files || [])); event.target.value = '' }} />
    </div>
    <EditorContent editor={editor} />
    <p className="muted">사진 복사 후 Ctrl+V · 파일 끌어놓기 · 사진을 선택해 크기 조절·삭제 · JPG/PNG 최대 3장, 장당 2MB</p>
    {error && <p role="alert" className="error">{error}</p>}
  </section>
}
