import { useEffect, useRef, useState } from 'react'

const ROTATION_MS = 10000
const SWIPE_DISTANCE = 48
const CLICK_TOLERANCE = 8

export default function HomeBanners({ banners }) {
  const [index, setIndex] = useState(0)
  const [paused, setPaused] = useState(false)
  const [dragging, setDragging] = useState(false)
  const pointerStart = useRef(null)
  const suppressClick = useRef(false)
  const activeIndex = index % banners.length
  const hasMultiple = banners.length > 1

  useEffect(() => {
    if (!hasMultiple || paused || dragging) return
    const timer = setTimeout(() => setIndex(current => current + 1), ROTATION_MS)
    return () => clearTimeout(timer)
  }, [hasMultiple, paused, dragging, index])

  function startDrag(event) {
    if (!hasMultiple || !event.isPrimary || event.button !== 0 || pointerStart.current) return
    suppressClick.current = false
    pointerStart.current = { id: event.pointerId, x: event.clientX, y: event.clientY }
    // Capture on the pressed element so a normal click still reaches its link.
    event.target.setPointerCapture(event.pointerId)
    setDragging(true)
  }

  function trackDrag(event) {
    const start = pointerStart.current
    if (start?.id !== event.pointerId) return
    if (Math.hypot(event.clientX - start.x, event.clientY - start.y) > CLICK_TOLERANCE) {
      suppressClick.current = true
    }
  }

  function finishDrag(event) {
    const start = pointerStart.current
    if (start?.id !== event.pointerId) return
    pointerStart.current = null
    setDragging(false)
    if (event.type !== 'pointerup') return

    const horizontal = start.x - event.clientX
    const vertical = Math.abs(start.y - event.clientY)
    if (Math.hypot(horizontal, vertical) > CLICK_TOLERANCE) suppressClick.current = true
    if (horizontal >= SWIPE_DISTANCE && horizontal > vertical) {
      setIndex(current => current + 1)
    }
  }

  const previousIndex = (activeIndex - 1 + banners.length) % banners.length
  const banner = banners[activeIndex]
  const image = <img className="home-banner-image" src={banner.imageUrl} alt={banner.altText} draggable={false} />

  return (
    <section className="home-banner" aria-label="홈 배너">
      {index > 0 && hasMultiple && (
        <div className="home-banner-slide exit" key={'previous-' + index} aria-hidden="true">
          <img className="home-banner-image" src={banners[previousIndex].imageUrl} alt="" />
        </div>
      )}
      <div
        className={index > 0 ? 'home-banner-slide enter' : 'home-banner-slide'}
        key={index}
        onPointerDown={startDrag}
        onPointerMove={trackDrag}
        onPointerUp={finishDrag}
        onPointerCancel={finishDrag}
        onLostPointerCapture={finishDrag}
        onClickCapture={event => {
          if (event.detail > 0 && suppressClick.current) event.preventDefault()
        }}
      >
        {banner.linkUrl ? <a href={banner.linkUrl} draggable={false}>{image}</a> : image}
      </div>
      <span className="home-banner-count" aria-label={`전체 ${banners.length}개 중 ${activeIndex + 1}번째 배너`}>
        {activeIndex + 1}/{banners.length}
      </span>
      {hasMultiple && (
        <button className="home-banner-toggle" type="button" onClick={() => setPaused(value => !value)}>
          {paused ? '배너 재생' : '배너 일시정지'}
        </button>
      )}
    </section>
  )
}
