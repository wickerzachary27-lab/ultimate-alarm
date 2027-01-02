/* Ringing with the other challenges, the emergency stop, what comes after, sunrise and the wake-up check. */
(function () {
  const UA = window.UA, P = UA.parts, E = P.esc;
  const label = (o) => (o.font > 1.3 ? UA.LONG : 'Work');
  /* The same way out of every challenge: three seconds lead to one easy sum; after 15 minutes one tap is enough. */
  const OUT = {
    snooze: (v) => { const n = v.s.snooze ?? { min: 10, left: 2 }; if (n.solve) { v.s.solving = true; v.s.note = ['snooze', `Solve this to snooze for ${n.min} min`]; } else v.go('up', { kind: 'snoozed' }); },
    solving: (v) => { v.s.solving = false; v.s.note = null; },
    unlock: (v) => { v.s.snooze = null; v.s.note = null; }, /* the phone's own PIN page comes in between */
    stop: (v) => v.go(v.s.free === 'now' ? 'up' : 'math', v.s.free === 'now' ? { kind: 'emergency' } : { ask: true }),
    instead: (v) => v.go('math', { note: ['swap', 'Your replacement challenge'] }),
  };
  for (const name of ['hunt', 'activity']) Object.assign(UA.screens[name].act = UA.screens[name].act || {}, OUT);
  const done = (v) => v.later(1400, () => v.go('up', {}));

  /* ---------- Math, and the question of the emergency stop ---------- */
  const SUMS = [['24 + 15', 39], ['50 − 12', 38], ['17 + 26', 43]];
  UA.screens.math = {
    moment: 'ring',
    state: (o) => ({ now: '06:31', label: label(o), sums: SUMS, n: 0, typed: '', mark: '', say: null, misses: 0, beat: 0 }),
    draw: (s, o) => {
      const ask = s.ask, [sum, answer] = ask ? ['7 + 5', 12] : s.sums[Math.min(s.n, s.sums.length - 1)], long = sum.length > 9, left = s.sums.length - s.n;
      const say = ask ? (s.say ? P.say(...s.say) : P.say('plain', 'This will show in your statistics.')) : P.say(...(s.say || ['plain', `${left} ${left === 1 ? 'sum' : 'sums'} to go`]));
      const slot = `<span class="slot ${s.mark || (s.typed ? 'full' : '')}" aria-label="Your answer: ${s.typed || 'empty'}">${s.mark ? `<i class="badge">${icon(s.mark === 'yes' ? 'check' : 'cross')}</i>` : ''}${s.typed || '&nbsp;'}</span>`;
      const task = `<div class="sum b ${long && o.big ? 't24' : long || o.big ? 't36' : 't50'}" role="group" aria-label="${sum.replace('×', 'times').replace('−', 'minus')}"><span>${sum}${long && o.big ? '' : ' ='}</span><span>${long && o.big ? '= ' : ''}${slot}</span></div>`;
      const keys = o.big ? P.keys('key', '✓', ask ? 'Stop the alarm' : 'Submit').replace('class="keys"', `class="keys ${s.typed && !s.mark ? 'ready' : ''}"`) : P.keys('key'), send = `<button class="btn tall submit ${s.typed && !s.mark ? 'lit' : ''}" data-do="submit" ${s.typed ? '' : 'disabled'}>${ask ? 'Stop the alarm' : 'Submit'}</button>`;
      const title = ask ? `<h2 class="t24 b task">Solve this to stop the alarm</h2>` : '';
      const exits = ask ? `<div class="exits"><button class="out-btn grow" data-do="back">Back to the challenge</button></div>` : P.exits(s, o), under = ask ? '' : P.under(s, o);
      const room = 212 - (s.chain ? 46 : 0) - (s.note ? (s.note[1].length > 40 ? 76 : 54) : 0) - (ask ? 24 : 0);
      if (o.wide) return `${P.status(o, s.now)}<div class="cols"><div class="grow">${P.head(s, o)}${under}${P.stage(452, 118)}${title}<div style="display:grid;gap:4px;padding:0 16px 4px">${say}${task}</div>${exits}</div><div style="width:392px;flex:none;padding:0 16px;justify-content:center">${keys}${send}</div></div>${P.bar()}`;
      if (o.big) return `${P.status(o, s.now)}${P.bigHead(s, o)}<div class="body" style="display:flex;flex-direction:column"><div style="padding:2px 12px 6px;display:grid;grid-template-columns:minmax(0,1fr);gap:4px">${title.replace('t24', 't20')}${task}${say}${under}${P.about(s)}</div></div><div style="flex:none;padding:0 12px">${keys}</div>${exits}${P.bar()}`;
      return `${P.status(o, s.now)}${P.head(s, o)}${under}${P.stage(o.w, Math.max(96, room))}${title}<div style="flex:none;padding:0 16px 12px;display:grid;gap:4px">${say}${task}</div><div style="flex:none;padding:0 15px">${keys}${send}</div>${exits}${P.bar()}`;
    },
    scene: (s, o) => ({ pose: 'ring', digits: UA.time(s.now, o).digits, progress: P.whole(s, s.ask ? 0 : s.n / s.sums.length), wrong: s.misses, beat: s.beat, hop: o.wide || s.note || s.chain ? 0.6 : 1 }),
    act: {
      ...OUT,
      key: (v, k) => { const s = v.s; if (s.mark) return; s.typed = k === '⌫' ? s.typed.slice(0, -1) : (s.typed + k).slice(0, 3); },
      submit: (v) => {
        const s = v.s; if (!s.typed || s.mark) return; const ok = +s.typed === (s.ask ? 12 : s.sums[s.n][1]);
        s.mark = ok ? 'yes' : 'no'; if (!ok) s.misses++;
        if (s.ask && ok) return v.later(600, () => v.go('up', { kind: 'emergency' }));
        if (ok) s.n++; const left = s.sums.length - s.n; s.say = ok ? ['right', left ? `Correct! ${left} to go` : 'Done'] : s.ask ? ['wrong', 'Not right, try again'] : ['wrong', `Not quite. Still ${left} to go`];
        if (ok) { const keep = s.n; s.n = keep - 1; v.later(500, () => { if (left) v.set({ n: keep, mark: '', typed: '' }); else { v.set({ n: keep }); done(v); } }); } else v.later(700, () => v.set({ mark: '', typed: '', sums: s.ask ? s.sums : s.sums.map((x, i) => (i === s.n ? ['33 + 19', 52] : x)) }));
      },
      back: (v) => v.go('math', {}),
    },
  };

  /* ---------- the first moment, before the alarm is read ---------- */
  UA.screens.loading = {
    moment: 'ring', state: () => ({ now: '06:30', label: 'Alarm' }),
    draw: (s, o) => `${P.status(o, s.now)}${o.big ? P.bigHead(s, o) + '<div style="flex:1"></div>' : P.head(s, o) + P.stage(o.w, o.wide ? 120 : 420, 372)}<p class="t24 b task" style="padding-top:18px">Getting your challenge</p><div style="flex:${o.big ? '1' : 'none'};height:${o.wide ? 10 : 150}px"></div>${P.exits({ ...s, snooze: { left: 0 } }, o).replace('No snoozes left', '')}${P.bar()}`,
    scene: (s, o) => ({ pose: 'ring', digits: UA.time(s.now, o).digits, progress: 0, flat: true }), act: OUT,
  };

  /* ---------- Type a phrase ---------- */
  const fits = (a, b) => a.toLowerCase() === b.toLowerCase();
  UA.screens.phrase = {
    moment: 'ring',
    state: (o) => ({ now: '06:31', label: label(o), text: 'My future self will thank me for getting up now', typed: '', say: null, misses: 0 }),
    draw: (s, o) => {
      const t = s.typed, all = s.text; let bad = -1; for (let i = 0; i < t.length && bad < 0; i++) if (!fits(t[i], all[i] || '')) bad = i;
      const good = bad < 0 ? t : t.slice(0, bad), rest = all.slice(t.length);
      const line = `<p class="type b ${o.big || o.wide ? 't24' : all.length > 60 ? 't24' : 't36'}" role="textbox" aria-label="Type: ${E(all)}" data-do="focus">${good ? `<mark>${E(good)}</mark>` : ''}${bad >= 0 ? `<em>${E(t[bad] === ' ' ? '␣' : t[bad])}</em><s>${E(t.slice(bad + 1))}</s>` : ''}<i class="caret"></i>${E(rest)}</p>`;
      const words = all.split(' ').length, far = good ? good.trim().split(' ').length : 0;
      const say = s.say ? P.say(...s.say) : bad >= 0 && s.checked ? '' : P.say('plain', far ? `${Math.max(0, words - far)} ${words - far === 1 ? 'word' : 'words'} to go` : 'Type this sentence');
      const strip = P.scene(o.wide ? 150 : 172, o.wide ? 64 : 84, 410, o.wide ? 160 : 182, 'align-self:center;margin:-6px -10px 0 0');
      const clock = `<p class="t36 b">${P.time(s.now, o)}</p>${P.calm(s)}`, kb = UA.keyboard({ ...o, h: o.wide ? 400 : o.h, light: false });
      if (o.wide) return `<div style="flex:1;min-height:0;display:flex;align-items:stretch"><div class="grow" style="padding:6px 8px 0 24px;display:flex;flex-direction:column"><div style="display:flex;align-items:center;gap:12px">${clock}${say}</div><div class="body">${line}</div></div><div style="width:400px;flex:none;display:grid;align-content:center">${P.exits(s, o)}</div></div><div style="height:206px;flex:none;overflow:hidden;display:grid">${kb.replace(/height:\d+px/, 'height:206px').replace('46px 5px 44px', '8px 60px 22px').replace('gap:9px', 'gap:5px')}</div>`;
      if (o.big) return `${P.status(o, s.now)}<div class="head" style="align-items:center;min-height:44px">${clock}<span class="t16 b">${s.say && s.say[1].includes('“') ? P.say('wrong', '“' + s.say[1].split('“')[1], 't16') : far ? `${words - far} to go` : ''}</span></div><div class="body" style="padding:2px 16px">${s.say && !s.say[1].includes('“') ? say : ''}${line}</div>${P.exits(s, o)}${kb}`;
      return `${P.status(o, s.now)}<div class="head" style="align-items:center;padding-right:16px;height:88px"><div>${`<p class="t36 b">${P.time(s.now, o)}</p>`}<h1 class="t20 b wrap">${E(s.label)}</h1></div>${P.calm(s)}${strip}</div>${P.under(s)}<div class="body" style="padding:6px 20px 0;display:flex;flex-direction:column;gap:8px">${say}<div>${line}</div></div>${P.exits(s, o)}${kb}`;
    },
    scene: (s, o) => ({ pose: 'ring', digits: UA.time(s.now, o).digits, hop: 0.5, partial: true, progress: P.whole(s, s.over ? 1 : s.typed.length / s.text.length * 0.999), wrong: s.misses }),
    after: (v) => { const b = v.root.querySelector('.body'), c = v.root.querySelector('.type .caret'); if (b && c && v.o.big) b.scrollTop = Math.max(0, c.offsetTop - 60); },
    act: {
      ...OUT,
      type: (v, k) => {
        const s = v.s; s.say = null; s.calm = 100; if (k === '⇧' || k === '?123') return;
        if (k === '⌫') s.typed = s.typed.slice(0, -1); else if (k !== '⏎') s.typed += k;
        const ok = fits(s.typed, s.text); if (ok) { s.over = true; s.say = ['right', 'Good morning!']; done(v); return; }
        const i = [...s.typed].findIndex((c, j) => !fits(c, s.text[j] || '')); if (i >= 0) { const w = s.text.slice(0, i).split(' ').length - 1; s.say = ['wrong', `Check the word “${s.text.split(' ')[w].replace(/[,.]/, '')}”`]; if (k === '⏎') s.misses++; }
      },
    },
  };

  /* ---------- Memory ---------- */
  const NEW = () => { const a = []; while (a.length < 6) { const k = Math.floor(Math.random() * 9); if (k !== a[a.length - 1]) a.push(k); } return a; };
  UA.screens.memory = {
    moment: 'ring',
    state: (o) => ({ now: '06:31', label: label(o), seq: [4, 1, 5, 6, 2, 7], lit: -1, wrong: -1, n: 0, watch: true, say: null, misses: 0 }),
    draw: (s, o) => {
      const left = s.seq.length - s.n, say = s.say ? P.say(...(o.big ? [s.say[0], s.say[0] === 'wrong' ? 'Wrong tile' : 'Done'] : s.say)) : o.big ? P.say('plain', s.watch ? 'Watch' : `${left} to go`) : s.watch ? P.say('plain', 'Watch', 't24') : P.say('plain', `Your turn, ${left} to go`, 't24');
      const size = o.wide ? 282 : o.big ? 268 : 0;
      const tiles = `<div class="tiles ${s.watch ? '' : 'go'}" style="${size ? `max-width:${size}px;gap:8px` : ''}">${Array.from({ length: 9 }, (_, i) => `<button data-do="tap:${i}" ${s.watch ? 'aria-disabled="true"' : ''} class="${i === s.lit ? 'on' : i === s.wrong ? 'no' : ''}" aria-label="Tile ${i + 1}, row ${Math.floor(i / 3) + 1}, column ${(i % 3) + 1}">${i === s.wrong ? icon('cross', 44, 'style="stroke-width:3.4"') : ''}</button>`).join('')}</div>`;
      const again = `<button class="btn line" data-do="again" style="width:100%;max-width:360px;margin:12px auto 0;${s.watch ? 'visibility:hidden' : ''}">Show again</button>`;
      if (o.wide) return `${P.status(o, s.now)}<div class="cols"><div class="grow">${P.head(s, o)}${P.under(s)}${P.stage(452, 130)}<div style="padding:0 16px">${say}${again}</div>${P.exits(s, o)}</div><div style="width:330px;flex:none;justify-content:center;padding-right:24px">${tiles}</div></div>${P.bar()}`;
      if (o.big) return `${P.status(o, s.now)}${P.bigHead(s, o)}<div class="body" style="padding:0 16px">${say}${tiles}${again}${P.under(s)}${P.about(s)}</div>${P.exits(s, o)}${P.bar()}`;
      return `${P.status(o, s.now)}${P.head(s, o)}${P.under(s)}${P.stage(o.w, 186 - (s.chain ? 46 : 0))}<div style="flex:none;padding:0 24px 12px">${say}<div style="height:8px"></div>${tiles}${again}</div>${P.exits(s, o)}${P.bar()}`;
    },
    scene: (s, o) => ({ pose: 'ring', digits: UA.time(s.now, o).digits, progress: P.whole(s, s.n / s.seq.length), wrong: s.misses, hop: 0.6 }),
    start: (v) => {
      const show = () => { v.set({ watch: true, n: 0, lit: -1 }); v.s.seq.forEach((k, i) => { v.later(700 + i * 850, () => v.set({ lit: k })); v.later(1300 + i * 850, () => v.set({ lit: -1 })); }); v.later(700 + v.s.seq.length * 850, () => v.set({ watch: false, say: null })); };
      v.show = show; if (v.s.watch) show();
    },
    act: {
      ...OUT, again: (v) => v.show(),
      tap: (v, i) => {
        const s = v.s; if (s.watch || s.lit >= 0) return;
        if (+i === s.seq[s.n]) { s.n++; s.lit = +i; s.say = null; v.later(220, () => v.set({ lit: -1 })); if (s.n === s.seq.length) { s.say = ['right', 'Perfect memory!', 't24']; done(v); } } else { s.wrong = +i; s.misses++; s.n = 0; s.say = ['wrong', 'Wrong tile. Here is a new sequence']; v.later(1300, () => { v.s.wrong = -1; v.s.seq = NEW(); v.show(); }); }
      },
    },
  };

  /* ---------- a text or a code in front of the camera ---------- */
  const BOX = { milk: [['MILK', 326, 388, 244, 92], ['WHOLE', 336, 502, 110, 32], ['LITRE', 472, 502, 77, 32], ['FRESH', 364, 682, 156, 52], ['1', 448, 500, 20, 36]], barcode: [['5901234123457', 236, 374, 422, 284]], mug: [] };
  P.look = (s, pw, ph, inner = '') => { /* the camera picture with what it has read */
    const z = Math.max(s.zoom, pw / 900, ph / 900), edge = (side, at) => Math.min(0, Math.max(side - 900 * z, side / 2 - at * z)), dx = edge(pw, s.px), dy = edge(ph, s.py); /* never past the picture's edge */
    return `<img src="${CAMERA[s.view]}" alt="" style="width:${900 * z}px;left:${dx}px;top:${dy}px;${s.dark ? 'filter:brightness(.12)' : ''}">${s.dark ? '' : BOX[s.view].filter(([w]) => (s.only ? s.only.includes(w) : w !== '1')).map(([w, x, y, bw, bh]) => `<div class="read ${s.hits && s.hits.includes(w) ? 'hit' : ''}" style="left:${x * z + dx - 4}px;top:${y * z + dy - 4}px;width:${bw * z + 8}px;height:${bh * z + 8}px">${s.hits && s.hits[0] === w && s.found ? `<span class="tag" style="${w === 'WHOLE' ? 'top:auto;bottom:-46px' : ''}">${icon('check', 26, 'style="stroke-width:3.4"')}</span>` : ''}</div>`).join('')}${inner}`;
  };
  P.torch = (on, style = '') => `<button class="tap" style="width:56px;height:56px;border-radius:20px;${on ? 'background:#f4f4f4;color:#121212;box-shadow:0 0 0 2px #121212,0 0 0 4px #f4f4f4' : 'background:#121212;color:#f4f4f4;box-shadow:0 0 0 2px #f4f4f4'};${style}" role="switch" aria-checked="${!!on}" aria-label="Flashlight" data-do="torch">${icon('torch', 28)}</button>`;
  UA.screens.scan = {
    moment: 'ring',
    state: (o) => ({ now: '06:31', label: label(o), view: 'milk', title: 'Find a word starting with “M”', need: '', sub: '', say: ['hint', 'Point the camera at printed text'], zoom: 0.72, px: 450, py: 450, picH: 420, hold: 0, hits: [], only: null }),
    draw: (s, o) => {
      const c = LOOK[o.set].hunt, vars = Object.entries(c).map(([k, v]) => `--${k}:${v}`).join(';'), pw = o.wide ? 420 : o.w - 32, h = o.wide ? o.h - 64 : o.big ? 220 : s.picH;
      const strip = P.scene(o.wide ? 150 : 172, o.wide ? 72 : 84, 410, o.wide ? 180 : 182, 'align-self:center;margin:-6px -10px 0 0');
      const head = o.big ? P.bigHead(s, o) : o.wide ? `<div class="head" style="align-items:center"><p class="t36 b">${P.time(s.now, o)}</p>${strip}<h1 class="t20 b name wrap grow">${E(s.label)}</h1></div>` : `<div class="head" style="align-items:center;padding-right:16px;height:88px"><div><p class="t36 b">${P.time(s.now, o)}</p><h1 class="t20 b wrap">${E(s.label)}</h1></div>${strip}</div>${P.under(s)}`;
      const title = `<div><h2 class="t24 b" style="text-wrap:balance">${s.title}</h2>${s.sub ? `<p class="t16 m">${s.sub}</p>` : ''}</div>`;
      const scale = s.match === undefined ? '' : `<div><div style="display:flex;justify-content:space-between;align-items:baseline;gap:0 10px;flex-wrap:wrap;margin-bottom:9px"><p class="t20 b" aria-live="polite">Match ${s.match} %</p><p class="t16">need 80 %</p></div><div class="scale" role="img" aria-label="Match ${s.match} percent, needed 80"><i class="now" style="width:${s.match}%"></i><i class="need" style="left:80%"></i></div></div>`;
      const say = `<div style="min-height:40px;display:flex;align-items:center">${P.say(s.say[0], s.say[1], 't16').replace('class="say', `style="margin:0;${s.say[0] === 'hint' ? 'padding-left:0' : ''}" class="say`)}</div>`;
      const ring = s.hold && !s.found ? `<div class="aim" style="--aim:64px;box-shadow:none"><svg viewBox="0 0 100 100"><circle cx="50" cy="50" r="48" stroke="#000" stroke-width="13"/><circle cx="50" cy="50" r="48" stroke="#fff" stroke-width="7" pathLength="100" stroke-dasharray="${s.hold} 100"/></svg></div>` : '';
      const pic = `<div class="picture" data-pic="1" style="${o.wide || !o.big ? 'flex:1 1 0' : `height:${h}px;flex:none`}" role="img" aria-label="Camera picture">${P.look(s, pw, h, ring)}${P.torch(s.torch, 'position:absolute;right:12px;bottom:12px')}</div>`;
      const offer = s.offer ? `<button class="btn small line" data-do="instead" style="width:100%">Do ${s.offer} instead</button>` : '';
      if (o.wide) return `${P.status(o, s.now)}<div class="cols"><div class="hunt" style="${vars};width:452px;flex:none;padding:12px 16px 8px">${pic}</div><div class="grow"><div style="flex:none">${head}</div><div class="hunt body" style="${vars};padding:10px 16px;display:flex;flex-direction:column;gap:8px">${title}${scale}${say}${offer}</div><div class="hunt" style="${vars}">${P.exits(s, o)}</div></div></div><div class="hunt" style="${vars}">${P.bar()}</div>`;
      if (o.big) return `${P.status(o, s.now)}${head}<div class="hunt body" style="${vars};padding:10px 16px;margin-top:6px"><div style="display:grid;gap:10px">${P.under(s)}${title}${say}${pic}${scale}${offer}${P.about(s)}</div></div><div class="hunt" style="${vars}">${P.exits(s, o)}${P.bar()}</div>`;
      return `${P.status(o, s.now)}${head}<div class="hunt" style="${vars};flex:1;min-height:0;margin-top:4px;display:flex;flex-direction:column"><div style="flex:1;min-height:0;display:flex;flex-direction:column;gap:8px;padding:14px 16px 4px">${title}${scale}${say}${pic}${offer}</div>${P.exits(s, o)}${P.bar()}</div>`;
    },
    scene: (s, o) => ({ pose: 'ring', digits: UA.time(s.now, o).digits, progress: s.found ? 1 : P.whole(s, 0), hop: 0.5, wrong: s.misses || 0 }),
    after: (v) => { const p = v.root.querySelector('[data-pic]'); if (p && p.clientHeight && !v.o.wide && !v.o.big && Math.abs(p.clientHeight - v.s.picH) > 1) { v.s.picH = p.clientHeight; v.draw(); } },
    down: UA.screens.hunt.down, move: (v, e) => { if (v.s.found || v.s.hold) return; UA.screens.hunt.move(v, e); },
    start: (v) => { if (v.s.demo) v.later(3000, () => { v.set({ hold: 20, hits: [v.s.demo], say: ['hint', 'Hold still'] }); [45, 70, 100].forEach((h, i) => v.later(350 * (i + 1), () => v.set({ hold: h }))); v.later(1500, () => { v.set({ found: true, say: ['right', v.s.doneText || 'Got it'] }); done(v); }); }); },
    act: { ...OUT, torch: (v) => (v.s.torch = !v.s.torch) },
  };

  /* ---------- when it's over ---------- */
  const OVER = {
    solved: { title: 'You’re up', lines: (s, t) => [`${t('06:32')}. The alarm is off.`], facts: (s, t) => [['check', '3 sums in 48 seconds'], ['stats', '6 mornings in a row'], ['bell', `Next alarm tomorrow at ${t('06:30')}`]] },
    check: { title: 'You’re up', lines: (s, t) => [`${t('06:32')}. The alarm is off.`], facts: (s, t) => [['ask', `I’ll ask if you’re up at ${t('06:37')}`], ['check', '3 sums in 48 seconds'], ['stats', '6 mornings in a row']] },
    snoozed: { title: 'Snoozed', moment: 'dark', pose: 'sleep', lines: (s, t) => [`Rings again at ${t('06:41')}`], facts: () => [['snooze', '1 snooze left after this one']], button: 'OK' },
    emergency: { title: 'Alarm stopped', pose: 'stand', lines: (s, t) => [`${t('06:33')}. You used the emergency stop.`], facts: (s, t) => [['stats', 'It’s marked in your statistics'], ['bell', `Next alarm tomorrow at ${t('06:30')}`]] },
    nap: { title: 'Nap’s over', lines: (s, t) => [`${t('14:36')}. You napped for 20 min.`], facts: (s, t) => [['bell', `Next alarm tomorrow at ${t('06:30')}`]], now: '14:36' },
    test: { title: 'It rang', pose: 'stand', lines: () => ['Did this screen open by itself on the locked phone?'], facts: () => [], now: '23:19', buttons: [['Yes, by itself', 'done'], ['No, I had to open it', 'help']] },
    next: { title: 'Next alarm', lines: (s, t) => ['Class rings in 2 seconds'], facts: () => [['check', 'Work is done']], now: '07:15', none: true },
  };
  UA.screens.up = {
    moment: (s) => OVER[s.kind].moment || 'up', /* "Snoozed" is a dark screen: the night goes on for ten minutes */
    state: (o) => ({ kind: 'solved', label: label(o) }),
    draw: (s, o) => {
      const k = OVER[s.kind], t = (x) => P.say_time(x, o), now = k.now || (s.kind === 'snoozed' ? '06:31' : s.kind === 'emergency' ? '06:33' : '06:32'); s.now = now;
      const title = `<h1 class="b ${o.big || k.title.length > 10 ? 't50' : o.wide || k.title.length > 9 ? 't62' : 't78'}" style="${o.big ? '' : 'margin-left:-3px;white-space:nowrap'}">${k.title}</h1>`;
      const lines = k.lines(s, t).map((x) => `<p class="t20 b" style="margin-top:12px;text-wrap:balance">${x}</p>`).join(''), facts = k.facts(s, t).map(([i, x]) => `<p class="t16" style="display:flex;gap:12px;align-items:center;min-height:40px">${icon(i)}<span>${x}</span></p>`).join('');
      const foot = k.none ? '' : `<div class="foot" style="flex-direction:column;background:none">${(k.buttons || [[k.button || 'Done', 'done']]).map(([x, a], i) => `<button class="btn tall ${i ? 'line' : 'main'}" data-do="${a}">${x}</button>`).join('')}</div>`;
      const text = `<div role="status">${title}${lines}<div style="margin-top:${o.wide ? 8 : 20}px">${facts}</div></div>`;
      if (o.wide) return `${P.status(o, now)}<div class="cols"><div style="width:400px;flex:none">${P.stage(400, 300, 372)}<div style="flex:none;height:20px"></div></div><div class="grow"><div class="body" style="padding:8px 24px;display:grid;align-content:center">${text}</div>${foot}</div></div>${P.bar()}`;
      if (o.big) return `${P.status(o, now)}<div class="body" style="padding:0 20px">${P.scene(o.w - 40, 150, 440, 176)}${text}</div>${foot}${P.bar()}`;
      return `${P.status(o, now)}${P.stage(o.w, 330)}<div style="flex:none;padding:30px 26px 0;height:${k.buttons ? 230 : 330}px">${text}</div>${foot || '<div style="height:86px"></div>'}${P.bar()}`;
    },
    scene: (s, o) => ({ pose: OVER[s.kind].pose || 'wave', digits: UA.time(s.now || '06:32', o).digits }),
    act: { done: (v) => v.go('list', {}), help: (v) => v.go('permissions', { lost: ['full'] }) },
  };

  /* ---------- sunrise and "Are you up?" ---------- */
  const STOPS = [[0, 0x1a0000], [0.3, 0x7a1a00], [0.6, 0xe0701a], [0.85, 0xffc27a], [1, 0xfff1dc]];
  const at = (p) => { let i = 1; while (i < 4 && STOPS[i][0] < p) i++; const [a, x] = STOPS[i - 1], [b, y] = STOPS[i], t = (p - a) / (b - a); return '#' + [16, 8, 0].map((k) => Math.round(((x >> k) & 255) + (((y >> k) & 255) - ((x >> k) & 255)) * t).toString(16).padStart(2, '0')).join(''); };
  const blend = (a, b, t) => '#' + [1, 3, 5].map((i) => Math.round(parseInt(a.slice(i, i + 2), 16) * (1 - t) + parseInt(b.slice(i, i + 2), 16) * t).toString(16).padStart(2, '0')).join('');
  UA.sunrise = (p) => { const ink = p > 0.51 ? '#000000' : blend('#b98f80', '#ffffff', Math.min(1, p / 0.3)); return { ground: at(p), ink, edge: ink, scene: { flat: at(Math.min(1, p < 0.6 ? p + 0.24 : p * 0.62)), shade: blend(at(p), '#000000', 0.45), dig: p < 0.5 ? at(p + 0.26) : blend('#ffb765', '#ff8a30', (p - 0.5) * 2), deep: p < 0.5 ? at(p * 0.5) : '#a83208', rim: at(Math.min(1, p + 0.4)), key: 0.12 + p * 0.6 } }; };
  UA.screens.sunrise = {
    moment: 'dark', state: () => ({ p: 0, now: '06:20', label: 'Work', at: '06:30' }),
    draw: (s, o) => {
      const c = UA.sunrise(s.p), vars = `--ground:${c.ground};--ink:${c.ink};--edge:${c.edge}`, text = `<p class="b t78">${P.time(s.now, o)}</p><p class="t20 b wrap" style="margin-top:10px">${E(s.label)} rings at ${P.say_time(s.at, o)}</p>`;
      const go = `<button class="btn tall line grow" data-do="up">I’m up</button>`;
      if (o.wide) return `<div style="${vars};background:var(--ground);color:var(--ink);flex:1;display:flex"><div style="width:420px;position:relative;display:flex;flex-direction:column">${P.stage(420, 330, 400)}<div style="height:30px"></div></div><div class="grow" style="display:flex;flex-direction:column;justify-content:center;gap:30px;padding:0 24px">${text}<div style="display:flex">${go}</div></div></div>`;
      return `<div style="${vars};background:var(--ground);color:var(--ink);flex:1;min-height:0;display:flex;flex-direction:column"><div style="padding:${o.big ? '24px 20px 0' : '88px 26px 0'}">${text}</div>${P.stage(o.w, o.big ? 200 : 330)}<div style="height:${o.big ? 10 : 70}px;flex:none"></div><div class="foot" style="background:none;padding-bottom:32px">${go}</div></div>`;
    },
    scene: (s, o) => { const c = UA.sunrise(s.p); return { pose: 'rise', progress: s.p, digits: UA.time(s.now, o).digits, set: { ground: c.ground, scene: c.scene } }; },
    start: (v) => { const go = () => { v.s.p = Math.min(1, v.s.p + 0.004); const m = Math.floor(v.s.p * 10); v.s.now = m > 9 ? '06:30' : `06:2${m}`; v.draw(); if (v.s.p < 1) v.later(50, go); else v.later(1200, () => v.go('math', { now: '06:30', moment: 'dawn' })); }; go(); },
    act: { up: (v) => v.go('math', { now: v.s.now, note: ['sun', 'Solve this and the alarm won’t ring'] }) },
  };
  /* Right after the sunrise the alarm rings on the same bright ground; two seconds later it has the colour of the set. */
  for (const s of Object.values(LOOK)) s.dawn = { ...LOOK.daybreak.ring, main: s.ring.main, pad: s.ring.pad, hot: s.ring.hot, hotInk: s.ring.hotInk, idle: s.ring.idle, idleInk: s.ring.idleInk, ground: '#ffe9cb', ink: '#0a1c28', soft: '#ffd49c', lit: '#ffffff', scene: s.light.scene };

  UA.screens.check = {
    moment: 'up', state: (o) => ({ left: 52, label: label(o), now: '06:37' }),
    draw: (s, o) => {
      const title = `<h1 class="b ${o.big ? 't36' : 't62'}" style="text-wrap:balance">Are you up?</h1>`, last = s.left <= 10, tell = `<p class="${o.big ? 't16' : 't20'} b" style="margin-top:12px;text-wrap:balance;min-height:${o.big || o.wide ? 0 : 54}px" aria-live="polite">${last ? `<span style="display:flex;gap:8px;align-items:center">${icon('warn')}<span>` : ''}${s.left} seconds left, then ${E(s.label)} rings again${last ? '</span></span>' : ''}</p>`;
      const go = `<button class="btn tall main grow" style="min-height:${o.big ? 72 : o.wide ? 84 : 132}px;font-size:var(--s36);border-radius:34px" data-do="up">I’m up</button>`;
      if (o.wide) return `${P.status(o, s.now)}<div class="cols"><div style="width:410px;flex:none">${P.stage(410, 300, 380)}<div style="height:24px;flex:none"></div></div><div class="grow" style="justify-content:center;gap:16px;padding:0 24px">${title}${tell}<div style="display:flex">${go}</div></div></div>${P.bar()}`;
      return `${P.status(o, s.now)}${o.big ? P.scene(o.w, 170, 430, 180) : P.stage(o.w, 360)}<div style="flex:${o.big ? '1 1 0' : 'none'};min-height:0;overflow:auto;padding:${o.big ? '4px 20px' : '34px 26px 30px'}">${title}${tell}</div><div class="foot" style="background:none">${go}</div>${P.bar()}`;
    },
    scene: (s, o) => ({ pose: 'rise', progress: s.left / 60, digits: UA.time(s.now, o).digits }),
    start: (v) => { const go = () => { v.s.left--; if (v.s.left < 1) return v.go('math', { now: '06:38', why: 'You didn’t answer “Are you up?”' }); v.draw(); v.later(1000, go); }; v.later(1000, go); },
    act: { up: (v) => v.go('up', {}) },
  };
})();
