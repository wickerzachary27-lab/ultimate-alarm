/* Everything you open at leisure besides the list and the editor: registering, first launch, permissions, nap, statistics, settings. */
(function () {
  const UA = window.UA, P = UA.parts, E = P.esc;
  const top = (title, close, act = 'home') => `<header class="top nav"><button class="tap" data-do="${act}" aria-label="${close ? 'Close' : 'Back'}">${icon(close ? 'close' : 'back')}</button><h1 class="t20 b">${title}</h1></header>`;
  const home = { home: (v) => v.go('list', {}) };
  /* Times inside a sentence, written the phone's way. */
  P.times = (text, o) => text.replace(/\b\d\d:\d\d\b/g, (t) => `<span class="nb">${P.say_time(t, o)}</span>`);
  P.sheet = (title, inner, buttons, close, high) => `<div class="scrim" data-do=""><div class="sheet" role="dialog" aria-modal="true" aria-label="${title}" style="${high ? 'height:calc(100% - 44px)' : ''}"><div style="display:flex;align-items:center"><h2 class="t24 b grow">${title}</h2>${high ? `<button class="tap" style="margin:-8px 8px 0 0" data-do="${close}" aria-label="Close">${icon('close')}</button>` : ''}</div><div class="inner grow">${inner}</div>${buttons.length ? `<div class="foot">${buttons.map(([t, a, c]) => `<button class="btn tall ${c}" data-do="${a}">${t}</button>`).join('')}</div>` : ''}${P.bar()}</div></div>`;
  const PROBLEM = {
    exact: ['warn', 'Alarms won’t ring', 'Android has to allow “Alarms & reminders” first.', 'Fix now'], both: ['warn', 'Alarms won’t ring', '“Alarms & reminders” and notifications are missing.', 'Fix both'],
    notifications: ['warn', 'The alarm screen may not open', 'The alarm rings, but without notifications you have to open Ultimate Alarm to stop it.', 'Allow notifications'],
    channel: ['warn', 'The alarm screen won’t open', 'The notification type “Ringing alarm” is switched off in Android.', 'Switch it on'],
    battery: ['battery', 'The phone may silence alarms', 'Battery use is set to “Restricted”.', 'Change battery use'],
    missed: ['warn', 'Work was cut off at 06:34', 'The phone stopped the app before you solved the challenge.', 'See what helps'],
    volume: ['quiet', 'Alarm volume is very low', 'You may not hear your next alarm.', 'Turn it up', 'info'], disturb: ['bell', 'Do Not Disturb blocks alarms', 'Your next alarm would make no sound.', 'Let alarms through'],
  };
  P.problem = (k) => { const [ic, title, text, button, kind = ''] = PROBLEM[k]; return `<section class="problem ${kind}" role="alert" data-do="fix"><h2 class="t20 b">${icon(ic)}<span>${title}</span></h2><p>${text}</p><button class="btn small main" data-do="fix">${button}</button></section>`; };
  UA.pickList = (s) => ['Gets you up', 'Can be done in bed'].map((g, k) => `<h3 class="t16 b acc" style="margin:${k ? 20 : 4}px 0 2px">${g}</h3><div class="rows">${Object.entries(UA.TYPES).filter(([, t]) => t[3] === 1 - k).map(([id, [name, ic, text]]) => `<button class="row" role="radio" aria-checked="${s.types.includes(id)}" data-do="take:${id}">${icon(ic, 28)}<span class="txt"><b>${name}</b><small>${text}</small></span>${s.types.includes(id) ? icon('check', 26, 'style="stroke-width:3.2"') : ''}</button>`).join('')}</div>`).join('');

  /* ---------- registering a text or a code ---------- */
  UA.screens.register = {
    state: { kind: 'text', step: 'look', zoom: 0.72, px: 450, py: 490, picH: 420, hits: [], torch: false },
    draw: (s, o) => {
      const t = s.kind === 'text', word = t ? '“Milk whole 1 litre”' : 'Barcode ending in 3457', v = { ...s, view: t ? 'milk' : 'barcode', hits: s.step === 'found' || s.step === 'works' ? (t ? ['MILK', 'WHOLE', 'LITRE'] : ['5901234123457']) : [], found: s.step === 'works', only: s.step === 'nothing' ? [] : t ? (s.step === 'short' ? ['1'] : ['MILK', 'WHOLE', 'LITRE']) : null };
      const [title, text, buttons] = {
        look: [t ? 'Point at a printed label' : 'Point at a barcode or QR code', t ? 'Choose something far from your bed. Reads Latin letters and numbers only.' : 'Choose one far from your bed, for example in the kitchen.', []],
        nothing: ['No text found yet', 'Reads Latin letters and numbers only. Move closer or switch on the flashlight.', []],
        short: ['This text is too short', '“1” is only one character. Choose a text with at least 4 letters.', []],
        found: ['Use this?', word, [['Use this', 'use', 'main'], ['Scan again', 'again', 'line']]],
        test: ['Scan it once more', `So you know it works in the morning: ${word}`, []],
        works: ['It works', `${word} is what you scan in the morning.`, [['Done', 'done', 'main']]],
        camera: ['The camera isn’t allowed', 'It’s needed to read your ' + (t ? 'label' : 'code') + '. Pictures are never saved.', [['Allow camera', 'allow', 'main']]],
      }[s.step];
      const W = o.wide ? 420 : o.w - 32, H = o.wide ? o.h - 120 : o.big ? 200 : s.picH, bad = ['nothing', 'short'].includes(s.step);
      const pic = s.step === 'camera' ? `<div class="grow" style="display:grid;place-items:center;border-radius:20px;box-shadow:inset 0 0 0 2px var(--edge);margin:0 16px;min-height:160px">${icon('camera', 72)}</div>` : `<div class="picture" data-pic="1" style="margin:0 16px;${o.big ? `height:${H}px;flex:none` : 'flex:1 1 0'}" role="img" aria-label="Camera picture">${P.look(v, W, H)}${P.torch(s.torch, 'position:absolute;right:12px;bottom:12px')}</div>`;
      const say = `<div class="gap" style="padding-top:16px;padding-bottom:10px;min-height:${o.big || o.wide ? 0 : 118}px" role="status"><h2 class="t24 b" style="display:flex;gap:10px;align-items:center">${bad ? icon('hint', 28) : s.step === 'works' ? icon('check', 28, 'style="stroke-width:3.4"') : ''}<span>${title}</span></h2><p style="margin-top:4px">${text}</p></div>`;
      const foot = buttons.length ? `<div class="foot" style="flex-direction:column">${buttons.map(([x, a, c]) => `<button class="btn ${c}" style="min-height:60px" data-do="${a}">${x}</button>`).join('')}</div>` : '<div style="height:10px;flex:none"></div>';
      const head = top(t ? 'Your own label' : 'Your own code', true, 'editor');
      if (o.wide) return `${P.status(o, '23:20')}<div class="cols"><div style="width:452px;padding:8px 0">${pic}</div><div class="grow">${head}<div class="body">${say}</div>${foot}</div></div>${P.bar()}`;
      if (o.big) return `${P.status(o, '23:20')}${head}<div class="body" style="display:flex;flex-direction:column">${pic}${say}</div>${foot}${P.bar()}`;
      return `${P.status(o, '23:20')}${head}${pic}${say}${foot}${P.bar()}`;
    },
    scene: () => ({}), after: (v) => { const p = v.root.querySelector('[data-pic]'); if (p && p.clientHeight && !v.o.wide && !v.o.big && Math.abs(p.clientHeight - v.s.picH) > 1) { v.s.picH = p.clientHeight; v.draw(); } },
    start: (v) => { if (v.s.step === 'look') v.later(2600, () => v.set({ step: 'found' })); if (v.s.step === 'test') v.later(2200, () => v.set({ step: 'works' })); },
    act: { torch: (v) => (v.s.torch = !v.s.torch), again: (v) => v.go('register', { kind: v.s.kind }), use: (v) => v.go('register', { kind: v.s.kind, step: 'test' }), allow: (v) => v.go('register', { kind: v.s.kind }), editor: (v) => v.go('editor', {}), done: (v) => v.go('editor', v.s.kind === 'text' ? { mode: 'single', types: ['text'], source: 'label', label: 'Milk whole 1 litre' } : { mode: 'single', types: ['code'], code: 'Barcode ending in 3457' }) },
  };

  /* ---------- first launch ---------- */
  UA.screens.first = {
    state: {},
    draw: (s, o) => {
      const title = `<h1 class="b ${o.big ? 't36' : 't50'}" style="text-wrap:balance">It stops when you’re up</h1>`, text = `<p style="margin-top:14px">Solve sums, find a color or walk 60 steps. You choose what ends your alarm.</p><p style="margin-top:12px"><b class="b">In an emergency,</b> hold “Emergency stop” for 3 seconds. It’s on every alarm screen.</p>`;
      const foot = `<div class="foot"><button class="btn tall main grow" data-do="next">Set it up</button></div>`;
      if (o.wide) return `${P.status(o, '20:04')}<div class="cols"><div style="width:400px">${P.stage(400, 290, 400)}<div style="height:20px;flex:none"></div></div><div class="grow"><div class="body gap" style="display:grid;align-content:center">${title}${text}</div>${foot}</div></div>${P.bar()}`;
      return `${P.status(o, '20:04')}${o.big ? '' : P.stage(o.w, 340)}<div class="${o.big ? 'body' : ''}" style="padding:${o.big ? '0 20px' : '34px 26px 26px'};flex:${o.big ? '1 1 0' : 'none'}">${o.big ? P.scene(o.w - 40, 136, 480, 172) : ''}${title}${text}</div>${foot}${P.bar()}`;
    },
    scene: (s, o) => ({ pose: 'rise', awake: true, progress: 0.56, digits: UA.time('06:30', o).digits }), act: { next: (v) => v.go('permissions', { setup: true, lost: ['notifications', 'full', 'battery', 'camera', 'motion'] }) },
  };

  /* ---------- permissions ---------- */
  const NEED = [
    ['exact', 'Alarms & reminders', 'Rings to the minute.', 'Allow exact alarms'], ['notifications', 'Notifications', 'Shows the ringing alarm.', 'Allow notifications'], ['full', 'Full-screen alarms', 'Opens the alarm on a locked phone.', 'Allow full-screen alarms'],
    ['battery', 'Unrestricted battery use', 'So the phone doesn’t silence the alarm. Choose “All apps”, find Ultimate Alarm and choose “Don’t optimize”.', 'Open the battery list'], ['pause', 'Don’t pause this app when unused', 'Otherwise Android takes its permissions away after months.', 'Open app settings'],
  ], SOME = [['camera', 'Camera', 'For Color Hunt, Scan text and QR / barcode. Choose “While using the app”. Pictures are never saved.', 'Allow camera'], ['motion', 'Physical activity', 'For counting steps.', 'Allow physical activity']];
  UA.screens.permissions = {
    state: { lost: ['full', 'camera'], setup: false },
    draw: (s, o) => {
      const row = ([id, name, why, button]) => { const off = s.lost.includes(id), no = (s.refused || []).includes(id); return `<div style="padding:10px 0 ${off ? 16 : 10}px" role="group" aria-label="${E(name)}, ${off ? 'missing' : 'allowed'}"><div style="display:flex;gap:10px;align-items:center"><span class="stick ${off ? 'down' : ''}"><i></i></span><p class="grow"><b class="b" style="display:block">${name}</b><span class="m ${off ? 'err b' : 'q'}">${off ? 'Missing' : 'Allowed'}</span></p></div>${off ? `<p style="margin:2px 0 12px">${no ? `${why.split('. ')[0].replace(/\.?$/, '.')} You said no before, so only Android’s settings can change it.` : why}</p><button class="btn small main" style="width:100%" data-do="allow:${id}">${no ? 'Open Android’s settings' : button}</button>` : ''}</div>`; };
      const need = NEED.filter(([id]) => s.lost.includes(id)), ready = !need.length, n = need.length;
      const lead = ready ? 'Your alarms can ring.' : `${n} ${n === 1 ? 'thing is' : 'things are'} missing for your alarms.`;
      const foot = s.setup ? `<div class="foot"><button class="btn tall ${ready ? 'main' : 'line'} grow" data-do="next">${ready ? 'Set your first alarm' : `Continue without ${n === 1 && need[0][0] === 'notifications' ? 'notifications' : n === 1 ? 'it' : 'them'}`}</button></div>` : '';
      return `${P.status(o, '20:05')}${top(s.setup ? 'What your alarm needs' : 'Permissions and battery')}<div class="body one"><div class="gap"><p class="t24 b" style="padding:6px 0 4px;text-wrap:balance" role="status">${lead}</p><h2 class="t16 b acc" style="margin-top:18px">Needed so that alarms work</h2><div class="rows">${NEED.map(row).join('')}</div><h2 class="t16 b acc" style="margin-top:26px">Only for some challenges</h2><div class="rows">${SOME.map(row).join('')}</div><div style="height:16px"></div></div></div>${foot}${P.bar()}`;
    },
    scene: () => ({}), act: { ...home, allow: (v, id) => (v.s.lost = v.s.lost.filter((x) => x !== id)), next: (v) => v.go('list', { list: [] }) },
  };

  /* ---------- nap ---------- */
  const later = (min) => { const m = (23 * 60 + 18 + min) % 1440; return `${String(Math.floor(m / 60)).padStart(2, '0')}:${String(m % 60).padStart(2, '0')}`; };
  UA.screens.nap = {
    state: { min: 20, running: false },
    draw: (s, o) => {
      const line = s.running ? `Rings at ${P.say_time('23:36', o)}, in 18 min` : `Rings at ${P.say_time(later(s.min), o)}, with Math`;
      const text = `<p class="gap t20 b acc" style="text-align:center" role="status">${line}</p>`, grid = s.running ? '' : `<div class="gap" style="padding-top:22px"><div class="lengths" role="radiogroup" aria-label="Length">${[10, 20, 30, 45, 60, 90].map((m) => `<button role="radio" aria-checked="${m === s.min}" data-do="min:${m}"><b class="t36 b">${m}</b><small>min</small></button>`).join('')}</div></div>`;
      const foot = s.running ? '<div class="foot"><button class="btn tall line grow" data-do="cancel">Cancel nap</button></div>' : `<div class="foot"><button class="btn tall main grow" data-do="start">Nap for ${s.min} min</button></div>`, head = top(s.running ? 'A nap is running' : 'Nap timer');
      if (o.wide) return `${P.status(o, '23:18')}${head}<div class="cols"><div style="width:400px">${P.stage(400, 190)}${text}<div style="height:16px;flex:none"></div></div><div class="grow"><div class="body">${grid}</div>${foot}</div></div>${P.bar()}`;
      return `${P.status(o, '23:18')}${head}${o.big ? `<div class="body">${P.scene(o.w, 140, 520, 176)}${text}${grid}</div>` : `${P.stage(o.w, 300)}<div style="height:22px;flex:none"></div>${text}${grid}<div style="flex:none;height:${s.running ? 190 : 22}px"></div>`}${foot}${P.bar()}`;
    },
    scene: (s, o) => ({ pose: 'sleep', digits: UA.time(s.running ? '23:36' : later(s.min), o).digits }),
    act: { ...home, min: (v, m) => (v.s.min = +m), cancel: (v) => (v.s.running = false), start: (v) => v.go('list', { nap: later(v.s.min), line: `Next: nap, in ${v.s.min} min` }) },
  };

  /* ---------- statistics ---------- */
  const LAST = [[1, 0], [1, 1], [1, 2], [0], [0], [1, 0], [2, 1], [1, 0], [1, 1], [1, 0], [0], [0], [1, 1], [1, 0]]; /* Wednesday to Tuesday: 1 up, 2 emergency stop, 0 no alarm; then snoozes */
  const NAMES = ['Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday', 'Monday', 'Tuesday'];
  const FOUND = [['Tomato red', '#C93A2C', 91, 'Today'], ['Mustard', '#C79A35', 88, 'Yesterday'], ['Navy blue', null, 0, 'Friday'], ['Snow white', '#ECE8DF', 94, 'Last Tuesday']];
  const TO = { 'Tomato red': '#D7322B', Mustard: '#D4A12A', 'Navy blue': '#1F2F57', 'Snow white': '#F7F7F2' };
  UA.screens.stats = {
    state: { empty: false },
    draw: (s, o) => {
      const head = top('Statistics');
      if (s.empty) { const t = `<h2 class="t36 b" style="text-align:center;padding:26px 24px 10px;text-wrap:balance">Nothing here yet</h2><p class="gap" style="text-align:center;text-wrap:balance">Your wake-ups appear here after your first alarm. Tests and naps don’t count.</p>`; return `${P.status(o, '23:18')}${head}${o.big || o.wide ? `<div class="body one">${P.scene(o.wide ? 600 : o.w, 150, o.wide ? 900 : 480, 172)}${t}</div>` : `${P.stage(o.w, 330)}${t}<div style="height:190px;flex:none"></div>`}${P.bar()}`; }
      const day = ([k, n = 0], i) => `<div class="${i === 13 ? 'today' : ''}" role="listitem" aria-label="${NAMES[i % 7]}${i === 13 ? ', today' : ''}: ${k === 0 ? 'no alarm' : (k === 1 ? 'got up with a challenge' : '1 emergency stop') + `, ${n} ${n === 1 ? 'snooze' : 'snoozes'}`}">${'<i class="sn"></i>'.repeat(n)}<i class="${['no', 'up', 'stop'][k]}"></i><span class="l b">${NAMES[i % 7][0]}</span></div>`;
      const key = (c, text) => `<span style="display:flex;align-items:center;gap:8px"><span class="days" style="display:block"><i class="${c}" style="display:block"></i></span>${text}</span>`;
      const big = `<div style="display:flex;align-items:flex-end;gap:14px;flex-wrap:wrap"><b class="b" style="font-size:${o.big ? 120 : 150}px;line-height:.8;letter-spacing:-.06em">5</b><p class="t24 b" style="flex:1;min-width:130px">days in a row</p></div><p class="m q" style="margin-top:16px;text-wrap:pretty">Days on which you stopped the alarm with a challenge. Days without an alarm don’t break it.</p>`;
      const fact = (name, v) => `<div class="both" style="min-height:60px;flex-wrap:wrap;gap:0 12px"><span class="grow" style="min-width:150px">${name}</span><b class="t24 b nb">${v}</b></div>`;
      const chart = `<h2 class="t24 b">Last 14 days</h2><div class="days" role="list" style="min-height:110px;margin-top:14px">${LAST.map(day).join('')}</div><div style="display:flex;flex-wrap:wrap;gap:8px 20px;margin-top:16px">${key('up', 'Got up')}${key('sn', 'Snooze')}${key('stop', 'Emergency stop')}</div>`;
      const colors = `<h2 class="t24 b">Color Hunt</h2><div class="rows">${FOUND.map(([n, c, p, d]) => `<div style="padding:12px 0"><div style="display:flex;gap:12px;align-items:center"><p class="grow"><b class="b" style="display:block">${n}</b><span class="m q">${d}</span></p><b class="t20 b nb">${c ? p + ' %' : 'not found'}</b></div><div style="display:flex;gap:16px;margin-top:8px"><span style="display:flex;gap:8px;align-items:center"><i class="sample" style="background:${TO[n]}"></i>Target</span>${c ? `<span style="display:flex;gap:8px;align-items:center"><i class="sample" style="background:${c}"></i>Yours</span>` : ''}</div></div>`).join('')}</div>`;
      return `${P.status(o, '23:18')}${head}<div class="body one"><div class="gap"><section style="padding-top:18px">${big}</section><section class="rows" style="margin-top:20px">${fact('Time to stop the alarm', '1 min 11 s')}${fact('Average color match', '91 %')}</section><section style="margin-top:28px">${chart}</section><section style="margin-top:34px;padding-bottom:20px">${colors}</section></div></div>${P.bar()}`;
    },
    scene: (s, o) => ({ pose: 'sleep', digits: UA.time('23:18', o).digits }), act: home,
  };

  /* ---------- settings ---------- */
  const SAID = {
    saved: ['check', '4 alarms saved to “ultimate-alarm-backup.json”. The file includes your registered texts and codes.'], partly: ['check', '2 alarms added. 3 were already here. 1 couldn’t be read. Bedtime reminder updated.'],
    error: ['warn', 'This file isn’t an Ultimate Alarm backup. Choose the file you saved from this app.'],
  };
  UA.screens.settings = {
    state: { bed: false, sleep: 480, usual: null, said: '' },
    draw: (s, o) => {
      const go = (ic, name, text, act, extra = '') => `<button class="row" data-do="${act}">${icon(ic, 28)}<span class="txt"><b>${name}</b>${text ? `<small>${text}</small>` : ''}</span>${extra || icon('next')}</button>`;
      const c = LOOK[o.set], dots = `<span style="display:flex" aria-hidden="true">${[c.ring.ground, c.dark.scene.flat, c.ring.pad].map((x, i) => `<i style="width:28px;height:28px;border-radius:50%;background:${x};box-shadow:0 0 0 2px var(--ground), inset 0 0 0 2px var(--edge);margin-left:${i ? -8 : 0}px"></i>`).join('')}</span>`;
      const h = `${Math.floor(s.sleep / 60)} h${s.sleep % 60 ? ` ${s.sleep % 60} min` : ''}`, at = (6 * 60 + 30 - s.sleep - 15 + 2880) % 1440, t = `${String(Math.floor(at / 60)).padStart(2, '0')}:${String(at % 60).padStart(2, '0')}`;
      const hm = (m) => `${String(Math.floor(m / 60)).padStart(2, '0')}:${String(m % 60).padStart(2, '0')}`;
      const said = SAID[s.said], box = said ? `<p role="status" class="b ${said[0] === 'warn' ? 'err' : ''}" style="display:flex;gap:12px;padding:14px 0 16px;border:0">${icon(said[0], 28, 'style="stroke-width:3"')}<span>${said[1]}</span></p>` : '';
      const sec = (name, rows) => `<section style="margin-top:26px"><h2 class="t24 b" style="margin-bottom:4px">${name}</h2><div class="rows">${rows}</div></section>`;
      return `${P.status(o, '23:18')}${top('Settings')}<div class="body one"><div class="gap"><div class="rows">${go('sun', 'Colors', c.name, 'colors', dots + icon('next'))}<div><button class="row" role="switch" aria-checked="${s.bed}" data-do="bed">${icon('bell', 28)}<span class="txt"><b>Bedtime reminder</b><small>15 min before it’s time to sleep</small></span><span class="switch"><i></i></span></button>${s.bed ? `<div style="display:grid;gap:12px;padding:4px 0 16px">${P.step('Sleep', `Sleep ${h}`, 'sleep')}<p class="b acc" role="status">Next reminder: tomorrow at ${P.say_time(t, o)}, for your alarm at ${P.say_time('06:30', o)}</p></div>` : ''}</div><div><button class="row" role="switch" aria-checked="${s.usual != null}" data-do="usual">${icon('snooze', 28)}<span class="txt"><b>Usual bedtime</b><small>Your list counts down to it while no alarm is on</small></span><span class="switch"><i></i></span></button>${s.usual != null ? `<div style="padding:4px 0 16px">${P.step('Usual bedtime', P.say_time(hm(s.usual), o), 'usualtime')}</div>` : ''}</div>${go('battery', 'Permissions and battery', 'Everything your alarms need is allowed', 'permissions')}${go('play', 'Test my alarm', 'Rings 10 seconds later. Lock your phone first', 'test')}</div>
        ${sec('Your alarms as a file', `${go('file', 'Save to a file', 'For a new phone', 'save')}${go('file', 'Load from a file', 'Adds alarms, removes none', 'load')}${box}`)}
        ${sec('About', `<div style="padding:12px 0"><b class="b">Private by design</b><p class="m q" style="margin-top:2px">The app has no internet access. Your phone’s own backup may include your alarms and history.</p></div>${go('hint', 'Open-source licenses', '', 'lic')}${go('ask', 'Report a problem', 'Opens the project page in your browser', 'report')}<p class="m q" style="padding:16px 0 24px">Version 1.0</p>`)}</div></div>${P.bar()}`;
    },
    scene: () => ({}), act: { ...home, colors: (v) => v.go('colors', {}), bed: (v) => (v.s.bed = !v.s.bed), usual: (v) => (v.s.usual = v.s.usual == null ? 1350 : null), usualtime: (v, d) => (v.s.usual = (v.s.usual + 15 * d + 1440) % 1440), sleep: (v, d) => (v.s.sleep = Math.max(240, Math.min(720, v.s.sleep + 15 * d))), permissions: (v) => v.go('permissions', { lost: [] }), test: (v) => v.go('math', { why: 'This is a test', label: 'Test', now: '23:19' }), save: (v) => (v.s.said = 'saved'), load: (v) => (v.s.said = 'partly') },
  };
  UA.screens.colors = {
    state: {},
    draw: (s, o) => {
      const one = ([id, c]) => `<button role="radio" aria-checked="${id === o.set}" aria-label="${c.name}" data-do="set:${id}"><span class="show" data-skip="a small picture of the digits; the name stands below">${[['dark', c.dark.scene.flat], ['light', c.light.scene.flat], ['ring', c.ring.scene.flat]].map(([m, d]) => `<i style="background:${c[m].ground};color:${d}">6:30</i>`).join('')}</span><span class="b" style="display:flex;gap:4px;justify-content:center;align-items:center;min-height:36px">${id === o.set ? icon('check', 22, 'style="stroke-width:3.4"') : ''}${c.name}</span></button>`;
      const pick = `<div class="gap"><div class="sets" role="radiogroup" aria-label="Colors">${Object.entries(LOOK).map(one).join('')}</div><p class="m q" style="padding:12px 0 24px">From top to bottom: dark, light, ringing. Dark or light follows your phone.</p></div>`;
      if (o.wide) return `${P.status(o, '23:18')}${top('Colors')}<div class="cols"><div style="width:390px">${P.stage(390, 210)}</div><div class="body grow">${pick}</div></div>${P.bar()}`;
      return `${P.status(o, '23:18')}${top('Colors')}${o.big ? `<div class="body">${P.scene(o.w, 130, 560, 172)}${pick.replace('class="sets"', 'class="sets" style="grid-template-columns:1fr;gap:26px;margin-top:20px"')}</div>` : `${P.stage(o.w, 320)}<div style="height:36px;flex:none"></div>${pick}`}${P.bar()}`;
    },
    scene: (s, o) => ({ pose: 'sleep', digits: UA.time('06:30', o).digits }), act: { home: (v) => v.go('settings', {}), set: (v, id) => { v.o.set = id; } },
  };
})();
