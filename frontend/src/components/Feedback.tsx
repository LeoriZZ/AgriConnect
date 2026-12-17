import { useEffect, useState } from 'react'
import { CircleCheck, CircleAlert, X, RotateCcw } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'

type Notice = { message: string; kind: 'success' | 'error' }
const event = 'agri:toast'
export function toast(message: string, kind: Notice['kind'] = 'success') {
  window.dispatchEvent(new CustomEvent<Notice>(event, { detail: { message, kind } }))
}
export function Toasts() {
  const [notice, setNotice] = useState<Notice | null>(null)
  useEffect(() => {
    const show = (e: Event) => setNotice((e as CustomEvent<Notice>).detail)
    window.addEventListener(event, show)
    return () => window.removeEventListener(event, show)
  }, [])
  useEffect(() => {
    if (!notice) return
    const timeout = window.setTimeout(() => setNotice(null), 4200)
    return () => clearTimeout(timeout)
  }, [notice])
  return <output aria-live="polite" className="toast-host">
    <AnimatePresence>{notice && <motion.span className={`site-toast ${notice.kind}`} key={notice.message}
      initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: 8 }}>
      {notice.kind === 'error' ? <CircleAlert /> : <CircleCheck />}{notice.message}
      <button className="icon-button" aria-label="Dismiss notification" onClick={() => setNotice(null)}><X size={18} /></button>
    </motion.span>}</AnimatePresence>
  </output>
}
export function Skeleton({ count = 1 }: {count?: number}) {
  return <output className="site-skeleton" aria-label="Loading">
    {Array.from({ length: count }, (_, i) => <span key={i} />)}
  </output>
}
export function Failure({error, retry}: {error:string; retry:()=>void}) {
  return <div className="site-failure" role="alert"><CircleAlert size={19} />{error}
    <button className="btn small secondary" type="button" onClick={retry}><RotateCcw size={15} />Try again</button>
  </div>
}
