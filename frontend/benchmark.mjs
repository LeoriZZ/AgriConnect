// Run through lab.mjs --load. Never modify the persistent demonstration schema.
export async function benchmark(db, schema, api) {
  if (!/^it_lab_[0-9a-f]{32}$/.test(schema) || api !== 'http://127.0.0.1:8183/api/v1') throw Error('Unsafe benchmark target')
  await db.query('set search_path to '+schema)
  await db.query(`
    with added as (
      insert into products(farmer_id,category_id,name,description,price,unit,harvest_date,published,crop)
      select farmer_id, category_id, name || ' ' || n, description, price+n, unit, current_date,true,crop
      from products cross join generate_series(1,40) n returning id
    ) insert into inventory select id, 100, 5 from added`)
  for(const table of ['products','inventory']) await db.query('analyze '+table)
  console.log('Listings', (await db.query('select count(*) from products')).rows[0].count)
  const paths=['products?available=true&size=24','products?available=true&size=4','farmers?page=0','harvest?month=12']
  const samples=paths.map(()=>[])
  let errors=0
  async function worker(id, rounds, record) {
    for(let i=0;i<rounds;i++) {
      const k=(i+id)%paths.length
      const start=performance.now()
      try {
        const res=await fetch(api+'/'+paths[k],{signal:AbortSignal.timeout(15000)})
        if(!res.ok || !(await res.json())) throw Error('Response')
        if(record) samples[k].push(performance.now()-start)
      } catch { errors++ }
    }
  }
  const run=(rounds,record)=>Promise.all(Array.from({length:6},(_,id)=>worker(id,rounds,record)))
  await run(12,false)
  if(errors) throw Error('Warm-up failed')
  const t=performance.now()
  await run(80,true)
  console.log('Successful requests/s', ((480-errors)*1000/(performance.now()-t)).toFixed(2),'Errors',errors,'of 480')
  for(const [i,result] of samples.entries()) {
    result.sort((a,b)=>a-b)
    console.log(paths[i], 'median/p95 (ms)',...[.5,.95].map(p=>result[Math.ceil(p*result.length)-1]?.toFixed(2)))
  }
  if(errors) throw Error('Request errors')
}
