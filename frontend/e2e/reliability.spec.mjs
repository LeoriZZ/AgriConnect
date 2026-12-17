import { test, expect } from '@playwright/test'
import { readFileSync } from 'node:fs'
import { parseEnv } from 'node:util'
import { randomUUID } from 'node:crypto'
import { basename } from 'node:path'
import pg from 'pg'

const root=process.env.LAB_TEST_ROOT
const schema=root && basename(root)
if (!/^it_lab_[a-f0-9]{32}$/.test(schema)) throw Error('Use npm run e2e')
const api='http://127.0.0.1:8183/api/v1'
const keys=JSON.parse(readFileSync(root+'/credentials.json','utf8'))
const env=parseEnv(readFileSync('../.env','utf8'))

async function json(client, path) {
  const result=await client.get(api+path)
  expect(result.status(),path).toBe(200)
  return result.json()
}
async function send(client,path,data,method='POST',multipart) {
  const {token}=await json(client,'/auth/csrf')
  return client.fetch(api+path,{method,data,multipart,headers:{'X-CSRF-TOKEN':token}})
}
async function actor(browser,alias) {
  const context=await browser.newContext()
  const client=context.request
  expect((await json(client,'/environment')).lab).toBe(true)
  const email=alias+'@demo.invalid'
  expect((await send(client,'/auth/login',{email,password:keys[email]})).status()).toBe(200)
  return client
}
async function basket(client,productId) {
  expect((await send(client,'/me/cart',undefined,'DELETE')).status()).toBe(204)
  expect((await send(client,'/me/cart/'+productId,{quantity:1})).status()).toBe(200)
  return {addressId:(await json(client,'/me/addresses'))[0].id,idempotencyKey:randomUUID()}
}

test('journey E · roles, CSRF, expired sessions and invalid files',async({browser})=>{
  const buyer=await actor(browser,'buyer-a')
  const farmer=await actor(browser,'grower-a')
  expect((await buyer.get(api+'/admin/users')).status()).toBe(403)
  expect((await farmer.get(api+'/me/cart')).status()).toBe(403)
  expect((await buyer.post(api+'/me/cart/1',{data:{quantity:1}})).status()).toBe(403)
  const file={name:'vegetables.png',mimeType:'image/png',buffer:Buffer.from('not a photo')}
  expect((await send(buyer,'/me/images',undefined,'POST',{file})).status()).toBe(403)
  expect((await send(farmer,'/me/images',undefined,'POST',{file})).status()).toBe(400)
  const big={...file,buffer:Buffer.alloc(5242881)}
  expect((await send(farmer,'/me/images',undefined,'POST',{file:big})).status()).toBe(413)
  const other=await actor(browser,'buyer-a')
  const fresh=randomUUID()
  expect((await send(other,'/auth/password',{currentPassword:keys['buyer-a@demo.invalid'],password:fresh,confirmation:fresh},'PUT')).status()).toBe(204)
  expect((await buyer.get(api+'/me/profile')).status()).toBe(401)
  const email='buyer-a@demo.invalid'
  expect((await send(other,'/auth/login',{email,password:fresh})).status()).toBe(200)
  expect((await send(other,'/auth/password',{currentPassword:fresh,password:keys[email],confirmation:keys[email]},'PUT')).status()).toBe(204)
})

test('journey E · one remaining unit, simultaneous checkout, replay and private orders',async({browser})=>{
  const a=await actor(browser,'buyer-a')
  const b=await actor(browser,'buyer-b')
  const seller=await actor(browser,'grower-a')
  const product=(await json(seller,'/me/products')).items[0]
  const id=product.id
  const stock=qty=>send(seller,'/me/products/'+id+'/stock',{availableQty:qty,lowStockThreshold:1},'PUT')
  expect((await stock(1)).status()).toBe(200)
  const carts=await Promise.all([basket(a,id),basket(b,id)])
  const result=await Promise.all([a,b].map((client,i)=>send(client,'/me/orders',carts[i])))
  expect(result.map(r=>r.status()).sort()).toEqual([200,409])
  const i=result.findIndex(r=>r.ok())
  const order=await result[i].json()
  const [winner,other]=i===0?[a,b]:[b,a]
  expect((await other.get(api+'/me/orders/'+order.id)).status()).toBe(404)
  expect((await json(other,'/me/cart')).items[0].purchasable).toBe(false)
  const replay=await send(winner,'/me/orders',carts[i])
  expect((await replay.json()).id).toBe(order.id)
  expect((await json(winner,'/products/'+id)).availableQty).toBe(0)
  expect((await send(winner,'/me/orders/'+order.id+'/cancel')).status()).toBe(200)
  expect((await json(winner,'/products/'+id)).availableQty).toBe(1)
  await send(other,'/me/cart',undefined,'DELETE')
  await stock(product.availableQty)
})

test('journey E · late database failure rolls back the order, inventory and cart together',async({browser})=>{
  const buyer=await actor(browser,'buyer-b')
  const product=(await json(buyer,'/products?available=true')).items.find(p=>p.availableQty>=1)
  const checkout=await basket(buyer,product.id)
  const count=(await json(buyer,'/me/orders')).length
  const db=new pg.Client({host:'127.0.0.1',port:Number(env.POSTGRES_PORT),database:env.POSTGRES_DB,
    user:env.POSTGRES_USER,password:env.POSTGRES_PASSWORD})
  await db.connect()
  try {
    await db.query('set search_path to '+schema)
    expect((await db.query('select current_schema() as name from lab_marker')).rows[0].name).toBe(schema)
    await db.query("create function fail_cart_clear() returns trigger language plpgsql as $$ begin raise exception 'rollback check' using errcode='23514'; end $$")
    await db.query("create trigger fail_cart before delete on cart_items for each row execute function fail_cart_clear()")
    try {
      expect((await send(buyer,'/me/orders',checkout)).status()).toBe(409)
    } finally {
      await db.query("drop trigger fail_cart on cart_items")
      await db.query("drop function fail_cart_clear()")
    }
    expect((await json(buyer,'/me/orders')).length).toBe(count)
    expect((await json(buyer,'/products/'+product.id)).availableQty).toBe(product.availableQty)
    expect((await json(buyer,'/me/cart')).items).toHaveLength(1)
  } finally { await db.end() }
})
