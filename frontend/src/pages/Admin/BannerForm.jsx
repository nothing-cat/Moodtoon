import { useState } from 'react'
import RequestStatus from '../../components/ui/RequestStatus.jsx'
import { useData } from '../../hooks/useData.js'
import { request } from '../../services/apiClient.js'

export default function BannerForm() {
  const banners = useData(() => request('/banners'), 'admin-banners', [])

  return (
    <section>
      <h2>홈 배너 편집</h2>
      <RequestStatus state={banners}>
        <BannerEditor initialBanners={banners.data || []} />
      </RequestStatus>
    </section>
  )
}

function BannerEditor({ initialBanners }) {
  const [items, setItems] = useState(() => initialBanners.map((banner, key) => ({ ...banner, key })))
  const [nextKey, setNextKey] = useState(initialBanners.length)
  const [saving, setSaving] = useState(false)
  const [message, setMessage] = useState('')

  function add() {
    setItems([...items, { key: nextKey, imageUrl: '', altText: '', linkUrl: '' }])
    setNextKey(nextKey + 1)
  }

  function update(key, field, value) {
    setItems(items.map(item => item.key === key ? { ...item, [field]: value } : item))
  }

  function move(index, direction) {
    const ordered = [...items]
    const other = index + direction
    const [item] = ordered.splice(index, 1)
    ordered.splice(other, 0, item)
    setItems(ordered)
  }

  async function save(event) {
    event.preventDefault()
    setSaving(true)
    setMessage('')
    try {
      const banners = items.map(({ imageUrl, altText, linkUrl }) => ({ imageUrl, altText, linkUrl }))
      await request('/admin/banners', 'PUT', banners)
      setMessage('홈 배너를 저장했어요.')
    } catch (error) {
      setMessage(error.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <form onSubmit={save}>
      <fieldset disabled={saving}>
        {items.map((item, index) => (
          <fieldset key={item.key}>
            <legend>배너 {index + 1}</legend>
            <label>이미지 주소<input type="url" required value={item.imageUrl}
              onChange={event => update(item.key, 'imageUrl', event.target.value)} /></label>
            <label>이미지 대체 텍스트<input required value={item.altText}
              onChange={event => update(item.key, 'altText', event.target.value)} /></label>
            <label>클릭 시 이동할 주소<input type="url" value={item.linkUrl ?? ''}
              onChange={event => update(item.key, 'linkUrl', event.target.value)} /></label>
            <div className="admin-pagination">
              <button type="button" disabled={index === 0} onClick={() => move(index, -1)}>위로</button>
              <button type="button" disabled={index === items.length - 1} onClick={() => move(index, 1)}>아래로</button>
              <button type="button" onClick={() => setItems(items.filter(banner => banner.key !== item.key))}>제거</button>
            </div>
          </fieldset>
        ))}
        <button type="button" onClick={add}>배너 추가</button>
      </fieldset>
      <button disabled={saving}>저장</button>
      {message && <p role="status">{message}</p>}
    </form>
  )
}
