import { useEffect, useRef } from 'react'
import { useBlocker } from 'react-router-dom'

export function useUnsavedChanges(when) {
  const allowed = useRef(false)
  const blocker = useBlocker(({ currentLocation, nextLocation }) => (
    when && !allowed.current && (
      currentLocation.pathname !== nextLocation.pathname ||
      currentLocation.search !== nextLocation.search ||
      currentLocation.hash !== nextLocation.hash
    )
  ))

  useEffect(() => {
    if (!when) return
    function beforeUnload(event) {
      if (allowed.current) return
      event.preventDefault()
      event.returnValue = ''
    }
    window.addEventListener('beforeunload', beforeUnload)
    return () => window.removeEventListener('beforeunload', beforeUnload)
  }, [when])

  return { blocker, allowNavigation: () => { allowed.current = true } }
}
