import { useState, type ChangeEvent } from 'react'
import { Camera, Trash2 } from 'lucide-react'
import { ProduceImage } from '../../components/ProduceImage'
import { api, base } from '../../services/api'
import type { ProductImage } from '../../types/api'

async function upload(file: File, report: (n:number) => void) {
  const {token} = await api<{token:string}>('/auth/csrf')
  return new Promise<string>((resolve,reject) => {
    const body = new FormData()
    body.append('file',file)
    const xhr = new XMLHttpRequest()
    xhr.open('POST',base+'/me/images')
    xhr.withCredentials = true
    xhr.responseType = 'json'
    xhr.timeout = 45000
    xhr.setRequestHeader('X-CSRF-TOKEN',token)
    xhr.upload.onprogress = e => { if (e.lengthComputable) report(Math.round(100*e.loaded/e.total)) }
    xhr.onload = () => {
      if (xhr.status === 401) window.dispatchEvent(new Event('agri:expired'))
      if (xhr.status === 200 && xhr.response?.storageKey) resolve(xhr.response.storageKey)
      else reject(new Error(xhr.response?.detail || 'Upload failed. Check your photo and try again.'))
    }
    xhr.ontimeout = xhr.onerror = () => reject(new Error('Upload interrupted. Please retry.'))
    xhr.send(body)
  })
}

export function Uploads({ images, change, setUploading, disabled }: {
  images: ProductImage[]; change: (photos:ProductImage[]) => void
  setUploading: (busy:boolean) => void; disabled:boolean
}) {
  const [progress,setProgress] = useState<number | null>(null)
  const [error,setError] = useState('')
  async function select(event:ChangeEvent<HTMLInputElement>) {
    const files = [...(event.target.files ?? [])]
    const name = String(new FormData(event.target.form!).get('name') || 'Produce')
    event.target.value = ''
    setError('')
    if (files.length+images.length > 8) return setError('Choose up to eight photos per listing.')
    if (files.some(f => f.size>5242880 || !f.size)) return setError('Each photo must be between 1 byte and 5 MB.')
    setUploading(true)
    let next = images
    try {
      for (const file of files) {
        setProgress(0)
        const storageKey = await upload(file,setProgress)
        next = [...next,{storageKey,altText:name+' · Photo '+(next.length+1)}]
        change(next)
      }
    } catch (e) { setError(e instanceof Error ? e.message : 'Upload failed.') }
    finally { setProgress(null); setUploading(false) }
  }
  return <fieldset className="photo-editor" disabled={disabled}>
    <legend><Camera size={17} /> Your gallery</legend>
    <label>Upload photos · JPEG, PNG or WebP, up to 5 MB each
      <input type="file" multiple disabled={images.length===8} accept="image/jpeg,image/png,image/webp" onChange={select}/>
    </label>
    {progress!==null && <output>{progress===100?'Processing photo…':'Uploading… '+progress+'%'}
      <progress aria-label="Upload progress" value={progress} max={100}/></output>}
    {error && <p role="alert" className="ws-error">{error}</p>}
    {images.map((photo,i) => <div key={photo.storageKey} className="photo-row">
      <ProduceImage product={{name:photo.altText,category:'',images:[photo]}}/>
      <div><input required aria-label={'Photo description '+(i+1)} value={photo.altText} maxLength={160}
        onChange={e=>change(images.map(x=>x===photo?{...x,altText:e.target.value}:x))}/>
        {i===0 ? <small>Primary photo</small> : <button type="button" className="ws-link"
          onClick={()=>change([photo,...images.filter(x=>x!==photo)])}>Make primary</button>}
      </div>
      <button type="button" className="ws-icon" aria-label={'Remove photo '+(i+1)}
        onClick={()=>change(images.filter(x=>x!==photo))}><Trash2 size={17}/></button>
    </div>)}
  </fieldset>
}
