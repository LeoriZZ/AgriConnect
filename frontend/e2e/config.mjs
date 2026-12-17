import { defineConfig } from '@playwright/test'

export default defineConfig({
  testDir: '.', workers:1, timeout:120000, retries:0,
  reporter:'list', outputDir:'../../.local/browser-results',
  expect:{ timeout:12000 },
  use:{baseURL:'http://127.0.0.1:5176',channel:process.env.PW_CHANNEL || 'msedge',
    viewport:{width:1440,height:900}, reducedMotion:'no-preference', actionTimeout:10000, screenshot:'only-on-failure'},
})
