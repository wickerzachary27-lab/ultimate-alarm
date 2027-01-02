/* The little engine behind the pages: sizes, parts and screens as text, one state per page. No library.
   UA.mount(root, name, options) shows one screen. options: set, light, w, h, font, clock ('24' or '12'), flat, still, at, state. */
(function () {
  const UA = (window.UA = { screens: {}, parts: {} });
  const esc = (s) => String(s).replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' })[c]);
  /* Android 14's own curve for text at 200 %: small text doubles, large text hardly grows. Sizes between 100 % and 200 % are mixed. */
  const TWICE = [[8, 16], [10, 20], [12, 24], [14, 26], [18, 30], [20, 34], [24, 36], [30, 38], [100, 100]];
  UA.sp = (n, font) => {
    let v = n * 2;
    for (let i = 0; i + 1 < TWICE.length; i++) { const [a, b] = TWICE[i], [c, d] = TWICE[i + 1]; if (n >= a && n <= c) v = b + ((n - a) / (c - a)) * (d - b); }
    return Math.round((n + (v - n) * (font - 1)) * 10) / 10;
  };
  UA.time = (t, o) => { /* '06:30' as the phone writes it: 06:30, or 6:30 with a small AM */
    if (o.clock !== '12') return { text: t, digits: t.replace(':', ''), half: '' };
    const [h, m] = t.split(':').map(Number), x = `${h % 12 || 12}:${String(m).padStart(2, '0')}`;
    return { text: x, digits: x.replace(':', ''), half: h < 12 ? 'AM' : 'PM' };
  };
  const P = UA.parts;
  P.esc = esc;
  P.time = (t, o) => { const x = UA.time(t, o); return x.half ? `${x.text}<span class="am">${x.half}</span>` : x.text; };
  P.say_time = (t, o) => { const x = UA.time(t, o); return x.half ? `${x.text} ${x.half}` : x.text; };
  P.status = (o, t) => `<div class="status" aria-hidden="true"><b style="font-weight:600">${UA.time(t, o).text}</b><span><svg viewBox="0 0 17 13"><path d="M8.5 13L0 3.2C4.800-1 12.200-1 17 3.200z"/></svg><svg viewBox="0 0 13 13"><path d="M13 0v13H0z"/></svg><svg viewBox="0 0 9 13"><path d="M1 1.500h2V0h3v1.500h2a1 1 0 0 1 1 1V12a1 1 0 0 1-1 1H1a1 1 0 0 1-1-1V2.500a1 1 0 0 1 1-1z"/></svg></span></div>`;
  P.bar = () => '<div class="home-bar" aria-hidden="true"><i></i></div>';
  P.switch = (on, name, act) => `<button class="switch" role="switch" aria-checked="${!!on}" aria-label="${esc(name)}" data-do="${act || ''}"><i></i></button>`;
  P.seg = (name, options, value, act, cls = '') => `<div class="seg ${cls}" role="radiogroup" aria-label="${esc(name)}">${options.map(([v, text]) => `<button role="radio" aria-checked="${v === value}" data-do="${act}:${v}">${esc(text)}</button>`).join('')}</div>`;
  P.scene = (w, h, units, floor, style = '') => `<div class="scene" data-units="${units}" data-floor="${floor}" style="width:${w}px;height:${h}px;${style}" aria-hidden="true" data-keep="scene"><canvas></canvas><canvas></canvas></div>`;
  P.say = (kind, text, size = 't20') => text ? `<p class="say ${kind} ${size}" role="status">${kind === 'plain' ? '' : icon({ hint: 'hint', wrong: 'cross', right: 'check', quiet: 'quiet', loud: 'sound' }[kind])}<span>${text}</span></p>` : '';
  P.keys = (act, left = '', okName = 'Submit') => `<div class="keys">${'123456789'.split('').concat([left, '0', '⌫']).map((k) => k === '' ? '<span></span>' : k === '✓' ? `<button data-do="submit" aria-label="${esc(okName)}" class="ok">${icon('check', 34, 'style="stroke-width:3.4"')}</button>` : k === '⌫' ? `<button data-key="⌫" data-do="${act}:⌫" aria-label="Delete">${icon('erase', 32)}</button>` : `<button data-key="${k}" data-do="${act}:${k}"><span>${k}</span></button>`).join('')}</div>`;
  /* Snooze and emergency stop: always these two, always at the bottom. */
  P.exits = (s, o = {}) => {
    const sn = s.snooze ?? { min: 10, left: 2 }, hold = s.holding || s.tapped ? 'Keep holding' : 'Hold 3 s for emergency stop', free = s.free ?? '15 min', left = `${sn.left}&nbsp;left${sn.solve ? ', solve&nbsp;first' : ''}`;
    const a = s.solving ? '<button class="out-btn snooze" data-do="solving">Switch it off instead</button>'
      : sn.unlock ? '<button class="out-btn snooze" data-do="unlock">Unlock to snooze</button>' /* after a restart, before the first unlock */
      : sn.left === 0 ? '<button class="out-btn snooze" disabled style="box-shadow:none;font-weight:500">No snoozes left</button>'
      : `<button class="out-btn snooze" data-do="snooze">${s.moving ? 'Hold to snooze' : 'Snooze'} ${sn.min}&nbsp;min${o.big ? `, ${left}` : `<small>${left}</small>`}</button>`;
    const text = free === 'now' ? 'Emergency stop<small>Tap to stop the alarm</small>' : `${hold}<small>or just tap, in ${free}</small>`;
    return `<div class="exits">${a}<button class="out-btn stop ${s.tapped ? 'tapped' : ''}" data-hold="1">${text}<span class="fill" aria-hidden="true" style="--hold:${s.holding || 0}%"><span>${text}</span></span></button></div>`;
  };
  /* With big text the clock keeps the small digits beside it, and the name moves below the task (P.about). */
  P.bigHead = (s, o) => `<div class="head" style="align-items:center;height:64px"><p class="t36 b">${P.time(s.now, o)}</p>${P.calm(s)}${P.scene(128, 62, 410, 180)}</div>`;
  P.about = (s) => `<p class="t16 task" style="padding-top:4px">${esc(s.label)}${s.why ? `<br>${esc(s.why)}` : ''}</p>`;
  /* Under the clock while ringing: how long it stays quiet, where you are in a chain, and why something is different today. */
  P.calm = (s) => (s.calm === undefined ? '' : `<span class="calm" role="img" aria-label="Quieter while you work">${icon('quiet', 22)}<i style="--p:${s.calm}%"></i></span>`);
  P.under = (s) => {
    const c = s.chain, names = c && c.types.map((t) => UA.TYPES[t][0]), i = c && c.at;
    return (c ? `<div class="chain" role="group" aria-label="Challenge ${i + 1} of ${c.types.length}"><div>${c.types.map((_, k) => `<i style="--p:${k < i ? 100 : k > i ? 0 : Math.round((s.part || 0) * 100)}%"></i>`).join('')}</div><p class="t16"><b class="b">${i + 1} of ${names.length}: ${names[i]}</b>${i + 1 < names.length ? `, then ${names[i + 1]}` : ''}</p></div>` : '')
      + (s.note ? `<p class="note t16 ${s.note[2] || ''}" role="status">${icon(s.note[0], 24)}<span>${s.note[1]}</span></p>` : '');
  };
  /* Of the whole chain: the digits that stand are done for good. */
  P.whole = (s, part) => (s.chain ? (s.chain.at + part) / s.chain.types.length : part);
  /* The digits' room above the task: as wide as the screen, h high, never smaller than the digits need when they hop. */
  P.stage = (w, h, least = 390, middle = false) => { const units = Math.max(least, (208 * w) / h); return `<div class="stage"><div style="${middle ? `bottom:max(0px, 50% - ${h / 2}px)` : ''}">${P.scene(w, h, Math.round(units), Math.round((h * units) / w - 22))}</div></div>`; };
  P.head = (s, o, right = '') => `<div class="head"><p class="t36 b">${P.time(s.now, o)}</p>${P.calm(s)}<div class="name"><h1 class="t20 b wrap">${esc(s.label)}</h1>${s.why ? `<p class="t16">${esc(s.why)}</p>` : ''}</div>${right}</div>`;

  /* Keeps what's on the page and changes only what's different, so that transitions run. */
  const patch = (a, b) => {
    if (a.nodeType !== b.nodeType || a.nodeName !== b.nodeName || (a.dataset && a.dataset.keep !== b.dataset.keep)) { a.replaceWith(b); return; }
    if (a.nodeType === 3) { if (a.data !== b.data) a.data = b.data; return; }
    if (a.nodeType !== 1) return;
    for (const { name } of [...a.attributes]) if (!b.hasAttribute(name) && name !== 'hidden') a.removeAttribute(name);
    for (const { name, value } of [...b.attributes]) if (a.getAttribute(name) !== value) a.setAttribute(name, value);
    if (a.dataset.keep === 'scene') return;
    const x = [...a.childNodes], y = [...b.childNodes];
    y.forEach((n, i) => (x[i] ? patch(x[i], n) : a.append(n)));
    x.slice(y.length).forEach((n) => n.remove());
  };

  UA.mount = (root, name, opt = {}) => {
    const def = UA.screens[name], o = { set: 'daybreak', light: false, w: 390, h: 844, font: 1, clock: '24', flat: false, still: false, ...opt };
    const s = structuredClone({ ...(typeof def.state === 'function' ? def.state(o) : def.state), ...(o.state || {}) });
    o.wide = o.w > o.h; o.big = o.font > 1.3;
    root.className = 'ua'; root.style.width = o.w + 'px'; root.style.height = o.h + 'px';
    let stop = null, room = null, timers = [], gone = false;
    const colors = () => LOOK[o.set][s.moment || (typeof def.moment === 'function' ? def.moment(s) : def.moment) || (o.light ? 'light' : 'dark')];
    const view = {
      o, s, root, colors,
      go: (to, state) => { view.stop(); UA.mount(root, to, { ...opt, set: o.set, state }); },
      later: (ms, f) => timers.push(setTimeout(f, ms)),
      set: (more) => { Object.assign(s, more); view.draw(); },
      draw: () => {
        if (gone) return; /* another screen has taken its place */
        const c = colors();
        root.className = `ua ${o.big ? 'big' : ''} ${o.wide ? 'wide' : ''} ${o.still || o.at !== undefined ? 'still' : ''}`;
        for (const [k, v] of Object.entries(c)) if (typeof v === 'string') root.style.setProperty('--' + k, v);
        for (const n of [16, 20, 24, 36, 50, 62, 78]) root.style.setProperty('--s' + n, UA.sp(n, o.font) + 'px');
        const t = document.createElement('div'); t.innerHTML = def.draw(s, o, view);
        const old = [...root.childNodes], now = [...t.childNodes];
        now.forEach((n, i) => (old[i] ? patch(old[i], n) : root.append(n))); old.slice(now.length).forEach((n) => n.remove());
        const box = root.querySelector('.scene');
        if (box !== room) {
          if (stop) stop(); stop = null; room = box;
          if (box) stop = startScene(box, () => {
            const cc = colors(), d = def.scene(s, o);
            return { hop: 1, flat: o.flat, still: o.still, set: { ground: cc.ground, scene: d.awake && cc.awake ? cc.awake : cc.scene }, view: { units: +room.dataset.units, floor: +room.dataset.floor }, ...d };
          }, o.at);
        }
        if (def.after) def.after(view);
      },
    };
    const act = (e) => {
      const el = e.target.closest('[data-do]'); if (!el || !root.contains(el) || !el.dataset.do) return;
      const [what, ...rest] = el.dataset.do.split(':'), f = (def.act || {})[what];
      if (el.dataset.key) { el.classList.add('hot'); setTimeout(() => el.classList.remove('hot'), 190); }
      if (f) { f(view, rest.join(':'), el); view.draw(); }
    };
    root.onclick = act;
    let hold = 0, since = 0;
    root.onpointerdown = (e) => {
      if (def.down) def.down(view, e);
      if (!e.target.closest('[data-hold]') || s.free === 'now') return;
      since = performance.now(); const run = () => { s.holding = Math.min(100, (performance.now() - since) / 30); view.draw(); if (s.holding < 100) hold = requestAnimationFrame(run); else if (def.act && def.act.stop) { s.holding = 0; def.act.stop(view); view.draw(); } }; run();
    };
    root.onpointerup = root.onpointerleave = () => { if (since) { cancelAnimationFrame(hold); s.tapped = performance.now() - since < 600; since = 0; s.holding = 0; view.draw(); if (s.tapped) view.later(2500, () => view.set({ tapped: false })); } };
    root.onpointermove = (e) => def.move && def.move(view, e);
    view.draw(); if (def.start && o.at === undefined) def.start(view);
    view.stop = () => { gone = true; if (stop) stop(); timers.forEach(clearTimeout); root.replaceChildren(); root.removeAttribute('style'); };
    return view;
  };
})();
