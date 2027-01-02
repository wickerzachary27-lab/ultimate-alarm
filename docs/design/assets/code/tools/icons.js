/* Writes every icon and the launcher icon in its layers to ../../icons as SVG: node tools/icons.js
   The one-colour layer needs a real gap between the two digits, because Android's vector files have no masks. So its zero is
   worked out as an outline: everything inside the zero's line that keeps its distance from the seven. */
const fs = require('fs'), path = require('path'), { run } = require('./browser.js');
const dir = path.resolve(__dirname, '../../icons'); fs.mkdirSync(dir, { recursive: true });
const save = (name, size, inner, attrs = '') => fs.writeFileSync(`${dir}/${name}.svg`, `<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="0 0 ${size} ${size}"${attrs}>${inner}</svg>\n`);
run([{ screen: 'launcher' }], async (page) => {
  const got = await page.evaluate(() => {
    const host = document.body.appendChild(document.createElementNS('http://www.w3.org/2000/svg', 'svg')); host.setAttribute('viewBox', '0 0 108 108');
    const middle = (d, x, y, r, s) => { /* the middle line of a digit, in the icon's own units */
      const p = document.createElementNS('http://www.w3.org/2000/svg', 'path'); p.setAttribute('d', digitPath(d)); host.appendChild(p);
      const a = r * Math.PI / 180, n = p.getTotalLength(), out = []; for (let i = 0; i <= 600; i++) { const q = p.getPointAtLength(n * i / 600), X = q.x * s, Y = q.y * s; out.push([x + X * Math.cos(a) - Y * Math.sin(a), y + X * Math.sin(a) + Y * Math.cos(a)]); } return out; };
    const zero = middle(0, 45, 63.5, 64, 0.29), seven = middle(7, 67, 53.5, 0, 0.37);
    const far = (line, x, y) => { let best = 1e9; for (let i = 1; i < line.length; i++) { const [ax, ay] = line[i - 1], [bx, by] = line[i], dx = bx - ax, dy = by - ay, l = dx * dx + dy * dy, t = l ? Math.max(0, Math.min(1, ((x - ax) * dx + (y - ay) * dy) / l)) : 0; best = Math.min(best, Math.hypot(x - ax - t * dx, y - ay - t * dy)); } return best; };
    const f = (x, y) => Math.max(far(zero, x, y) - 15 * 0.29, 25 * 0.37 - far(seven, x, y));
    /* walk round the area where f is below zero, cell by cell */
    const STEP = 0.4, N = 180, O = 18, v = []; for (let j = 0; j <= N; j++) { v.push([]); for (let i = 0; i <= N; i++) v[j].push(f(O + i * STEP, O + j * STEP)); }
    const next = new Map(), key = (p) => p.map((n) => n.toFixed(4)).join(), cut = (i, j, k, l) => { const a = v[j][i], b = v[l][k], t = a / (a - b); return [O + (i + (k - i) * t) * STEP, O + (j + (l - j) * t) * STEP]; };
    for (let j = 0; j < N; j++) for (let i = 0; i < N; i++) {
      const c = [[i, j], [i + 1, j], [i + 1, j + 1], [i, j + 1]], inside = c.map(([a, b]) => v[b][a] < 0), ends = [];
      for (let e = 0; e < 4; e++) { const a = c[e], b = c[(e + 1) % 4]; if (inside[e] !== inside[(e + 1) % 4]) ends.push([inside[e], a[0] + a[1] * 1e4 < b[0] + b[1] * 1e4 ? cut(...a, ...b) : cut(...b, ...a)]); }
      const leave = ends.filter((x) => x[0]), enter = ends.filter((x) => !x[0]); leave.forEach((x, n) => next.set(key(x[1]), [x[1], enter[n][1]]));
    }
    const loops = []; while (next.size) { const [k0, [p0, q0]] = next.entries().next().value; next.delete(k0); const loop = [p0]; let q = q0; while (next.has(key(q))) { const [p, r] = next.get(key(q)); next.delete(key(q)); loop.push(p); q = r; } loops.push(loop); }
    const thin = (pts, e) => { /* leave out what lies on a straight line anyway */ if (pts.length < 3) return pts; const [a, b] = [pts[0], pts[pts.length - 1]], l = Math.hypot(b[0] - a[0], b[1] - a[1]); let m = 0, at = 0; for (let i = 1; i < pts.length - 1; i++) { const d = l ? Math.abs((b[0] - a[0]) * (a[1] - pts[i][1]) - (a[0] - pts[i][0]) * (b[1] - a[1])) / l : Math.hypot(pts[i][0] - a[0], pts[i][1] - a[1]); if (d > m) { m = d; at = i; } } return m > e ? thin(pts.slice(0, at + 1), e).slice(0, -1).concat(thin(pts.slice(at), e)) : [a, b]; };
    const gap = loops.filter((l) => l.length > 8).map((l) => 'M' + thin(l.concat([l[0]]), 0.02).slice(0, -1).map((p) => p.map((n) => +n.toFixed(2)).join(' ')).join('L') + 'Z').join('');
    const one = UA.launcher('one'); return { gap, seven: one.slice(one.lastIndexOf('<path')), back: UA.launcher('back'), front: UA.launcher('front'), icons: ICONS };
  });
  for (const [name, paths] of Object.entries(got.icons)) save(name, 24, paths.map((p) => (p.startsWith('fill:') ? `<path d="${p.slice(5)}" fill="currentColor" stroke="none"/>` : `<path d="${p}"/>`)).join(''), ' fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"');
  save('launcher-background', 108, got.back); save('launcher-foreground', 108, got.front);
  save('launcher-one-colour', 108, (`<path fill="#f4efe6" fill-rule="evenodd" d="${got.gap}"/>` + got.seven).replace(/#f4efe6/g, '#ffffff'));
  console.log(Object.keys(got.icons).length, 'icons, 3 launcher layers, zero of', got.gap.length, 'characters in', got.gap.split('M').length - 1, 'loops');
}).catch((e) => { console.error(e); process.exit(1); });
