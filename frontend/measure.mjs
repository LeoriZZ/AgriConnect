// Read-only comparison against the running local lab. No demo credentials needed.
import { chromium, firefox, webkit } from '@playwright/test'
import { preview } from 'vite'
import { mkdirSync } from 'node:fs'
import assert from 'node:assert/strict'

const label = process.argv[2] === 'before' ? 'before' : 'after'
const out = '../.local/p8-' + label
mkdirSync(out, {recursive:true})
const origin = 'http://127.0.0.1:5177/'
const host = await preview({preview:{host:'127.0.0.1', port:5177, strictPort:true,
  proxy:{'/api':{target:'http://127.0.0.1:8182',changeOrigin:true}}}})
const api = 'http://127.0.0.1:8182/api/v1/'
const quantile = (array,p=.5) => array.slice().sort((a,b)=>a-b)[Math.ceil(array.length*p)-1]
async function visit(browser,width,name,route,selector,capture) {
  const page = await browser.newPage({viewport:{width,height:width===390?844:960}})
  const errors = []
  page.on('pageerror',e=>errors.push(e.message))
  page.on('response',r=>{if(r.status()>=400) errors.push(r.status()+' '+r.url())})
  page.on('requestfailed',r=>{if(!/abort|cancel/i.test(r.failure()?.errorText)) errors.push(r.url())})
  page.on('console',m=>{if(m.type()==='error')errors.push(m.text())})
  await page.addInitScript(()=>{
    window.metrics = {lcp:0,cls:0}
    for (const type of ['largest-contentful-paint','layout-shift']) {
      if (PerformanceObserver.supportedEntryTypes.includes(type)) new PerformanceObserver(list=>{
        for (const e of list.getEntries()) {
          if(type==='layout-shift'){if(!e.hadRecentInput) window.metrics.cls+=e.value}
          else window.metrics.lcp=e.startTime
        }
      }).observe({type,buffered:true})
    }
  })
  await page.goto(origin+route)
  await page.locator(selector).first().waitFor({timeout:10000})
  await page.evaluate(()=>document.fonts.ready)
  await page.waitForLoadState('networkidle')
  const result = await page.evaluate(()=>{
    const resources = performance.getEntriesByType('resource')
    return {...window.metrics,fcp:performance.getEntriesByName('first-contentful-paint')[0]?.startTime,
      requests:resources.length, bytes:resources.reduce((sum,r)=>sum+r.encodedBodySize,0),
      apiBytes:resources.filter(r=>r.name.includes('/api/')).reduce((sum,r)=>sum+r.encodedBodySize,0),
      overflow:document.documentElement.scrollWidth-innerWidth}
  })
  if(capture)await page.screenshot({path:out+'/'+name+'-'+width+'.jpg',quality:93})
  await page.close()
  assert.deepEqual(errors,[])
  assert.equal(result.overflow,0)
  return result
}
try {
  const smoke = process.argv[3]
  const browser = await ({firefox,webkit}[smoke]||chromium).launch(smoke?{}:{channel:'msedge'})
  try {
    console.log(browser.version())
    for(const [name,route,selector] of [['home','','.ag-card'],['shop','#shop','.ag-card'],['season','#seasons','h1'],...(smoke?[['forgot','#forgot','input[name=email]'],['login','#login','input[name=password]']]:[])]){
      for (const width of smoke?[390,768,1024,1440,1920]:[1440,390]){
        const rows=[]
        for(let i=0;i<(smoke?1:width===390?1:6);i++) rows.push(await visit(browser,width,name,route,selector,!smoke&&i===0))
        if(rows.length>1) rows.shift()
        console.log(name,width,JSON.stringify(Object.fromEntries(Object.keys(rows[0]).map(k=>[k,quantile(rows.map(r=>r[k]))]))))
      }
    }
    if(!smoke) for(const path of ['products?available=true&size=24','products?available=true&size=4','farmers?page=0','harvest?month=12']) {
      const times=[]
      for(let i=0;i<25;i++){
        const start=performance.now()
        const res=await fetch(api+path)
        assert.equal(res.status,200)
        await res.json()
        if(i>=5)times.push(performance.now()-start)
      }
      console.log(path,quantile(times),quantile(times,.95))
    }
  } finally {await browser.close()}
} finally {await host.close()}
