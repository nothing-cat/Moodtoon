import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useData } from '../../hooks/useData.js'
import RequestStatus from '../../components/ui/RequestStatus.jsx'
import { saveAdminWebtoon } from '../../services/adminApi.js'
import { fetchGenres, fetchPlatforms } from '../../services/webtoonApi.js'

export default function WebtoonForm({webtoon, onSaved, onCancel, onDelete, deleting, lookupVersion}) {
  const genres = useData(fetchGenres, 'admin-genres', [], lookupVersion)
  const platforms = useData(fetchPlatforms, 'admin-platforms', [], lookupVersion)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [id, setId] = useState(null)

  async function save(event) {
    event.preventDefault()
    const form = event.currentTarget
    const fields = new FormData(form)
    setSaving(true)
    setId(null)
    setError('')
    try {
      const result = await saveAdminWebtoon(webtoon?.id, {
        ...Object.fromEntries(fields),
        platformIds: fields.getAll('platformIds'),
      })
      if (!webtoon) {
        form.reset()
        setId(result.id)
      }
      onSaved()
    } catch (error) {
      setError(error.message)
    } finally {
      setSaving(false)
    }
  }

  return <section>
    <h2>{webtoon ? '웹툰 수정' : '웹툰 수동 등록'}</h2>
    <form onSubmit={save}>
      <label>제목<input name="title" required defaultValue={webtoon?.title} /></label>
      <label>그림 작가<input name="pictureWriter" defaultValue={webtoon?.pictureWriter ?? ''} /></label>
      <label>글 작가<input name="storyWriter" defaultValue={webtoon?.storyWriter ?? ''} /></label>
      <label>줄거리<textarea name="description" defaultValue={webtoon?.description ?? ''} /></label>
      <label>썸네일 주소<input name="thumbnailUrl" type="url" defaultValue={webtoon?.thumbnailUrl ?? ''} /></label>
      <label>연령 등급<input name="ageRating" defaultValue={webtoon?.ageRating ?? ''} /></label>
      <RequestStatus state={genres}>
        <label>장르<select name="genreId" defaultValue={webtoon?.genreId ?? ''}>
          <option value="">선택 안 함</option>
          {(genres.data || []).map(({id, name}) => <option key={id} value={id}>{name}</option>)}
        </select></label>
      </RequestStatus>
      <RequestStatus state={platforms}>
        <fieldset><legend>연재 플랫폼</legend>
          {(platforms.data || []).map(({id, name}) => <label className="admin-choice" key={id}>
            <input type="checkbox" name="platformIds" value={id} defaultChecked={webtoon?.platformIds.includes(id)} />{name}
          </label>)}
        </fieldset>
      </RequestStatus>
      <button disabled={saving || deleting || genres.loading || platforms.loading || !!genres.error || !!platforms.error}>
        {webtoon ? '수정 저장' : '등록'}
      </button>
      {webtoon && <div className="admin-pagination">
        <button type="button" disabled={saving || deleting} onClick={onCancel}>취소</button>
        <button type="button" disabled={saving || deleting} onClick={onDelete}>이 웹툰 삭제</button>
      </div>}
      {error && <p role="alert">{error}</p>}
      {id && <p role="status">등록 완료. <Link to={'/webtoon/' + id}>작품 보기</Link></p>}
    </form>
  </section>
}
