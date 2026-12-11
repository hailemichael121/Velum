import { chromium } from '/home/yihun/Desktop/Kakeibo/node_modules/playwright/index.mjs';

const base = process.env.VELUM_URL || 'http://127.0.0.1:4174/';
const out = '/home/yihun/Desktop/Velum/screens';
const browser = await chromium.launch({ executablePath: '/usr/bin/google-chrome', args: ['--no-sandbox'] });
const page = await browser.newPage({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 1 });
await page.addInitScript(() => {
  localStorage.clear();
  localStorage.setItem('dev-today-v2', JSON.stringify([
    { id:'p1', t:'Review the onboarding pull request', m:'Check empty states and copy', g:'Work', h:'', n:'', s:[], d:false, a:false, c:Date.now(), u:Date.now(), f:0 },
    { id:'p2', t:'Draft the weekly update', m:'Three wins and next steps', g:'', h:'', n:'', s:[], d:false, a:false, c:Date.now(), u:Date.now(), f:0 },
    { id:'p3', t:'Send the November invoice', m:'', g:'', h:'', n:'', s:[], d:true, a:false, c:Date.now(), u:Date.now(), f:Date.now() },
    { id:'p4', t:'Old laptop setup notes', m:'', g:'', h:'', n:'', s:[], d:true, a:true, c:Date.now(), u:Date.now(), f:Date.now() }
  ]));
});
await page.goto(base, { waitUntil: 'networkidle' });
await page.waitForTimeout(1500);
await page.screenshot({ path: `${out}/01-home-playwright.png`, fullPage: true });
if (await page.locator('.tour.on').count()) await page.locator('.tx').click();
await page.locator('#seg button[data-f="done"]').click();
await page.waitForTimeout(500);
if (await page.locator('.tour.on').count()) await page.locator('.tx').click();
await page.screenshot({ path: `${out}/03-done-playwright.png`, fullPage: true });
await page.locator('#seg button[data-f="archive"]').click();
await page.waitForTimeout(500);
if (await page.locator('.tour.on').count()) await page.locator('.tx').click();
await page.screenshot({ path: `${out}/04-archive-playwright.png`, fullPage: true });
await page.locator('#ai').click();
await page.waitForTimeout(700);
if (await page.locator('.tour.on').count()) await page.locator('.tx').click();
await page.screenshot({ path: `${out}/10-assistant-playwright.png`, fullPage: true });
await page.locator('#cmin').click();
await page.evaluate(() => document.body.classList.remove('cal-on', 'set-on', 'chat-on'));
await page.locator('.calw').click({ force: true }).catch(() => {});
await page.locator('#gear').click({ force: true });
await page.waitForTimeout(500);
if (await page.locator('.tour.on').count()) await page.locator('.tx').click();
await page.locator('#gear').click();
await page.waitForTimeout(500);
await page.screenshot({ path: `${out}/14-settings-playwright.png`, fullPage: true });
await browser.close();
