// Run after packaging the API. Test runs always use a fresh schema and separate ports.
import { randomBytes, randomUUID } from 'node:crypto'
import { readdirSync, rmdirSync, copyFileSync, existsSync, mkdirSync, readFileSync, writeFileSync, rmSync } from 'node:fs'
import { spawn } from 'node:child_process'
import { createServer as portCheck } from 'node:net'
import { once } from 'node:events'
import { setTimeout as delay } from 'node:timers/promises'
import { parseEnv } from 'node:util'
import { resolve } from 'node:path'
import { createServer } from 'vite'
import pg from 'pg'

const load = process.argv.includes('--load')
const testing = load || process.argv.includes('--test')
const schema = testing ? 'it_lab_'+randomUUID().replaceAll('-','') : 'agri_lab'
const root = resolve('../.local',schema)
const port = testing ? 5176 : 5175
const apiPort = testing ? 8183 : 8182
const ui = 'http://127.0.0.1:'+port
const api = 'http://127.0.0.1:'+apiPort+'/api/v1'
// Refuse to send any test credentials to an existing listener.
for (const number of [port,apiPort]) {
  const probe=portCheck()
  probe.listen(number,'127.0.0.1')
  await once(probe,'listening')
  await new Promise(resolve=>probe.close(resolve))
}
const env = parseEnv(readFileSync('../.env','utf8'))
const db = new pg.Client({host:'127.0.0.1',port:Number(env.POSTGRES_PORT),database:env.POSTGRES_DB,
  user:env.POSTGRES_USER,password:env.POSTGRES_PASSWORD})
mkdirSync(root,{recursive:true})
const file = root+'/credentials.json'
await db.connect()
const existing = (await db.query('select to_regnamespace($1) as name',[schema])).rows[0].name
if (existing && (testing || !existsSync(file))) throw Error('Unexpected existing schema or missing local credentials.')
const accounts = ['admin','buyer-a','buyer-b',...'abcdef'.split('').map(c=>'grower-'+c)]
if (!existsSync(file)) writeFileSync(file,JSON.stringify(Object.fromEntries(accounts.map(a=>[a+'@demo.invalid',randomBytes(24).toString('hex')])),null,2),{flag:'wx',mode:0o600})
const secrets = JSON.parse(readFileSync(file,'utf8'))
const credentials = Object.fromEntries(accounts.map(a=>['LAB_'+a.toUpperCase().replace('-','_'),secrets[a+'@demo.invalid']]))
const jar = root+'/api.jar'
copyFileSync('../backend/target/agriconnect-2.0.0-SNAPSHOT.jar',jar)
process.env.VITE_API_BASE_URL = api
let server, java
async function start() {
  java = spawn('java',['-jar',jar,'--server.port='+apiPort,'--server.servlet.session.cookie.name=AGRILAB'+port],{
    cwd:'../backend',stdio:'inherit',env:{...process.env,...env,...credentials,DEV_SCHEMA:schema,AGRI_LAB:'true',
      SPRING_PROFILES_ACTIVE:'dev',DEMO_MODE:'false',DEV_ORIGINS:ui,MAIL_DIR:root+'/mail',IMAGE_STORAGE:'local',IMAGE_DIR:root+'/uploads'}})
  java.on('error',e=>{console.error(e.message)})
  for(let i=0;i<300;i++){
    if(java.exitCode!==null || !java.pid) break
    await delay(500)
    const response=await fetch(api+'/environment').catch(()=>null)
    if(response?.ok && (await response.json()).lab &&
       (await db.query('select initialized from '+schema+'.lab_marker').catch(()=>null))?.rowCount===1) return
  }
  throw Error('Isolated application did not start. Check ports and API log.')
}
async function stop(){
  if(java?.pid && java.exitCode===null && !java.signalCode){const exit=once(java,'exit');java.kill();await exit}
}
process.on('SIGINT',()=>void stop())
process.on('SIGTERM',()=>void stop())
try {
  await start()
  if(load) {
    const { benchmark } = await import('./benchmark.mjs')
    await benchmark(db, schema, api)
  } else {
  server=await createServer({cacheDir:'node_modules/.vite-'+port,server:{host:'127.0.0.1',port,strictPort:true}})
  await server.listen()
  console.log('Local fictional marketplace',ui,'Credentials',file)
  if(!testing) {
    const [code]=await once(java,'exit')
    if(code) process.exitCode=code
  }
  else {
    const run=async name=>{
      const proc=spawn(process.execPath,['node_modules/@playwright/test/cli.js','test','--config=e2e/config.mjs','--grep',name],{
        stdio:'inherit',env:{...process.env,LAB_TEST_ROOT:root}})
      if((await once(proc,'exit'))[0]!==0) throw Error('Browser tests failed')
    }
    if(process.argv.includes('--recovery')) await run('keyboard recovery')
    else {
      await run('journey')
      await stop()
      await start()
      await run('restart')
    }
  }
  }
} finally {
  await server?.close()
  await stop()
  if(testing && /^it_lab_[0-9a-f]{32}$/.test(schema) && !existing){
    await db.query('drop schema if exists '+schema+' cascade')
    rmSync(file,{force:true})
    rmSync(jar,{force:true})
    rmSync(root+'/state.json',{force:true})
    rmSync(root+'/mfa.key',{force:true})
    const mail=root+'/mail'
    if(existsSync(mail)){
      for(const name of readdirSync(mail)) if(/^[0-9a-f-]{36}\.txt$/.test(name)) rmSync(mail+'/'+name)
      rmdirSync(mail)
    }
    const uploads=root+'/uploads'
    if(existsSync(uploads)){
      for (const name of readdirSync(uploads)) if(/^[0-9a-f-]{36}\.jpg$/.test(name)) rmSync(uploads+'/'+name)
      rmdirSync(uploads)
    }
    rmdirSync(root)
  }
  await db.end()
}
