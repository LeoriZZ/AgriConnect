import { test,expect } from '@playwright/test'
import { AxeBuilder } from '@axe-core/playwright'
import { readdirSync,readFileSync,mkdirSync } from 'node:fs'
import { randomUUID } from 'node:crypto'
import { basename } from 'node:path'

const root=process.env.LAB_TEST_ROOT
if(!root || !/^it_lab_[a-f0-9]{32}$/.test(basename(root))) throw Error('Isolated lab required')
const out='../.local/p8-gallery'
mkdirSync(out,{recursive:true})
function message(email,route) {
  const dir=root+'/mail/'
  const letter=readdirSync(dir).map(f=>readFileSync(dir+f,'utf8'))
    .find(text=>text.startsWith('To: '+email+'\n') && text.includes('#'+route+'?token='))
  if(!letter) throw Error('No local letter')
  return letter.split('\n')[2]
}

test('journey · keyboard recovery, private links and new password',async({browser})=>{
  const context=await browser.newContext({baseURL:'http://127.0.0.1:5176'})
  const page=await context.newPage()
  const email=randomUUID()+'@test.invalid',password=randomUUID(),next=randomUUID()
  const fill=async fields=>{
    for(const [name,value] of Object.entries(fields)) await page.locator('[name="'+name+'"]').fill(value)
  }
  const press=name=>page.getByRole('button',{name,exact:true}).click()
  async function check(label){
    await page.evaluate(()=>document.fonts.ready)
    await page.locator('.site-toast').first().waitFor({state:'hidden'})
    for(const width of [390,768,1024,1440,1920]){
      await page.setViewportSize({width,height:width===390?844:960})
      expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true)
      if(width===390 || width===1440){
        await page.screenshot({path:out+'/'+label+'-'+width+'.jpg',quality:90,animations:'disabled'})
        const scan=await new AxeBuilder({page}).withTags(['wcag2a','wcag2aa','wcag21aa','wcag22aa']).analyze()
        expect(scan.violations.map(v=>v.id)).toEqual([])
      }
    }
  }
  await page.goto('/#register')
  await fill({fullName:'Guest Reviewer',email,password,confirmation:password})
  await press('Create account')
  await expect(page).toHaveURL(/#account$/)
  await page.waitForLoadState('networkidle')
  await context.clearCookies()
  await page.goto(message(email,'verify'))
  await expect(page.getByLabel('Registration password',{exact:true})).toBeVisible()
  expect(page.url().includes('token=')).toBe(false)
  await check('verify')
  await fill({password})
  await press('Verify email')
  await expect(page.getByRole('heading',{name:'Email verified'})).toBeVisible()
  await page.goto('/#login')
  await page.getByRole('link',{name:'Forgot password?'}).focus()
  await page.keyboard.press('Enter')
  await expect(page.getByRole('heading',{name:'Forgot password?'})).toBeVisible()
  await check('forgot')
  await fill({email})
  await press('Send reset link')
  await expect(page.getByRole('heading',{name:'Check your email'})).toBeVisible()
  await page.goto(message(email,'reset'))
  await expect(page.getByRole('heading',{name:'A new password'})).toBeVisible()
  await check('reset')
  await fill({password:next,confirmation:next})
  await press('Update password')
  await expect(page.getByRole('heading',{name:'Password updated'})).toBeVisible()
  await page.goto('/#login')
  await fill({email,password:next})
  await press('Sign in')
  await expect(page).toHaveURL(/#account$/)
  await page.goto('/#account/wishlist')
  await expect(page.getByText('Save your favourites')).toBeVisible()
  await context.close()
})
