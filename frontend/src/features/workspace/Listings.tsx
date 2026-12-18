import { useState, type FormEvent } from 'react'
import { Uploads } from './Uploads'
import { Archive, Package, Pencil, Plus, RefreshCw } from 'lucide-react'
import { api } from '../../services/api'
import { useApi } from '../../hooks/useApi'
import { Dialog } from '../../components/Dialog'
import { Failure, Skeleton } from '../../components/Feedback'
import { ProduceImage, tiles } from '../../components/ProduceImage'
import { money, unit } from '../../utils/format'
import type { Season, Category, Product, ProductImage, Page, Unit } from '../../types/api'
import type { Alert, Farm } from './types'
import { publication } from './actions'
import { Badge, Empty, Head, Pager, ProductCell, SearchBox, useAction } from './ui'

function PhotoCleanup() {
  const [busy,setBusy] = useState(false)
  const [count,setCount] = useState(0)
  const [message,setMessage] = useState('')
  const [error,setError] = useState('')
  async function check(preview:boolean) {
    if (busy) return
    setError('')
    setMessage('')
    setBusy(true)
    try {
      if (preview) {
        const {eligible}=await api<{eligible:number}>('/me/images/detached','DELETE')
        setCount(eligible)
        if (!eligible) setMessage('No unused photos are eligible.')
      } else {
        const {removed}=await api<{removed:number}>('/me/images/detached?preview=false','DELETE')
        setCount(0)
        setMessage(removed+' unused '+(removed===1?'photo':'photos')+' removed. Check again for more.')
      }
    } catch(e) {
      setCount(0)
      setError(e instanceof Error ? e.message : 'Unable to check unused photos.')
    } finally { setBusy(false) }
  }
  return <details className="ws-review ws-card">
    <summary>Unused photos</summary>
    <div className="ws-stack">
      <p>Check uploads older than 24 hours. Photos on any saved listing, including drafts and archives, are protected.</p>
      <div className="ws-actions"><button className="ws-btn" disabled={busy} onClick={()=>void check(true)}>Check unused photos</button>
        <output>{message}</output></div>
      {error && <p role="alert">{error}</p>}
    </div>
    {count>0 && <Dialog title="Remove unused photos?" onClose={()=>{if (!busy) setCount(0)}}>
      <div className="ws-stack">
        <p>Eligible in this batch · {count}. This permanently removes up to five eligible photos, including unused uploads in unsaved edits. Save open edits before continuing.</p>
        <div className="ws-actions">
          <button className="ws-btn" disabled={busy} onClick={()=>setCount(0)}>Cancel</button>
          <button className="ws-btn ws-danger" disabled={busy} onClick={()=>void check(false)}>{busy?'Removing…':'Remove unused photos'}</button>
        </div>
      </div>
    </Dialog>}
  </details>
}

function StockFields({ measure, quantity, threshold }: {
  measure: Unit; quantity?: number; threshold?: number | undefined
}) {
  const step = measure === 'KG' ? 0.001 : 1
  return <>
    <label>Stock ({unit(measure)})<input name="availableQty" type="number" min="0" step={step}
      max="999999999.999" defaultValue={quantity} required /></label>
    <label>Low-stock alert ({unit(measure)})<input name="lowStockThreshold" type="number" min="0"
      step={step} max="999999999.999" defaultValue={threshold} required /></label>
  </>
}

function Images({ images, change }: { images: ProductImage[]; change: (images: ProductImage[]) => void }) {
  const options = tiles.map((altText, i) => ({ storageKey: 'produce/tile-' + (i + 1), altText }))
  const extra = images.filter(image => !image.storageKey.startsWith('uploads/') && !options.some(opt => opt.storageKey === image.storageKey))
  function toggle(item: ProductImage, selected: boolean) {
    change(selected ? images.filter(image => image.storageKey !== item.storageKey) : [...images, item])
  }
  return <fieldset>
    <legend>Product photos · {images.length} / 8</legend>
    <small>Choose from the produce library or upload your own photos.</small>
    <div className="ws-tiles">
      {[...options, ...extra].map(item => {
        const index = images.findIndex(image => image.storageKey === item.storageKey)
        return <button key={item.storageKey} type="button" title={item.altText} aria-label={item.altText}
          aria-pressed={index >= 0} disabled={images.length >= 8 && index < 0} onClick={() => toggle(item, index >= 0)}>
          <ProduceImage product={{ name: item.altText, category: '', images: [item] }} />
          {index >= 0 && <b aria-hidden>{index + 1}</b>}
        </button>
      })}
    </div>
  </fieldset>
}

type EditorProps = { farm: Farm; product: Product | null; done: () => void }
function Editor({ farm, product, done }: EditorProps) {
  const { busy, feedback, run } = useAction()
  const crops = useApi<Season[]>('/seasons')
  const categories = useApi<Category[]>('/categories')
  const [measure, setMeasure] = useState<Unit>(product?.unit || 'KG')
  const [uploading, setUploading] = useState(false)
  const [images, setImages] = useState<ProductImage[]>(product?.images || [])
  function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    if (uploading) return
    const form = new FormData(e.currentTarget)
    const data = {
      name: form.get('name'), description: form.get('description'), category: form.get('category'),
      crop: form.get('crop') || null, variety: form.get('variety'), growing: form.get('growing'),
      storage: form.get('storage'), expected: form.get('expected'), batch: form.get('batch'),
      unit: measure, harvestDate: form.get('harvestDate'), price: Number(form.get('price')), images,
      ...(!product && { initialStock: {
        availableQty: Number(form.get('availableQty')), lowStockThreshold: Number(form.get('lowStockThreshold')),
      } }),
    }
    run(() => product ? api('/me/products/' + product.id, 'PUT', data) : api('/me/products', 'POST', data),
      product ? 'Product updated.' : 'Product created.', done)
  }
  const [today] = useState(() => {
    const now = new Date()
    return new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0,10)
  })
  if (categories.error) return <Failure error={categories.error} retry={categories.reload} />
  if (!categories.data) return <Skeleton />
  return <form className="ws-form" onSubmit={submit}>
    <div className="ws-fields">
      <label>Product name<input name="name" maxLength={120} required defaultValue={product?.name} /></label>
      <label>Category<select name="category" defaultValue={product?.category || ''} required>
        <option value="" disabled>Choose category</option>
        {categories.data.map(c => <option value={c.slug} key={c.slug}>{c.name}</option>)}
      </select></label>
      <label>Price per {unit(measure)} (₹)<input name="price" type="number" min="0.01" step="0.01"
        max="999999999999.99" required defaultValue={product?.price} /></label>
      <label>Measurement unit<select value={measure} disabled={!!product} onChange={e => setMeasure(e.target.value as Unit)}>
        <option value="KG">Kilogram</option><option value="PIECE">Piece</option><option value="BUNCH">Bunch</option>
      </select></label>
      {!product && <StockFields measure={measure} />}
    </div>
    <label>Harvest date<input name="harvestDate" type="date" required max={today} defaultValue={product?.harvestDate} /></label>
    <label>Description<textarea name="description" rows={2} maxLength={1500} required defaultValue={product?.description} /></label>
    <details className="photo-library"><summary>Crop, variety & harvest notes</summary>
      <p>Use the same crop and variety as other growers to help shoppers compare prices.</p>
      {crops.error && <Failure error={crops.error} retry={crops.reload}/>}
      <div className="ws-fields">
        <label>Crop<select name="crop" key={crops.data?.length} defaultValue={product?.crop || ''}>
          <option value="">Unclassified</option>{crops.data?.map(c=><option key={c.crop} value={c.crop}>{c.label}</option>)}
        </select></label>
        <label>Variety<input name="variety" maxLength={80} defaultValue={product?.variety || ''}/></label>
        <label>Growing methods<input name="growing" maxLength={250} defaultValue={product?.growing || ''}/></label>
        <label>Storage advice<input name="storage" maxLength={250} defaultValue={product?.storage || ''}/></label>
        <label>Expected availability<input name="expected" maxLength={120} defaultValue={product?.expected || ''}/></label>
        <label>Batch<input name="batch" maxLength={60} defaultValue={product?.batch || ''}/></label>
      </div>
    </details>
    <Uploads images={images} change={setImages} setUploading={setUploading} disabled={busy || uploading} />
    <details className="photo-library"><summary>Browse produce library</summary>
      <fieldset disabled={uploading || busy}><Images images={images} change={setImages} /></fieldset>
    </details>
    {feedback}
    <button className="ws-btn ws-primary" disabled={busy || uploading || !crops.data}>
      {product ? 'Save changes' : farm.verification === 'APPROVED' ? 'Publish product' : 'Save draft'}
    </button>
  </form>
}

type Intent = 'new' | 'edit' | 'publish' | 'unpublish' | 'archive' | 'stock'
type Edit = { intent: 'new'; product: null } | { intent: Exclude<Intent, 'new'>; product: Product }
const titles = { new: 'Add product', edit: 'Edit product', archive: 'Archive product', publish: 'Publish listing',
  unpublish: 'Unpublish listing', stock: 'Update stock' }

function ProductDialog({ edit, farm, alerts, close, done }: {
  edit: Edit; farm: Farm; alerts: Alert[]; close: () => void; done: () => void
}) {
  const { busy, feedback, run } = useAction()
  const { product: p, intent } = edit
  const path = '/me/products/' + p?.id
  const title = titles[intent]
  const alert = alerts.find(line => line.productId === p?.id)
  function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    if (intent === 'stock') {
      run(() => api(path + '/stock', 'PUT', {
        availableQty: Number(form.get('availableQty')), lowStockThreshold: Number(form.get('lowStockThreshold')),
      }), 'Stock updated.', done)
    } else if (intent === 'archive') {
      run(() => api(path, 'DELETE'), 'Product archived.', done)
    } else {
      run(() => api(path + '/publication', 'PUT', { published: intent === 'publish' }), 'Publication updated.', done)
    }
  }
  return <Dialog title={title} onClose={close} className="ws-modal">
    {!p || intent === 'edit' ? <Editor farm={farm} product={p} done={done} /> :
      <form className="ws-form" onSubmit={submit}>
        <ProductCell product={p} />
        {intent === 'stock' ? <>
          <div className="ws-fields">
            <StockFields measure={p.unit} quantity={p.availableQty} threshold={p.lowStockThreshold ?? alert?.lowStockThreshold} />
          </div>
          <p>Enter the total quantity after restocking and the level that should trigger an alert.
            Both values replace the current settings.</p>
        </> : <p>{intent === 'archive' ? 'This removes the product permanently from your catalogue. Past orders keep their details.' :
          intent === 'publish' ? 'Customers will be able to see this listing.' : 'This listing will become a private draft.'}</p>}
        {feedback}
        <button disabled={busy} className={'ws-btn ' + (intent === 'archive' ? 'ws-danger' : 'ws-primary')}>
          {title}
        </button>
      </form>}
  </Dialog>
}

export function Listings({ inventory, farm }: { inventory: boolean; farm: Farm }) {
  const [edit, setEdit] = useState<Edit>()
  const [q, setQ] = useState('')
  const [page, setPage] = useState(0)
  const [stock, setStock] = useState('')
  const { data, error, reload, loading } = useApi<Page<Product>>('/me/products?size=10&page=' + page +
    '&q=' + encodeURIComponent(q) + (stock && '&available=' + stock))
  const alerts = useApi<Alert[]>(inventory ? '/me/inventory/low' : null)
  function reset() {
    setEdit(undefined)
    if (edit?.intent === 'archive' && page && data?.items.length === 1) setPage(page - 1)
    else if (edit?.intent === 'new' && page) setPage(0)
    else reload()
    if (inventory) alerts.reload()
  }
  const approved = farm.verification === 'APPROVED'
  return <>
    <Head title={inventory ? 'Inventory' : 'Products'} sub={inventory ?
      'Review stock levels and set an alert quantity for each product.' :
      approved ? 'Manage your catalogue and public listings.' : 'Your listings stay private until your farm is approved.'}>
      {inventory && <button className="ws-btn" disabled={loading || alerts.loading} onClick={()=>{reload();alerts.reload()}}>
        <RefreshCw size={16}/>Refresh stock</button>}
      {!inventory && <button className="ws-btn ws-primary" onClick={() => setEdit({ intent: 'new', product: null })}>
        <Plus size={17} />Add product</button>}
    </Head>
    {inventory && !!alerts.data?.length && <details className="ws-review ws-card">
      <summary>Stock alerts · {alerts.data.length}</summary>
      {alerts.data.map(a => <div className="ws-line" key={a.productId}>
        <strong>{a.name}</strong><span>{a.availableQty} / {a.lowStockThreshold} {a.unit.toLowerCase()} threshold</span>
      </div>)}
    </details>}
    <section className="ws-card">
      <div className="ws-toolbar">
        <SearchBox placeholder="Search products" set={s => { setPage(0); setQ(s) }} />
        <select value={stock} aria-label="Stock availability" onChange={e => { setPage(0); setStock(e.target.value) }}>
          <option value="">All stock</option><option value="true">In stock</option><option value="false">Out of stock</option>
        </select>
      </div>
      {error || alerts.error ? <Failure error={error || alerts.error} retry={() => { reload(); if (inventory) alerts.reload() }} /> :
        !data || loading || (inventory && !alerts.data) ? <Skeleton /> : <>
          {data.items.length ? <table aria-label={inventory ? 'Inventory' : 'Product catalogue'}>
            <thead><tr><th>Product</th><th>Category</th><th>Price</th><th>Stock</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody>{data.items.map(p => {
              const low = alerts.data?.some(a => a.productId === p.id)
              const state = inventory ? !p.availableQty ? 'OUT OF STOCK' : low ? 'LOW STOCK' : 'IN STOCK' :
                publication(p, approved)
              return <tr key={p.id}>
                <td><ProductCell product={p} /></td>
                <td data-key="Category">{p.category.replaceAll('-', ' ')}</td>
                <td data-key="Price">{money(p.price)}</td>
                <td data-key="Stock">{p.availableQty} {unit(p.unit)}</td>
                <td data-key="Status"><Badge value={state} /></td>
                <td><div className="ws-actions">
                  {inventory ? <button className="ws-btn" onClick={() => setEdit({ intent: 'stock', product: p })}>Update stock</button> : <>
                    {((approved && !p.moderated) || p.published) && <button className="ws-btn"
                      onClick={() => setEdit({ intent: p.published ? 'unpublish' : 'publish', product: p })}>
                      {p.published ? 'Unpublish' : 'Publish'}
                    </button>}
                    <button className="ws-icon" aria-label={'Edit ' + p.name} title="Edit" onClick={() => setEdit({ intent: 'edit', product: p })}><Pencil size={16} /></button>
                    <button className="ws-icon" aria-label={'Archive ' + p.name} title="Archive" onClick={() => setEdit({ intent: 'archive', product: p })}><Archive size={16} /></button>
                  </>}
                </div></td>
              </tr>
            })}</tbody>
          </table> : <Empty icon={Package} title={q || stock ? 'No matching products' : 'Your catalogue is empty'}>
            {q || stock ? 'Try a different search or stock filter.' : inventory ? <a className="ws-link" href="#farmer/products">Add your first product</a> : 'Use Add product to create your first listing.'}
          </Empty>}
          <Pager {...data} set={setPage} />
        </>}
    </section>
    {!inventory && <PhotoCleanup />}
    {edit && <ProductDialog edit={edit} farm={farm} alerts={alerts.data || []} close={() => setEdit(undefined)} done={reset} />}
  </>
}
