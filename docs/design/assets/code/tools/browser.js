/* Opens page.html in the installed Chrome, several pages at once. Needs Playwright: PLAYWRIGHT=<folder of playwright-core> */
const path = require('path');
const { chromium } = require(process.env.PLAYWRIGHT || 'playwright-core');
global.window = {};
require('../pictures.js');
const all = Object.values(window.PICTURES).flat().filter((p) => p[2]).map(([name, , job]) => ({ name, ...job })).concat(Object.entries(window.AGAIN).map(([name, job]) => ({ name, ...job })));
exports.all = all;
exports.run = async (jobs, each, scale = 2) => {
  const browser = await chromium.launch({ channel: 'chrome', args: ['--allow-file-access-from-files'] });
  let next = 0;
  await Promise.all(Array.from({ length: 6 }, async () => {
    const page = await (await browser.newContext({ deviceScaleFactor: scale })).newPage();
    page.on('pageerror', (e) => { console.error('page error', e.message); process.exitCode = 1; });
    await page.goto('file://' + path.resolve(__dirname, '../page.html')); await page.waitForSelector('[data-ready]', { state: 'attached', timeout: 8000 });
    while (next < jobs.length) {
      const job = jobs[next++]; await page.setViewportSize({ width: job.w || 390, height: job.h || 844 });
      await page.evaluate((x) => show(x), { at: 3.1, ...job }); await page.waitForTimeout(60);
      if (/scroll/.test(JSON.stringify(job))) await page.evaluate((y) => { document.querySelector('.body').scrollTop = y; }, job.scroll);
      await each(page, job);
    }
  }));
  await browser.close();
};
