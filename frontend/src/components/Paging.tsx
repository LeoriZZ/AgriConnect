import { ChevronLeft, ChevronRight } from 'lucide-react'

export function Paging({page,size,total,set}:{page:number;size:number;total:number;set:(n:number)=>void}){
  if(total<=size && !page) return null
  return <nav className="result-nav" aria-label="Result pages">
    <button type="button" className="btn secondary small" aria-label="Previous page" disabled={!page} onClick={()=>set(page-1)}><ChevronLeft size={17}/> Previous</button>
    <span aria-live="polite">{page+1} / {Math.max(page+1,Math.ceil(total/size))}</span>
    <button type="button" className="btn secondary small" aria-label="Next page" disabled={(page+1)*size>=total} onClick={()=>set(page+1)}>Next <ChevronRight size={17}/></button>
  </nav>
}
