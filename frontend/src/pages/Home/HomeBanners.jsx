import { useEffect, useState } from 'react'

const ROTATION_MS = 10000

export default function HomeBanners({ banners }) {
  const [index, setIndex] = useState(0)
  const [paused, setPaused] = useState(false)
  const activeIndex = index % banners.length
  const hasMultiple = banners.length > 1

  useEffect(() => {
    if (!hasMultiple || paused) return
    const timer = setInterval(() => setIndex(current => current + 1), ROTATION_MS)
    return () => clearInterval(timer)
  }, [hasMultiple, paused])

  const previousIndex = (activeIndex - 1 + banners.length) % banners.length
  const banner = banners[activeIndex]
  const image = <img className="home-banner-image" src={banner.imageUrl} alt={banner.altText} />

  return (
    <section className="home-banner" aria-label="홈 배너">
      {index > 0 && hasMultiple && (
        <div className="home-banner-slide exit" key={'previous-' + index} aria-hidden="true">
          <img className="home-banner-image" src={banners[previousIndex].imageUrl} alt="" />
        </div>
      )}
      <div className={index > 0 ? 'home-banner-slide enter' : 'home-banner-slide'} key={index}>
        {banner.linkUrl ? <a href={banner.linkUrl}>{image}</a> : image}
      </div>
      {hasMultiple && (
        <button className="home-banner-toggle" type="button" onClick={() => setPaused(value => !value)}>
          {paused ? '배너 재생' : '배너 일시정지'}
        </button>
      )}
    </section>
  )
}
