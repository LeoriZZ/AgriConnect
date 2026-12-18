import { test } from 'node:test'
import assert from 'node:assert/strict'
import { distance, matches, harvestAge, upcoming, firstAvailablePrice } from '../src/features/agriculture/guide.ts'

test('manual discovery returns approximate distance only for valid shared points',()=>{
  const farm={latitude:0,longitude:1}
  assert.equal(distance(0,0,farm),111)
  assert.equal(distance(0,1,farm),0)
  assert.equal(distance(91,1,farm),null)
  assert.equal(distance(0,1,{latitude:null,longitude:null}),null)
})
test('farm search combines optional public name, place, category and verification',()=>{
  const farm={publicName:'Kiran',farmName:'Grove',district:'Kolar',state:'Karnataka',city:'Malur',categories:['Fruits'],verified:true}
  for(const area of ['Kolar','Malur','Karnataka']) assert.ok(matches(farm,'kIR',area,'Fruits',true))
  assert.equal(matches(farm,'Grove','Mysuru','',false),false)
  assert.equal(matches(farm,'Grove','','Grains',false),false)
  assert.equal(matches({...farm,verified:false},'Grove','','',true),false)
})
test('upcoming calendar windows cross December without repeating continuing crops',()=>{
  assert.deepEqual(upcoming([{months:[1,12]},{months:[1,2]}],12),[{months:[1,2]}])
})
test('harvest age counts calendar days over a leap day',()=>{
  assert.equal(harvestAge('2024-02-28','2024-03-01'),2)
})
test('a sold-out offer cannot set the lowest available price',()=>{
  const offers=[{listing:{farmer:'a',available:false},perUnit:10},{listing:{farmer:'b',available:true},perUnit:20},
    {listing:{farmer:'c',available:true},perUnit:30}]
  assert.equal(firstAvailablePrice(offers),20)
})
test('one seller or just one stocked farm does not earn a price comparison label',()=>{
  const offer={listing:{farmer:'a',available:true},perUnit:20}
  assert.equal(firstAvailablePrice([offer,offer]),undefined)
  assert.equal(firstAvailablePrice([]),undefined)
})
