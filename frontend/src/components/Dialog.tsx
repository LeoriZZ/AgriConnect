import { useId, useLayoutEffect, useRef, type ReactNode } from 'react'
import { X } from 'lucide-react'

type Props = { title: string; children: ReactNode; onClose: () => void; className?: string }

export function Dialog({ title, children, onClose, className = '' }: Props) {
  const ref = useRef<HTMLDialogElement>(null)
  const id = useId()
  useLayoutEffect(() => {
    const dialog = ref.current!
    const opener = document.activeElement
    dialog.showModal()
    return () => {
      dialog.close()
      if (opener instanceof HTMLElement) opener.focus({ preventScroll: true })
    }
  }, [])

  return <dialog ref={ref} className={className} aria-labelledby={id}
    onCancel={event => { event.preventDefault(); onClose() }}
    onPointerDown={event => { if (event.target === event.currentTarget) onClose() }}>
    <div className="dialog-body">
      <div className="dialog-top">
        <h2 id={id}>{title}</h2>
        <button type="button" className="icon-button" aria-label="Close" onClick={onClose}><X size={20} /></button>
      </div>
      {children}
    </div>
  </dialog>
}
