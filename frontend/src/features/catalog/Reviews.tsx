import { useEffect, useState, type FormEvent } from 'react'
import { BadgeCheck, MessageCircle, Star } from 'lucide-react'
import { Dialog } from '../../components/Dialog'
import { Failure, Skeleton, toast } from '../../components/Feedback'
import { useApi } from '../../hooks/useApi'
import { api } from '../../services/api'
import type { Product } from '../../types/api'
import { date } from '../../utils/format'
import './reviews.css'

export type Comment = { id:number; product:string; rating:number; message:string; updatedAt:string; hidden:boolean }
type Thread = Pick<Product,'reviewCount'|'averageRating'> & {items:Comment[]; eligible:boolean; mine:Comment|null}

export function Rating({product}:{product:Pick<Product,'averageRating'|'reviewCount'>}) {
  if (!product.reviewCount || product.averageRating == null) return null
  return <span className="rv-rating"><Star aria-hidden size={16} fill="currentColor"/>
    {product.averageRating.toFixed(1)} / 5 · {product.reviewCount} {product.reviewCount===1?'review':'reviews'}</span>
}

export function Reviews({product,onChange}:{product:Product;onChange:(rating:Pick<Product,'reviewCount'|'averageRating'>)=>void}) {
  const [page,setPage] = useState(0)
  const {data,error,loading,reload} = useApi<Thread>('/products/'+product.id+'/reviews?page='+page)
  const [mode,setMode] = useState<'write'|'remove' | null>(null)
  const [saving,setSaving] = useState(false)
  const [problem,setProblem] = useState('')
  useEffect(() => {
    if (data) onChange({averageRating:data.averageRating,reviewCount:data.reviewCount})
  }, [data,onChange])
  const mine = data?.mine
  const remove = mode==='remove'
  const action = remove?'Delete review':mine?'Save changes':'Post review'
  async function submit(event:FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (saving) return
    const form = new FormData(event.currentTarget)
    setSaving(true)
    setProblem('')
    try {
      await api('/me/reviews/'+product.id,remove?'DELETE':mine?'PUT':'POST',
        remove?undefined:{rating:Number(form.get('rating')),message:form.get('message')})
      setMode(null)
      toast(remove?'Review deleted':'Thank you for reviewing this harvest.')
      setPage(0)
      reload()
    } catch(e) { setProblem(e instanceof Error ? e.message : 'Please try again.') }
    finally { setSaving(false) }
  }
  if (loading) return <Skeleton count={1}/>
  if (error || !data) return <Failure error={error} retry={reload}/>
  return <section className="rv-panel" aria-label="Product reviews">
    <div className="rv-summary">
      <p className="overline"><BadgeCheck size={18}/> Verified purchases</p>
      <h2>Customer reviews</h2>
      <Rating product={data}/>
      {data.eligible && !mine?.hidden && <button className="btn" onClick={()=>{setMode('write');setProblem('')}}>
        {mine?'Edit review':'Write a review'}</button>}
      {mine?.hidden && <p>Your review is hidden by a moderator.</p>}
      {mine && <button className="rv-remove" onClick={()=>{setMode('remove');setProblem('')}}>Delete review</button>}
    </div>
    <div className="rv-list">
      {data.items.length===0 && <div className="rv-empty"><MessageCircle size={26} aria-hidden/>
        <h3>{page?'No more reviews':'No reviews yet'}</h3>
        <p>Customers can share their experience after delivery.</p></div>}
      {data.items.map(c=><article key={c.id}>
        <div className="rv-meta"><strong>{c.rating} / 5</strong><span><BadgeCheck size={16}/> Verified purchase</span>
          <time dateTime={c.updatedAt}>{date(c.updatedAt)}</time></div>
        <p>{c.message}</p>
      </article>)}
      <div className="rv-meta">
        {page>0 && <button onClick={()=>setPage(page-1)}>Newer reviews</button>}
        {(page+1)*10<data.reviewCount && <button onClick={()=>setPage(page+1)}>Older reviews</button>}
      </div>
    </div>
    {mode && <Dialog title={remove?'Delete review':mine?'Edit review':'Write a review'} onClose={()=>setMode(null)}>
      <form className="rv-form" onSubmit={submit}>
        <p>{remove?'Permanently remove your review of '+product.name+'?':product.name}</p>
        {!remove && <>
          <label>Rating<select name="rating" defaultValue={mine?.rating??''} required>
            <option value="" disabled>Select a rating</option>
            {[5,4,3,2,1].map(n=><option key={n} value={n}>{n} {n===1?'star':'stars'}</option>)}
          </select></label>
          <label>Your review<textarea rows={4} name="message" required maxLength={1200} defaultValue={mine?.message}
            placeholder="How was the freshness and quality?"/></label>
        </>}
        {problem && <p role="alert">{problem}</p>}
        <button disabled={saving} className="btn">{saving?'Saving…':action}</button>
      </form>
    </Dialog>}
  </section>
}
