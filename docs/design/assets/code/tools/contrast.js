/* Measures the contrast in the pictures: node tools/contrast.js <out.json> [set …]. For every text and icon it takes the picture with and
   without it and compares its color with the worst point behind it. For every edge and fill that is the only sign of a control it compares
   the pixels on both sides. Prints what stays under the limit. */
const fs = require('fs'), { all, run } = require('./browser.js');
const [out, ...sets] = process.argv.slice(2), only = process.env.ONLY;
const result = {};
const inPage = async ([withText, bare]) => {
  const px = async (b64) => { const im = new Image(); im.src = 'data:image/png;base64,' + b64; await im.decode(); const c = document.createElement('canvas'); c.width = im.width; c.height = im.height; const x = c.getContext('2d', { willReadFrequently: true }); x.drawImage(im, 0, 0); return x; };
  const A = await px(withText), B = await px(bare), S = devicePixelRatio, W = A.canvas.width, H = A.canvas.height;
  const lum = (r, g, b) => { const f = (v) => ((v /= 255) <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4); return 0.2126 * f(r) + 0.7152 * f(g) + 0.0722 * f(b); };
  const ratio = (a, b) => (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
  const phone = document.getElementById('phone').getBoundingClientRect(), list = [];
  const over = document.querySelector('#phone .scrim');
  const visible = (el, r) => { /* what the scrolling part cuts off, a sheet covers or nobody sees doesn't count */
    if ((over && !over.contains(el)) || getComputedStyle(el).visibility === 'hidden') return false;
    const x = r.left + r.width / 2, y = r.top + r.height / 2; if (x < 0 || y < 0 || x > phone.width || y > phone.height || r.width < 2 || r.height < 2) return false;
    const cam = el.closest('.picture'); if (cam) { const b = cam.getBoundingClientRect(); if (x - r.width / 2 < b.left || x + r.width / 2 > b.right || y < b.top || y > b.bottom) return false; } const box = el.closest('.body'); if (box) { const b = box.getBoundingClientRect(); if (r.top < b.top - 1 || r.bottom > b.bottom + 1) return false; } return true; };
  const color = (el, prop) => getComputedStyle(el)[prop].match(/[\d.]+/g).map(Number);
  const name = (el) => { const p = el.closest('.btn,.out-btn,.say,.seg,.week,.switch,.status,.alarm,.row,.field,.keys,.top,.task,.pair,.scale,.head,.plate'); return (p ? '.' + [...p.classList].slice(0, 2).join('.') : el.tagName.toLowerCase()); };
  const walk = document.createTreeWalker(document.getElementById('phone'), NodeFilter.SHOW_TEXT);
  const look = (el, r, rgb, big, what, style) => {
    const fg = lum(...rgb), x0 = Math.max(0, Math.floor(r.left * S)), y0 = Math.max(0, Math.floor(r.top * S)), w = Math.min(W - x0, Math.ceil(r.width * S)), h = Math.min(H - y0, Math.ceil(r.height * S)); if (w < 1 || h < 1) return;
    const a = A.getImageData(x0, y0, w, h).data, b = B.getImageData(x0, y0, w, h).data; let worst = 99;
    for (let i = 0; i < a.length; i += 4) if (Math.abs(a[i] - b[i]) + Math.abs(a[i + 1] - b[i + 1]) + Math.abs(a[i + 2] - b[i + 2]) > 60 && Math.abs(a[i] - rgb[0]) + Math.abs(a[i + 1] - rgb[1]) + Math.abs(a[i + 2] - rgb[2]) < 60 /* its own stroke, not a neighbour's */) worst = Math.min(worst, ratio(fg, lum(b[i], b[i + 1], b[i + 2])));
    if (worst < 99) list.push({ what, style, at: name(el), ratio: worst, min: big ? 3 : 4.5 });
  };
  while (walk.nextNode()) {
    const t = walk.currentNode, el = t.parentElement; if (!t.data.trim() || el.closest('[disabled],.fill,[data-skip]')) continue;
    const range = document.createRange(); range.selectNodeContents(t); const cs = getComputedStyle(el), size = parseFloat(cs.fontSize), sp = size / (document.getElementById('phone').classList.contains('big') ? 1.3 : 1);
    for (const r of range.getClientRects()) if (visible(el, r)) look(el, r, color(el, 'color'), sp >= 24 || (sp >= 19 && +cs.fontWeight >= 700), t.data.trim().slice(0, 40), `${Math.round(sp)} sp, ${cs.fontWeight}`);
  }
  for (const el of document.querySelectorAll('#phone svg.ic, #phone .status svg')) { const r = el.getBoundingClientRect(); if (!el.closest('[disabled],.fill,[data-skip]') && visible(el, r)) look(el, r, color(el, 'color'), true, 'icon', el.closest('.status') ? 'status bar icons' : 'icons'); }
  /* edges and fills (the plate behind the number keys is left out: the numbers show where to tap): walk from outside to inside across the middle of the left side, and keep the strongest step */
  for (const el of document.querySelectorAll('#phone :is(.btn,.seg,.field,.out-btn,.switch i,.week span,.track i,.scale,.pair,.aim,.edge,.seg [aria-checked=true],.scale .need,.scale .best,.tiles button,.slot,.calm i,.chain i,.stick i,.lengths button,.problem,.days .up,.days .stop,.days .sn,.days .no,.sample,.sets .show,.read,.tag)')) {
    const r = el.getBoundingClientRect(); if (el.closest('[disabled]') || !visible(el, r)) continue;
    const y = Math.round((r.top + r.height / 2) * S), line = []; for (let x = Math.round((r.left - 5) * S); x < (r.left + 7) * S; x++) if (x >= 0 && x < W) { const d = A.getImageData(x, y, 1, 1).data; line.push(lum(d[0], d[1], d[2])); }
    let best = 1; for (const a of line.slice(0, 7)) for (const b of line) best = Math.max(best, ratio(a, b));
    const part = ['btn', 'out-btn', 'seg', 'field', 'switch', 'week', 'track', 'scale', 'pair', 'aim', 'tiles', 'slot', 'calm', 'chain', 'stick', 'lengths', 'problem', 'days', 'sample', 'sets', 'read', 'tag'].find((c) => el.classList.contains(c)) || ['switch', 'week', 'track', 'scale', 'tiles', 'calm', 'chain', 'stick', 'lengths', 'days', 'sets', 'seg'].find((c) => el.closest('.' + c));
    if (line.length > 10) list.push({ what: 'edge', style: part, at: name(el) + (el.matches('.switch i') ? (el.closest('[aria-checked=true]') ? ' on' : ' off') : el.getAttribute('aria-checked') === 'true' || (el.parentElement && el.parentElement.getAttribute('aria-checked') === 'true') ? ' chosen' : ''), ratio: best, min: 3 });
  }
  return list;
};
(async () => {
  for (const set of sets.length ? sets : ['daybreak', 'graphite', 'cobalt']) await run(all.filter((j) => !only || j.name.includes(only)).map((j) => ({ ...j, set })), async (page, job) => {
    const a = await page.screenshot(); await page.addStyleTag({ content: '#phone *{color:transparent!important}#phone svg.ic,#phone .status svg,#phone .caret{visibility:hidden!important}' });
    const b = await page.screenshot(); await page.evaluate(() => document.head.lastElementChild.remove());
    (result[job.name] = result[job.name] || {})[set] = await page.evaluate(inPage, [a.toString('base64'), b.toString('base64')]);
  }, 1.5);
  let bad = 0; const seen = new Set();
  for (const [name, x] of Object.entries(result)) for (const [set, l] of Object.entries(x)) for (const m of l) if (m.ratio < m.min - 0.005) { bad++; const k = `${set} ${name}: ${m.what} ${m.at} ${m.ratio.toFixed(2)} < ${m.min}`; if (!seen.has(k)) { seen.add(k); console.log(k); } }
  fs.writeFileSync(out, JSON.stringify(result)); console.log(Object.keys(result).length, 'screens,', bad, 'under the limit');
})();
