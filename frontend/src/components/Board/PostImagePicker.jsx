import { useEffect, useState } from 'react'
import { apiUrl } from '../../services/apiClient.js'

function LocalPreview({ file }) {
  const [url, setUrl] = useState('')
  useEffect(() => {
    const next = URL.createObjectURL(file)
    setUrl(next)
    return () => URL.revokeObjectURL(next)
  }, [file])
  return url ? <img src={url} alt={file.name + ' 미리보기'} /> : null
}

export default function PostImagePicker({ existing, files, onExistingChange, onFilesChange, onInsert, disabled }) {
  const [error, setError] = useState('')
  function choose(event) {
    const added = Array.from(event.target.files || [])
    event.target.value = ''
    setError('')
    if (existing.length + files.length + added.length > 3) return setError('이미지는 최대 3장까지 첨부할 수 있어요.')
    if (added.some(file => !['image/jpeg', 'image/png'].includes(file.type))) return setError('JPG 또는 PNG 파일을 선택해 주세요.')
    if (added.some(file => file.size === 0 || file.size > 2 * 1024 * 1024)) return setError('이미지는 빈 파일이 아닌 장당 2MB 이하 파일이어야 해요.')
    onFilesChange([...files, ...added])
  }
  return (
    <fieldset className="post-image-picker" disabled={disabled}>
      <legend>이미지 첨부 (선택)</legend>
      <p className="muted">JPG·PNG, 최대 3장, 장당 2MB·1,200만 화소 이하. 글을 저장할 때 함께 업로드됩니다.</p>
      <input type="file" aria-label="게시글 이미지 선택" accept="image/jpeg,image/png" multiple onChange={choose} />
      <div className="image-previews">
        {existing.map((item, index) => <figure key={item.id}>
          <img src={apiUrl(item.url)} alt={`기존 첨부 이미지 ${index + 1}`} />
          <figcaption>사진 {index + 1} · 기존 이미지</figcaption>
          {onInsert && <button type="button" className="secondary" onClick={() => onInsert(index)} aria-label={`사진 ${index + 1} 본문에 넣기`}>본문에 넣기</button>}
          <button type="button" className="secondary" aria-label={`기존 이미지 ${index + 1} 제거`} onClick={() => { onExistingChange(existing.filter(image => image.id !== item.id)); setError('') }}>제거</button>
        </figure>)}
        {files.map((file, index) => <figure key={index}>
          <LocalPreview file={file} />
          <figcaption>사진 {existing.length + index + 1} · {file.name}</figcaption>
          {onInsert && <button type="button" className="secondary" onClick={() => onInsert(existing.length + index)} aria-label={`사진 ${existing.length + index + 1} 본문에 넣기`}>본문에 넣기</button>}
          <button type="button" className="secondary" aria-label={`새 이미지 ${index + 1} 제거`} onClick={() => { onFilesChange(files.filter((_, i) => i !== index)); setError('') }}>제거</button>
        </figure>)}
      </div>
      {error && <p className="error" role="alert">{error}</p>}
    </fieldset>
  )
}
