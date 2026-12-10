import { useCallback, useState } from 'react'
import { useData } from '../../hooks/useData.js'
import RequestStatus from '../../components/ui/RequestStatus.jsx'
import { adminWebtoonsPath, deleteAdminWebtoon, fetchAdminList } from '../../services/adminApi.js'
import AdminPagination, { ADMIN_PAGE_SIZE } from './AdminPagination.jsx'
import KmasImport from './KmasImport.jsx'
import WebtoonForm from './WebtoonForm.jsx'

export default function WebtoonManagement() {
  const [version, setVersion] = useState(0)
  const [lookupVersion, setLookupVersion] = useState(0)
  const [filter, setFilter] = useState({title: '', page: 0})
  const [selected, setSelected] = useState(null)
  const [deleting, setDeleting] = useState(false)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const path = adminWebtoonsPath(filter)
  const webtoons = useData(() => fetchAdminList(path), path, [], version)

  const refresh = useCallback(() => setVersion(value => value + 1), [])
  const importFinished = useCallback(() => {
    refresh()
    setLookupVersion(value => value + 1)
  }, [refresh])

  async function remove() {
    if (!window.confirm(`‘${selected.title}’을(를) 삭제할까요? 작품 댓글과 즐겨찾기도 함께 삭제돼요.`)) return
    setDeleting(true)
    setError('')
    setMessage('')
    try {
      await deleteAdminWebtoon(selected.id)
      setSelected(null)
      if (filter.page > 0 && webtoons.data?.length === 1) {
        setFilter({...filter, page: filter.page - 1})
      }
      refresh()
      setMessage('웹툰을 삭제했어요.')
    } catch (error) {
      setError(error.message)
    } finally {
      setDeleting(false)
    }
  }

  return <div className="page">
    <KmasImport onFinished={importFinished} />
    <WebtoonForm onSaved={refresh} lookupVersion={lookupVersion} />
    <section>
      <h2>웹툰 목록</h2>
      {message && <p role="status">{message}</p>}
      {error && <p role="alert">{error}</p>}
      {selected ?
        <WebtoonForm key={selected.id} webtoon={selected} lookupVersion={lookupVersion}
          onDelete={remove} deleting={deleting}
          onCancel={() => { setSelected(null); setError('') }}
          onSaved={() => { setSelected(null); refresh(); setMessage('웹툰 정보를 수정했어요.') }} />
      : <>
        <form onSubmit={event => {
          event.preventDefault()
          setFilter({title: new FormData(event.currentTarget).get('title').trim(), page: 0})
        }}>
          <label>웹툰 제목<input type="search" name="title" defaultValue={filter.title} /></label>
          <button>검색</button>
        </form>
        <RequestStatus state={webtoons}>
          {webtoons.data?.length === 0 && <p>표시할 웹툰이 없어요.</p>}
          <ul className="admin-members">
            {webtoons.data?.slice(0, ADMIN_PAGE_SIZE).map(webtoon => <li key={webtoon.id}>
              <button type="button" onClick={() => { setSelected(webtoon); setMessage('') }}>
                {webtoon.title}
              </button>
              <span>{[webtoon.pictureWriter, webtoon.storyWriter].filter(Boolean).join(' · ')}</span>
            </li>)}
          </ul>
          <AdminPagination
            page={filter.page}
            hasNext={webtoons.data?.length > ADMIN_PAGE_SIZE}
            onPageChange={page => setFilter({ ...filter, page })}
          />
        </RequestStatus>
      </>}
    </section>
  </div>
}
