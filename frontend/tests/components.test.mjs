import { after, before, test } from 'node:test'
import assert from 'node:assert/strict'
import { createElement } from 'react'
import { renderToStaticMarkup } from 'react-dom/server'
import { createServer } from 'vite'

let server
before(async () => {
  server = await createServer({ server: { middlewareMode: true, hmr: false }, optimizeDeps: { noDiscovery: true } })
})
after(async () => { await server?.close() })

const render = (component, props) => renderToStaticMarkup(createElement(component, props))

test('verification text is shown only when the API provides approval', async () => {
  const { Verification } = await server.ssrLoadModule('/src/features/catalog/FarmCard.tsx')
  assert.equal(render(Verification, { farm: { verified: false } }), '')
  assert.match(render(Verification, { farm: { verified: true, demo: false } }), /Verified farm/)
  assert.match(render(Verification, { farm: { verified: true, demo: true } }), /Verified demo farm/)
})

test('product metadata resolves local images with an accessible fallback', async () => {
  const { ProduceImage } = await server.ssrLoadModule('/src/components/ProduceImage.tsx')
  const product = { category: 'fruits', name: 'Orchard fruit', images: [] }
  assert.match(render(ProduceImage, { product }), /category illustration/)
  product.images.push({ storageKey: 'produce/tile-2', altText: 'Mango & leaves' })
  assert.match(render(ProduceImage, { product }), /alt="Mango &amp; leaves"/)
  product.images.push({ storageKey: 'produce/tile-25', altText: 'Another view' })
  assert.match(render(ProduceImage, { product, index: 1 }), /pantry.webp/)
})

test('pagination keeps links in bounds and marks the current page', async () => {
  const { Pages } = await server.ssrLoadModule('/src/features/catalog/Listing.tsx')
  const link = index => '#shop?page=' + index
  const last = render(Pages, { result: { page: 1, size: 12, total: 16 }, link })
  assert.match(last, /Previous page/)
  assert.match(last, /aria-current="page"/)
  assert.doesNotMatch(last, /Next page/)
  assert.equal(render(Pages, { result: { page: 0, size: 12, total: 10 }, link }), '')
})

test('empty ratings stay absent and genuine ratings use the database count', async () => {
  const { Rating } = await server.ssrLoadModule('/src/features/catalog/Reviews.tsx')
  assert.equal(render(Rating,{product:{averageRating:null,reviewCount:0}}),'')
  assert.match(render(Rating,{product:{averageRating:4.5,reviewCount:2}}),/4.5 \/ 5 · 2 reviews/)
  assert.match(render(Rating,{product:{averageRating:3,reviewCount:1}}),/3.0 \/ 5 · 1 review</)
})

test('uploaded gallery photo uses the API, authenticated loading and escaped alt text', async () => {
  const { ProduceImage } = await server.ssrLoadModule('/src/components/ProduceImage.tsx')
  const product = {name:'Basket',images:[{storageKey:'uploads/abc',altText:'Green & red'}]}
  const html = render(ProduceImage,{product})
  assert.match(html,/\/api\/v1\/media\/abc/)
  assert.match(html,/Green &amp; red/)
  assert.match(html,/use-credentials/)
})
