import { useState } from 'react'
import { ArrowLeft, ArrowRight } from 'lucide-react'
import { toast } from '../../components/Feedback'

export function useSave() {
  const [busy,setBusy]=useState(false)
  const [issue,setIssue]=useState('')
  async function save(action:()=>Promise<unknown>,message:string,done:()=>void) {
    if(busy) return
    setIssue('')
    setBusy(true)
    try {
      await action()
      done()
      if(message) toast(message)
      window.dispatchEvent(new Event('inbox-update'))
    } catch(e) {setIssue(e instanceof Error?e.message:'Please try again.')}
    finally {setBusy(false)}
  }
  return {busy,save,feedback:issue && <p role="alert" className="field-error">{issue}</p>}
}

export function Pager({page,change,more}:{page:number;change:(n:number)=>void;more:boolean}) {
  return page>0 || more ? <div className="field-row">
    <button className="btn secondary small" disabled={!page} onClick={()=>change(page-1)}><ArrowLeft size={16}/> Previous</button>
    Page {page+1}
    <button className="btn secondary small" disabled={!more} onClick={()=>change(page+1)}>Next <ArrowRight size={16}/></button>
  </div> : null
}
