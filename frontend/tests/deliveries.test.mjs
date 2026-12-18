import test from 'node:test'
import assert from 'node:assert/strict'
import { trend } from '../src/features/workspace/reports.ts'

const today=new Date('2026-06-01T10:00:00Z')
const summary={orders:8,pending:4,buckets:[
  {day:'2026-05-31',status:'DELIVERED',orders:2,revenue:10.35},
  {day:'2026-06-01',status:'PENDING',orders:4,revenue:500},
  {day:'2026-06-01',status:'CANCELLED',orders:1,revenue:23},
  {day:'2026-06-01',status:'DELIVERED',orders:1,revenue:56.72},
]}
test('daily delivery aggregates exclude open and cancelled values',()=>{
  const rows=trend(summary,true,today)
  assert.equal(rows.at(-1).Revenue,56.72)
  assert.equal(rows.at(-1).Open,4)
  assert.equal(rows.at(-1).Cancelled,1)
  assert.equal(rows.at(-2).Delivered,2)
})
test('monthly buckets cross the Indian calendar boundary without duplicate revenue',()=>{
  const rows=trend(summary,false,today)
  assert.equal(rows.at(-2).Revenue,10.35)
  assert.equal(rows.at(-1).Delivered,1)
  assert.equal(rows.length,6)
})
