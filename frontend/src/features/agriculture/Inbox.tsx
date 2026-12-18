import { useState,useEffect,useRef } from 'react'
import { Bell,CheckCheck } from 'lucide-react'
import { useApi } from '../../hooks/useApi'
import { api } from '../../services/api'
import { useAuth } from '../auth/AuthContext'
import { Failure,Skeleton } from '../../components/Feedback'
import { date } from '../../utils/format'
import { Pager,useSave } from './Common'

const path='/me/notifications'
type Feed={unread:number;total:number;items:{id:number;seen:boolean;route:string;message:string;createdAt:string}[]}

export function InboxLink({route}:{route:string}) {
  const {user}=useAuth()
  const {data,reload}=useApi<Feed>(user?path+'?countsOnly=true':null)
  useEffect(()=>{
    window.addEventListener('inbox-update',reload)
    window.addEventListener('focus',reload)
    return ()=>{window.removeEventListener('inbox-update',reload);window.removeEventListener('focus',reload)}
  },[reload])
  const previous=useRef(route)
  useEffect(()=>{
    if(user && previous.current!==route) reload()
    previous.current=route
  },[route,user,reload])
  if(!user) return null
  const root=user.role==='CUSTOMER'?'account':user.role.toLowerCase()
  return <a className="icon-button field-bell" href={'#'+root+'/notifications'} aria-label={'Notifications'+(data?', '+data.unread+' unread':'')}>
    <Bell size={20}/>{!!data?.unread && <span>{data.unread>99?'99+':data.unread}</span>}</a>
}

export function Inbox({buyer=false}:{buyer?:boolean}) {
  const [page,setPage]=useState(0)
  const {data,error,reload}=useApi<Feed>(path+'?page='+page)
  const {busy,save,feedback}=useSave()
  function read(id?:number,route?:string) {
    void save(()=>api(path+(id?'/'+id:''),'PUT'),'',()=>{if(route)location.hash=route;else reload()})
  }
  if(error) return <Failure error={error} retry={reload}/>
  if(!data) return <Skeleton/>
  return <div className="field-stack">
    {!buyer && <h1 className="field-heading">Notifications</h1>}
    <div className="field-row"><strong>{data.unread} unread</strong>
      <button className="field-link" onClick={()=>{reload();window.dispatchEvent(new Event('inbox-update'))}}>Refresh</button>
      <button disabled={!data.unread || busy} className="field-link" onClick={()=>read()}><CheckCheck size={18}/> Mark all as read</button>
    </div>
    {feedback}
    <div className="field-card inbox">
      {!data.items.length && <p>Updates about your marketplace activity will appear here.</p>}
      {data.items.map(n=><article key={n.id} data-read={n.seen}>
        <Bell size={18}/><button disabled={busy} onClick={()=>read(n.id,n.route)}>{n.message}<small>{date(n.createdAt)} · View details →</small></button>
        {!n.seen && <button className="field-link" disabled={busy} onClick={()=>read(n.id)}>Mark as read</button>}
      </article>)}
    </div>
    <Pager page={page} change={setPage} more={(page+1)*10<data.total}/>
  </div>
}
