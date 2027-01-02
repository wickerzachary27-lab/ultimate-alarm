/* The first four screens: the list, the editor, ringing with Color Hunt, ringing with Activity. */
(function () {
  const UA = window.UA, P = UA.parts, E = P.esc;
  const DAYS = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'], NOW = { day: 1, min: 23 * 60 + 18 }; /* a Tuesday, 23:18 */
  UA.TYPES = {
    math: ['Math', 'math', 'Solve sums', 0], phrase: ['Type a phrase', 'phrase', 'Type a sentence without a mistake', 0], memory: ['Memory', 'memory', 'Repeat which tiles light up', 0],
    shake: ['Shake', 'shake', 'Shake the phone hard', 0], code: ['QR / barcode', 'code', 'Scan a code you put somewhere else', 1], hunt: ['Color Hunt', 'hunt', 'Find a color somewhere in your home', 1],
    text: ['Scan text', 'text', 'Find a word on something in the house', 1], activity: ['Activity', 'activity', 'Walk, squat or do jumping jacks', 1],
  };
  const LEVEL = { easy: 'Easy', normal: 'Normal', hard: 'Hard' };
  UA.span = (min) => (min < 60 ? `${min} min` : min < 1440 ? `${Math.floor(min / 60)} h ${min % 60} min` : `${Math.floor(min / 1440)} ${min < 2880 ? 'day' : 'days'} ${Math.floor((min % 1440) / 60)} h`);
  UA.nextRing = (time, days) => {
    const [h, m] = time.split(':').map(Number), at = h * 60 + m;
    for (let d = 0; d < 8; d++) { const wd = (NOW.day + d) % 7; if ((d > 0 || at > NOW.min) && (!days.length || days.includes(wd))) return { day: d === 0 ? 'today' : d === 1 ? 'tomorrow' : DAYS[wd], in: d * 1440 + at - NOW.min }; }
  };
  UA.days = (d) => { const k = d.join(''); return !k ? 'Once' : k === '01234' ? 'Weekdays' : k === '56' ? 'Weekends' : k === '0123456' ? 'Every day' : d.map((i) => DAYS[i].slice(0, 3)).join(' '); };

  /* ---------- the list ---------- */
  UA.ALARMS = [
    { t: '06:30', name: 'Work', days: [0, 1, 2, 3, 4], what: 'Math → Color Hunt · Normal', on: 1 }, { t: '07:15', name: 'Class', days: [1, 3], what: 'Memory · Easy', on: 1 },
    { t: '08:00', name: 'Long run', days: [5, 6], what: 'Activity · Hard', on: 1 }, { t: '04:50', name: 'Airport', days: [], what: 'QR / barcode · Normal', on: 0 },
  ];
  const LONG = 'Early shift at the hospital, take the blue folder and the keys';
  UA.LONG = LONG;
  const alarmRow = (a, i, o, first) => {
    const note = a.skip ? `<span class="mark">${icon('arrow', 20)}Skips tomorrow</span>` : a.snoozed ? `<span class="mark">${icon('snooze', 20)}Snoozed until ${P.say_time(a.snoozed, o)}</span>` : a.problem ? `<span class="mark err">${icon('warn', 20)}${a.problem}</span>` : a.used ? `<span class="mark">${icon('swap', 20)}${a.used}</span>` : '';
    return `<div class="alarm ${a.on ? '' : 'off'} ${first ? 'first' : ''}" role="group" aria-checked="${!!a.on}"><button class="both" data-do="edit:${i}" aria-label="${E(`${P.say_time(a.t, o)}, ${a.name}, ${UA.days(a.days)}, ${a.what}. Edit`)}">
      <b class="when b ${first ? 't62' : 't36'}">${P.time(a.t, o)}</b><span class="txt wrap"><b class="b">${E(a.name)}</b>${first ? '<br>' : ' · '}${UA.days(a.days)}${first ? '' : `<small>${E(a.what)}</small>`}${note && !first ? `<br>${note}` : ''}</span></button>
      ${P.switch(a.on, 'Alarm at ' + P.say_time(a.t, o), 'switch:' + i)}</div>${first ? `<div class="gap" style="display:flex;align-items:center;gap:8px 12px;flex-wrap:wrap;margin:-2px 0 10px"><span class="m q" style="flex:1 1 170px">${note ? `<span style="display:block">${note}</span>` : ''}${E(a.what)}</span><button class="btn small line" data-do="skip:${i}" ${a.snoozed ? 'hidden' : ''} aria-label="${a.skip ? "Don't skip" : 'Skip next'}, alarm at ${P.say_time(a.t, o)}">${a.skip ? 'Don’t skip' : 'Skip next'}</button></div>` : ''}`;
  };
  UA.listNext = (list) => list.map((a, i) => ({ a, i, n: UA.nextRing(a.t, a.days) })).filter((x) => x.a.on).sort((x, y) => x.n.in - y.n.in)[0];
  UA.screens.list = {
    state: (o) => ({ list: structuredClone(UA.ALARMS).map((a) => (o.font > 1.3 && a.name === 'Work' ? { ...a, name: LONG } : a)), tested: false }),
    draw: (s, o) => {
      const n = UA.listNext(s.list), none = !s.list.length, now = s.now || '23:18', line = s.line ? P.times(s.line, o) : n ? `Next: ${n.n.day}, <span class="nb">in ${UA.span(n.n.in)}</span>` : none ? 'No alarm yet' : 'No alarm is on';
      const order = n ? [n.i, ...s.list.map((_, i) => i).filter((i) => i !== n.i)] : s.list.map((_, i) => i);
      const top = `<header class="top"><h1 class="t20 b">Ultimate Alarm</h1><button class="tap" data-do="go:nap" aria-label="Nap timer">${icon('nap')}</button><button class="tap" data-do="go:stats" aria-label="Statistics">${icon('stats')}</button><button class="tap" data-do="go:settings" aria-label="Settings">${icon('settings')}</button></header>`;
      const count = `<p class="gap b acc ${o.big ? 't16' : 't20'}" style="position:relative;z-index:2">${line}</p>`;
      // No alarm on: the digits show the current time, and this line says so. The bedtime is the usual one from the settings.
      const clock = n || s.nap ? '' : `<p class="gap m q" style="position:relative;z-index:2;text-wrap:balance">It’s ${P.say_time(now, o)}. <span class="nb">Bedtime in 27 min</span></p>`;
      const foot = `<div class="foot">${s.tested ? '' : '<button class="btn tall line grow" style="font-size:var(--s20)" data-do="test">Test my alarm</button>'}<button class="btn tall main ${s.tested ? 'grow' : ''}" style="${s.tested ? '' : 'width:92px'}" data-do="add" aria-label="Add alarm">${icon('plus', 30, 'style="stroke-width:3.2"')}${s.tested ? 'New alarm' : ''}</button></div>`;
      const rows = order.map((i, k) => alarmRow(s.list[i], i, o, k === 0 && !!n)).join('');
      const cards = (s.problems || []).map((k) => P.problem(k)).join(''), snack = s.snack ? `<div class="snack" role="status">${icon(s.snack[0])}<span class="grow">${P.times(s.snack[1], o)}</span>${s.snack[2] ? `<button class="tap b" style="width:auto;padding:0 12px" data-do="undo">${s.snack[2]}</button>` : ''}</div>` : '';
      const nap = s.nap ? `<div class="alarm" role="group"><span class="acc">${icon('nap', 30)}</span><span class="txt"><b class="b">Nap rings at ${P.say_time(s.nap, o)}</b><small>in 18 min, with Math</small></span><button class="btn small line" data-do="cancelnap" style="margin-right:14px">Cancel</button></div>` : '';
      const ask = s.off ? P.sheet('Switch off a snoozed alarm?', `<p>Solve the challenge to switch it off. Otherwise it rings again at ${P.say_time('07:10', o)}.</p>`, [['Solve the challenge', 'solve', 'main'], ['Leave it on', 'leave', 'line']], 'leave') : '';
      if (none && !cards) { const text = `<p class="gap" style="text-align:center;text-wrap:balance">Your first alarm takes a minute. You choose what gets you up.</p>`, big = `<div class="foot" style="flex-direction:column"><button class="btn tall main" data-do="add">${icon('plus', 30, 'style="stroke-width:3.2"')}Set your first alarm</button></div>`, title = `<h2 class="t36 b" style="text-align:center;margin:26px 20px 10px">${line}</h2>`; return o.wide ? `${P.status(o, now)}${top}<div class="cols"><div style="width:400px">${clock}${P.stage(400, 250)}</div><div class="grow" style="justify-content:center">${title}${text}${big}</div></div>${P.bar()}` : `${P.status(o, now)}${top}${clock}${P.stage(o.w, o.big ? 150 : 330)}${title}${text}<div style="height:${o.big ? 10 : 90}px;flex:none"></div>${big}${P.bar()}`; }
      if (o.wide) return `${P.status(o, now)}<div class="cols"><div style="width:390px;flex:none">${top}${count}${clock}${P.scene(390, 190, 480, 222)}<div style="flex:1"></div>${foot}</div><div class="body grow" style="padding-top:8px">${cards}${nap}${rows}</div></div>${snack}${P.bar()}${ask}`;
      const heap = o.big ? P.scene(o.w, 130, 620, 200) : cards ? P.scene(o.w, 150, 560, 184) : P.scene(o.w, 262, o.w, 226, `margin:${nap ? '-46px 0 -14px' : '-22px 0 0'}`);
      return `${P.status(o, now)}${top}${o.big ? '' : cards}<div class="body">${o.big ? cards : ''}${count}${clock}${heap}${nap}${rows}<div style="height:12px"></div></div>${snack}${foot}${P.bar()}${ask}`;
    },
    scene: (s, o) => { const n = UA.listNext(s.list); return { pose: 'sleep', digits: UA.time(s.nap || (s.list.some((a) => a.snoozed) ? '07:10' : n ? n.a.t : s.now || '23:18'), o).digits }; },
    act: { leave: (v) => (v.s.off = false), solve: (v) => v.go('math', { now: '07:06', note: ['bell', 'Solve this to switch the alarm off'] }), undo: (v) => { v.s.snack = null; if (v.s.gone) v.s.list.splice(1, 0, v.s.gone); v.s.gone = null; }, cancelnap: (v) => { v.s.nap = null; v.s.line = ''; }, add: (v) => v.go('editor', { old: false, t: '07:00', days: [], types: ['math'], mode: 'single', name: '' }), edit: (v, i) => v.go('editor', {}), test: (v) => v.go('math', { why: 'This is a test', label: 'Test', now: '23:19' }), fix: (v) => v.go('permissions', {}), go: (v, to) => v.go(to, {}),
      switch: (v, i) => { const a = v.s.list[i]; if (a.snoozed) return (v.s.off = true); a.on = a.on ? 0 : 1; a.skip = 0; }, skip: (v, i) => { const a = v.s.list[i]; a.skip = a.skip ? 0 : 1; } },
  };

  /* ---------- the editor ---------- */
  const explain = (t, l) => ({
    math: { easy: '3 sums like 7 + 5', normal: '3 sums like 24 + 15', hard: '4 sums like 19 × 9 + 19 × 9' }, phrase: { easy: 'a sentence of 6 words', normal: 'a sentence of 10 words', hard: 'a sentence of 16 words' },
    memory: { easy: '4 tiles', normal: '6 tiles', hard: '8 tiles' }, shake: { easy: '20 shakes', normal: '40 shakes', hard: '70 shakes' }, code: { easy: 'your own code', normal: 'your own code', hard: 'your own code' },
    hunt: { easy: 'match 70 %', normal: 'match 85 %', hard: 'match 93 %, rarer colors' }, text: { easy: 'an easy word', normal: 'a longer word', hard: 'a rare word' }, activity: { easy: '30 steps', normal: '60 steps', hard: '120 steps' },
  })[t][l];
  const opens = (key, s, ic, title, value, inner) => `<div><button class="row" aria-expanded="${s.open === key}" data-do="open:${key}">${icon(ic)}<span class="txt"><b>${title}</b><small>${value}</small></span><span style="transition:transform .25s;transform:rotate(${s.open === key ? 180 : 0}deg)">${icon('open')}</span></button>${s.open === key ? `<div style="padding:2px 0 18px;display:grid;gap:12px">${inner()}</div>` : ''}</div>`;
  const step = (name, text, act) => `<div class="both" role="group" aria-label="${E(name)}"><button class="tap line" style="box-shadow:inset 0 0 0 2px var(--edge)" data-do="${act}:-1" aria-label="Less">${icon('minus')}</button><p class="grow b" style="text-align:center" aria-live="polite">${text}</p><button class="tap" style="box-shadow:inset 0 0 0 2px var(--edge)" data-do="${act}:1" aria-label="More">${icon('plus')}</button></div>`;
  const toggle = (on, text, act) => `<button class="row" role="switch" aria-checked="${!!on}" data-do="${act}"><span class="txt">${text}</span><span class="switch"><i></i></span></button>`;
  P.opens = opens; P.step = step; P.toggle = toggle;
  UA.screens.editor = {
    state: (o) => ({ t: '06:30', name: o.font > 1.3 ? LONG : 'Work', days: [0, 1, 2, 3, 4], mode: 'chain', types: ['math', 'hunt'], level: 'normal', old: true, open: '', snooze: 3, steps: '10 → 7 → 5', solve: false, pre: '0', sun: false, ramp: 30, vib: 'Standard', check: true, later: '5', instead: 'math', picking: '', typed: '', focus: false, kind: 'steps', count: 60, source: 'word', beat: 0 }),
    draw: (s, o) => {
      const n = UA.nextRing(s.t, s.days), x = UA.time(s.t, o), full = s.days.length === 7 ? 'every day' : s.days.length && UA.days(s.days) !== 'Once' ? (UA.days(s.days) === 'Weekdays' ? 'every weekday' : UA.days(s.days) === 'Weekends' ? 'every weekend' : 'every ' + UA.days(s.days)) : 'once';
      const line = `Rings ${full}, next ${n.day} at ${P.say_time(s.t, o)}, <span class="nb">in ${UA.span(n.in)}</span>`.replace('Rings once, next', 'Rings once,');
      const top = `<header class="top nav"><button class="tap" data-do="back" aria-label="Back">${icon('back')}</button><h1 class="t20 b">${s.old ? 'Edit alarm' : 'New alarm'}</h1>${s.old ? `<button class="tap" data-do="delete" aria-label="Delete alarm at ${P.say_time(s.t, o)}">${icon('trash')}</button>` : ''}</header>`;
      const W = o.wide ? 390 : o.w, units = o.big ? 540 : 500, sc = W / units, three = x.digits.length === 3, H = Math.round(178 * sc);
      const mid = (three ? 143 : 195) + units / 2 - 195, l = (three ? 48 : 22) + units / 2 - 195, r = (three ? 316 : 368) + units / 2 - 195;
      const pick = (k, a, b, name) => `<button data-do="pick:${k}" aria-label="${name}" aria-pressed="${s.picking === k}" style="position:absolute;top:0;bottom:-8px;left:${a * sc}px;width:${(b - a) * sc}px"><i style="position:absolute;left:0;right:0;bottom:0;height:${s.picking === k ? 8 : 4}px;border-radius:4px;background:var(--${s.picking === k ? 'accent' : 'edge'})"></i></button>`;
      const half = x.half ? `<div class="seg" role="radiogroup" aria-label="Morning or afternoon" style="position:absolute;right:${o.big ? 8 : 12}px;top:${H / 2 - 44}px;flex-direction:column;min-height:88px;width:58px"><button role="radio" aria-checked="${x.half === 'AM'}" data-do="half">AM</button><button role="radio" aria-checked="${x.half === 'PM'}" data-do="half">PM</button></div>` : '';
      const shift = x.half ? 'margin-left:-30px;' : '';
      const time = `<div style="position:relative;height:${H + 12}px;flex:none"><div style="position:relative;${shift}">${P.scene(W, H, units, 160)}${pick('h', l, mid - 26, `Hour, ${x.text.split(':')[0]}`)}${pick('m', mid + 26, r, `Minute, ${x.text.split(':')[1]}`)}</div>${half}</div>`;
      const live = `<p class="gap b acc ${o.big ? 't16' : 't20'}" aria-live="polite" style="margin-top:14px;text-align:center;text-wrap:balance">${s.skip ? `${icon('arrow', 22, 'style="display:inline;vertical-align:-4px"')} Skips tomorrow, next Thursday at ${P.say_time(s.t, o)}` : line}</p>${s.skip ? '<div class="gap" style="display:flex;justify-content:center;margin-top:10px"><button class="btn small line" data-do="unskip">Don’t skip</button></div>' : ''}`;
      const week = `<div class="gap" style="margin-top:16px"><div class="week" role="group" aria-label="Repeat">${DAYS.map((d, i) => `<button role="checkbox" aria-checked="${s.days.includes(i)}" aria-label="${d}" data-do="day:${i}"><span>${d[0]}</span></button>`).join('')}</div></div>`;
      const label = `<div class="gap" style="margin-top:14px"><div class="field ${s.focus ? 'on' : ''}" role="textbox" aria-label="Label" data-do="focus"><small>Label</small><span class="wrap ${s.name ? '' : 'm q'}">${E(s.name) || (s.focus ? '' : 'Add a name, for example Work')}${s.focus ? '<i class="caret"></i>' : ''}</span></div></div>`;
      const extra = (t) => { /* a challenge's own settings stand right under it */
        const got = (text, act, button, warn) => `<div class="both" style="flex-wrap:wrap;gap:8px 12px"><span class="${warn ? 'err' : 'acc'}">${icon(warn ? 'warn' : 'check')}</span><span class="grow b" style="min-width:130px">${text}</span><button class="btn small ${warn ? 'main' : 'line'}" data-do="${act}">${button}</button></div>`, kinds = { steps: 'Steps', squats: 'Squats', jacks: 'Jumping jacks' };
        const inner = t === 'activity' ? `${P.seg('Kind', Object.entries(kinds), s.kind, 'kind', 'wrap-big')}${step('How many', `${kinds[s.kind]}: ${s.count}${s.own ? '' : '<br><span class="m q">set by difficulty</span>'}`, 'count')}` : t === 'text' ? `${P.seg('What to scan', [['word', 'Find a word'], ['label', 'My own label']], s.source, 'source', 'wrap-big')}${s.source === 'label' ? (s.label ? got(`“${s.label}”`, 'scantext', 'Scan another') : got('No label scanned yet', 'scantext', 'Scan a label', true)) : ''}<p class="m q">Reads Latin letters and numbers only.</p>` : t === 'code' ? (s.code ? got(s.code, 'scancode', 'Scan another') : got('No code scanned yet', 'scancode', 'Scan a code', true)) : '';
        return inner ? `<div style="border:0;padding:0 0 16px;display:grid;gap:12px">${inner}</div>` : '';
      };
      const how = { single: 'Pick one challenge.', chain: 'All of these, in this order.', random: 'One of these, picked at random each morning.' }[s.mode];
      const chosen = s.types.map((t, i) => { const [name, ic, , up] = UA.TYPES[t]; return `<div class="row">${icon(ic, 28)}<span class="txt"><b>${s.mode === 'chain' ? `${i + 1}. ` : ''}${name}</b><small>${up ? 'Gets you up' : 'Can be done in bed'}</small></span>${s.mode !== 'single' && s.types.length > 1 ? `<button class="tap" data-do="drop:${t}" aria-label="Remove ${name}">${icon('close')}</button>` : `<button class="tap" data-do="choose" aria-label="Change ${name}">${icon('next')}</button>`}</div>${extra(t)}`; }).join('');
      const challenge = `<section class="gap sec"><h2 class="t24 b">Challenge</h2>${P.seg('How many', [['single', 'Single'], ['chain', 'Chain'], ['random', 'Random']], s.mode, 'mode', 'wrap-big')}<p class="m q" style="margin:10px 0 4px">${how}</p>
        <div class="rows">${chosen}${s.mode !== 'single' ? `<button class="row" data-do="choose">${icon('plus', 28)}<span class="txt"><b>Add a challenge</b></span></button>` : ''}</div>
        ${s.noCamera ? `<div class="row" style="margin:6px 0;padding:12px 16px;border-radius:18px;box-shadow:inset 0 0 0 2px var(--error)"><span class="err">${icon('warn', 28)}</span><span class="txt">Color Hunt needs the camera.<button class="btn small line" style="margin-top:8px" data-do="allow">Allow camera</button></span></div>` : ''}
        <h3 class="t16 b" style="margin:16px 0 10px">Difficulty</h3>${P.seg('Difficulty', Object.entries(LEVEL), s.level, 'level', 'wrap-big')}
        <p class="m q" style="margin-top:10px">${s.types.map((t) => `${UA.TYPES[t][0]}: ${explain(t, s.level)}`).join('<br>')}</p></section>`;
      const more = `<section class="gap sec rows" style="padding-bottom:20px">
        ${opens('snooze', s, 'snooze', 'Snooze', s.snooze ? `Up to ${s.snooze} ${s.snooze === 1 ? 'time' : 'times'}, ${s.steps} min` : 'Off', () => `${step('Snooze', s.snooze ? `Up to ${s.snooze} ${s.snooze === 1 ? 'time' : 'times'}` : 'Off', 'snoozes')}${s.snooze ? P.seg('Snooze length', [['10 → 7 → 5', '10→7→5'], ['5', '5'], ['10', '10'], ['15', '15']], s.steps, 'steps') + toggle(s.solve, 'Solve a challenge before snoozing', 'solve') : ''}`)}
        ${opens('sound', s, 'sound', 'Sound and vibration', `Full volume after ${s.ramp} s, ${s.vib.toLowerCase()} vibration`, () => `${step('Reach full volume', `Full volume after ${s.ramp}&nbsp;s`, 'ramp')}${P.seg('Vibration', ['None', 'Gentle', 'Standard', 'Heartbeat', 'Intense'].map((v) => [v, v]), s.vib, 'vib', 'wrap-big two')}`)}
        ${opens('pre', s, 'sun', 'Gentle wake', s.pre === '0' ? 'Off' : `${s.pre} min before${s.sun ? ', with sunrise' : ''}`, () => `${P.seg('Gentle wake', [['0', 'Off'], ['5', '5'], ['10', '10'], ['15', '15'], ['30', '30']], s.pre, 'pre')}${s.pre === '0' ? '' : toggle(s.sun, 'Sunrise screen before the alarm', 'sun')}`)}
        ${opens('check', s, 'ask', 'Wake-up check', s.check ? `Asks “Are you up?” ${s.later} min later` : 'Off', () => `${toggle(s.check, 'Ask “Are you up?” afterwards', 'check')}${s.check ? P.seg('Minutes later', [['3', '3 min'], ['5', '5 min'], ['10', '10'], ['15', '15']], s.later, 'later') : ''}`)}
        ${opens('instead', s, 'swap', 'Replacement challenge', `${UA.TYPES[s.instead][0]}, if one can’t run`, () => `${P.seg('Replacement challenge', [['math', 'Math'], ['memory', 'Memory'], ['phrase', 'Type']], s.instead, 'instead', 'wrap-big')}<p class="m q">Used when the camera doesn’t work, it’s too dark or you can’t move.</p>`)}</section>`;
      const save = s.picking ? `<div class="foot" style="flex-direction:column">${P.keys('num')}<button class="btn tall main" data-do="set">Set time</button></div>` : `${s.cannot ? `<p class="b err gap" role="status" style="display:flex;gap:8px;padding-top:10px">${icon('warn')}<span>${s.cannot}</span></p>` : ''}<div class="foot"><button class="btn tall ${s.cannot ? 'out' : 'main'} grow" data-do="save" ${s.cannot ? 'disabled' : ''}>Save</button></div>`;
      const over = s.leaving ? P.sheet('Save changes?', '<p>You changed this alarm and haven’t saved it.</p>', [['Save', 'save', 'main'], ['Discard', 'discard', 'line'], ['Keep editing', 'stay', 'line']], 'stay') : s.choosing ? P.sheet('Choose a challenge', UA.pickList(s), [], 'stay', true) : '';
      if (o.wide) return `${P.status(o, '23:18')}<div class="cols"><div style="width:390px;flex:none">${top}${time}${live}<div style="flex:1"></div>${s.picking ? '' : save}</div><div class="body grow" style="padding-top:4px">${s.picking ? save : week + label + challenge + more}</div></div>${P.bar()}${over}`;
      if (s.focus) return `${P.status(o, '23:18')}${top}<div class="body">${label}${week}${live}</div>${save}${UA.keyboard(o)}`;
      return `${P.status(o, '23:18')}${top}<div class="body">${time}${live}${week}${label}${challenge}${more}</div>${save}${P.bar()}${over}`;
    },
    scene: (s, o) => ({ pose: 'stand', awake: true, digits: UA.time(s.t, o).digits }),
    act: {
      day: (v, i) => { const d = v.s.days, k = +i; v.s.days = d.includes(k) ? d.filter((x) => x !== k) : [...d, k].sort(); }, mode: (v, m) => { v.s.mode = m; if (m === 'single') v.s.types = v.s.types.slice(0, 1); }, level: (v, l) => (v.s.level = l),
      drop: (v, t) => (v.s.types = v.s.types.filter((x) => x !== t)), open: (v, k) => (v.s.open = v.s.open === k ? '' : k), steps: (v, x) => (v.s.steps = x), solve: (v) => (v.s.solve = !v.s.solve), snoozes: (v, d) => (v.s.snooze = Math.max(0, Math.min(5, v.s.snooze + +d))),
      ramp: (v, d) => (v.s.ramp = Math.max(0, Math.min(120, v.s.ramp + 10 * d))), vib: (v, x) => (v.s.vib = x), pre: (v, x) => (v.s.pre = x), sun: (v) => (v.s.sun = !v.s.sun), check: (v) => (v.s.check = !v.s.check), later: (v, x) => (v.s.later = x), instead: (v, x) => (v.s.instead = x),
      pick: (v, k) => { v.s.picking = k; v.s.typed = ''; }, set: (v) => (v.s.picking = ''), focus: () => {}, kind: (v, k) => { v.s.kind = k; v.s.count = k === 'steps' ? 60 : 15; v.s.own = false; }, count: (v, d) => { const st = v.s.kind === 'steps'; v.s.count = Math.max(st ? 30 : 5, Math.min(st ? 500 : 50, v.s.count + d * (st ? 10 : 5))); v.s.own = true; }, source: (v, x) => (v.s.source = x), unskip: (v) => (v.s.skip = false),
      scantext: (v) => v.go('register', { kind: 'text' }), scancode: (v) => v.go('register', { kind: 'code' }), choose: (v) => (v.s.choosing = true), stay: (v) => { v.s.choosing = v.s.leaving = false; }, take: (v, t) => { const s = v.s; s.types = s.mode === 'single' ? [t] : s.types.includes(t) ? s.types : [...s.types, t]; s.choosing = false; }, back: (v) => (v.s.leaving = true), discard: (v) => v.go('list', {}), delete: (v) => v.go('list', { snack: ['trash', 'Alarm 06:30 deleted', 'Undo'] }), save: (v) => { if (!v.s.cannot) v.go('list', { snack: ['check', 'Saved and switched on. Rings tomorrow at 06:30, in 7 h 12 min'] }); },
      half: (v) => { const [h, m] = v.s.t.split(':'); v.s.t = String((+h + 12) % 24).padStart(2, '0') + ':' + m; },
      num: (v, k) => {
        const s = v.s, [h, m] = s.t.split(':'); if (k === '⌫') { s.typed = ''; s.picking = 'h'; return; }
        const max = s.picking === 'h' ? 23 : 59, now = (s.typed + k).slice(-2), ok = +now <= max ? now : k, two = ok.length === 2 || +k > (s.picking === 'h' ? 2 : 5);
        s.t = s.picking === 'h' ? ok.padStart(2, '0') + ':' + m : h + ':' + ok.padStart(2, '0'); s.typed = ok; if (two) { s.typed = ''; if (s.picking === 'h') s.picking = 'm'; }
      },
    },
  };
  UA.keyboard = (o) => { const h = o.h < 700 ? 290 : 340, k = (t, f = 1, c = '') => `<span data-do="type:${t === ':' ? '' : t || ' '}" style="flex:${f};display:grid;place-items:center;border-radius:6px;background:${c || (o.light ? '#fbfcfd' : '#43474c')};font:400 20px Roboto,sans-serif">${t}</span>`; return `<div aria-hidden="true" style="flex:none;height:${h}px;background:${o.light ? '#dfe3e8' : '#26292d'};color:${o.light ? '#1b1d20' : '#e9ebee'};padding:46px 5px 44px;display:flex;flex-direction:column;gap:9px;letter-spacing:0">${['qwertyuiop', 'asdfghjkl', '⇧zxcvbnm⌫', ''].map((r, i) => `<div style="flex:1;display:flex;gap:5px;${i === 1 ? 'padding:0 18px' : ''}">${i < 3 ? [...r].map((c) => k(c, /[⇧⌫]/.test(c) ? 1.5 : 1)).join('') : k('?123', 1.5) + k(',') + k('', 5) + k('.') + k('⏎', 1.5)}</div>`).join('')}</div>`; };

  /* ---------- ringing: Color Hunt ---------- */
  const PIC = { w: 900, h: 900 };
  let pixels = {};
  const load = (name) => { if (pixels[name]) return; pixels[name] = { ready: false }; const im = new Image(); im.onload = () => { const c = document.createElement('canvas'); c.width = PIC.w; c.height = PIC.h; const x = c.getContext('2d', { willReadFrequently: true }); x.drawImage(im, 0, 0); pixels[name] = { ready: true, x }; }; im.src = CAMERA[name]; };
  const median = (name, x, y, side) => { const p = pixels[name]; if (!p || !p.ready) return null; const d = p.x.getImageData(Math.round(x - side / 2), Math.round(y - side / 2), Math.max(1, Math.round(side)), Math.max(1, Math.round(side))).data, m = [0, 1, 2].map((k) => { const a = []; for (let i = k; i < d.length; i += 16) a.push(d[i]); return a.sort((p1, p2) => p1 - p2)[a.length >> 1]; }); return '#' + m.map((v) => v.toString(16).padStart(2, '0')).join(''); };
  const pictureSize = (s, o) => (o.wide ? [420, o.h - 24 - 24 - 16] : o.big ? [o.w - 32, 220] : [o.w - 32, 0]);
  UA.aim = (w, h, wide) => Math.round(Math.max(w * (wide ? 0.075 : 0.1), h * (wide ? 0.1 : 0.075)) * 10) / 10;
  UA.screens.hunt = {
    moment: 'ring',
    state: (o) => ({ now: '06:31', label: o.font > 1.3 ? LONG : 'Work', target: o.font > 1.3 ? 'Chocolate brown' : 'Tomato red', need: 85, best: 0, live: 0, seen: '#a8a8a8', px: 650, py: 280, zoom: 0.75, hold: 0, done: false, torch: false, dark: false, say: ['hint', 'Point the square at something in this color'], picH: 400, minute: 0 }),
    draw: (s, o) => {
      const [pw, ph] = pictureSize(s, o), h = ph || s.picH, aim = UA.aim(pw, h, o.wide), c = LOOK[o.set].hunt, vars = Object.entries(c).map(([k, v]) => `--${k}:${v}`).join(';');
      const strip = P.scene(o.wide ? 150 : 172, o.wide ? 72 : 84, 410, o.wide ? 180 : 182, 'align-self:center;margin:-6px -10px 0 0');
      const head = o.big ? P.bigHead(s, o) : o.wide ? `<div class="head" style="align-items:center"><p class="t36 b">${P.time(s.now, o)}</p>${strip}<h1 class="t20 b name wrap grow">${E(s.label)}</h1></div>` : `<div class="head" style="align-items:center;padding-right:16px;height:88px"><div><p class="t36 b">${P.time(s.now, o)}</p><h1 class="t20 b wrap">${E(s.label)}</h1></div>${strip}</div>${P.under(s)}`;
      const title = `<div style="display:flex;align-items:baseline;justify-content:space-between;gap:4px 12px;flex-wrap:wrap"><h2 class="t24 b">Find: ${E(s.target)}</h2>${o.big ? '' : `<span class="m q">${PALETTE[s.target]}</span>`}</div>`;
      const pair = `<div class="pair" style="height:${o.big ? 44 : o.wide ? 46 : 62}px" role="img" aria-label="Left the color to find, ${s.target}. Right what the camera sees, ${s.dark ? 'too dark' : nearest(s.seen)}"><i style="background:${PALETTE[s.target]}"></i><i style="background:${s.seen}"></i></div>`;
      const scale = `<div><div style="display:flex;justify-content:space-between;align-items:baseline;gap:0 10px;flex-wrap:wrap;margin-bottom:9px"><p class="t24 b" aria-live="polite">${s.dark ? 'Too dark' : `Match ${s.live} %`}</p><p class="t16">need ${s.need} %${s.best ? `, best ${s.best} %` : ''}</p></div><div class="scale" role="img" aria-label="Match ${s.live} percent, needed ${s.need}, best ${s.best}"><i class="now" style="width:${s.live}%"></i><i class="need" style="left:${s.need}%"></i>${s.best && s.best > s.live + 3 ? `<i class="best" style="left:${s.best}%"></i>` : ''}</div></div>`;
      const say = `<div style="min-height:${o.big ? 0 : 40}px;display:flex;align-items:center">${P.say(s.say[0], s.say[1], 't16').replace('class="say', 'style="margin:0;padding-left:0" class="say').replace(s.say[0] === 'hint' ? '@' : 'padding-left:0', s.say[0] === 'hint' ? '@' : 'padding-left:14px')}</div>`;
      const iw = PIC.w * s.zoom, pic = `<div class="picture" data-pic="1" style="${ph ? `height:${ph}px;flex:none` : 'flex:1 1 0'}" role="img" aria-label="Camera picture"><img src="${CAMERA.mug}" alt="" style="width:${iw}px;left:${pw / 2 - s.px * s.zoom}px;top:${h / 2 - s.py * s.zoom}px;${s.dark ? 'filter:brightness(.12)' : ''}${s.torch ? 'filter:brightness(1.15)' : ''}">
        <div class="aim" style="--aim:${aim}px"><svg viewBox="0 0 100 100">${s.hold ? `<circle cx="50" cy="50" r="48" stroke="#000" stroke-width="13" pathLength="100" stroke-dasharray="${s.hold} 100"/><circle cx="50" cy="50" r="48" stroke="#fff" stroke-width="7" pathLength="100" stroke-dasharray="${s.hold} 100"/>` : ''}</svg></div>
        <div style="position:absolute;left:12px;right:12px;bottom:12px;display:flex;gap:10px"><button class="btn plate grow" data-do="lock" ${s.dark ? 'disabled style="opacity:.55"' : ''}>${s.done ? 'Found' : 'Lock in'}</button><button class="tap" style="width:56px;height:56px;border-radius:20px;${s.torch ? 'background:#f4f4f4;color:#121212;box-shadow:0 0 0 2px #121212,0 0 0 4px #f4f4f4' : 'background:#121212;color:#f4f4f4;box-shadow:0 0 0 2px #f4f4f4'}" role="switch" aria-checked="${s.torch}" aria-label="Flashlight" data-do="torch">${icon('torch', 28)}</button></div></div>`;
      const offer = s.offer ? `<button class="btn small line" data-do="instead" style="width:100%">Do ${s.offer} instead</button>` : '';
      if (o.wide) return `${P.status(o, s.now).replace('height:32', 'height:24')}<div class="cols"><div class="hunt" style="${vars};width:452px;flex:none;padding:12px 16px 8px">${pic}</div><div class="grow"><div style="flex:none">${head}</div><div class="hunt body" style="${vars};padding:10px 16px;display:flex;flex-direction:column;gap:8px">${title}${pair}${scale}${say}${offer}</div><div class="hunt" style="${vars}">${P.exits(s, o)}</div></div></div><div class="hunt" style="${vars}">${P.bar()}</div>`;
      if (o.big) return `${P.status(o, s.now)}${head}<div class="hunt body" style="${vars};padding:10px 16px;margin-top:6px"><div style="display:grid;gap:10px">${P.under(s)}${title}${say}${pair}${pic}${scale}${offer}${P.about(s)}</div></div><div class="hunt" style="${vars}">${P.exits(s, o)}${P.bar()}</div>`;
      return `${P.status(o, s.now)}${head}<div class="hunt" style="${vars};flex:1;min-height:0;margin-top:4px;display:flex;flex-direction:column"><div style="flex:1;min-height:0;display:flex;flex-direction:column;gap:8px;padding:14px 16px 4px">${title}${pair}${scale}${say}${pic}${offer}</div>${P.exits(s, o)}${P.bar()}</div>`;
    },
    scene: (s, o) => ({ pose: 'ring', digits: UA.time(s.now, o).digits, progress: P.whole(s, s.done ? 1 : Math.min(0.99, s.best / s.need)), hop: 0.5, wrong: s.misses || 0, beat: 0 }),
    after: (v) => { load('mug'); const p = v.root.querySelector('[data-pic]'); if (p && p.clientHeight && !v.o.wide && !v.o.big && Math.abs(p.clientHeight - v.s.picH) > 1) { v.s.picH = p.clientHeight; v.draw(); } },
    start: (v) => {
      let last = null, still = 0;
      const look = () => {
        const s = v.s; if (s.done) return; v.later(100, look);
        const [pw, ph] = pictureSize(s, v.o), side = UA.aim(pw, ph || s.picH, v.o.wide) / s.zoom, c = median('mug', s.px, s.py, side); if (!c) return;
        const live = window.match(c, PALETTE[s.target]), steady = last && window.match(c, last) >= 96; last = c; still = steady && v.moved ? still + 100 : 0;
        const hold = live >= s.need || still > 300 ? Math.min(100, still / 15) : 0;
        if (live !== s.live || c !== s.seen || hold !== s.hold) v.set({ seen: c, live, hold, say: hold && live >= s.need ? ['hint', 'Hold still'] : s.say });
        if (hold >= 100 && live >= s.need) UA.screens.hunt.act.lock(v); else if (still >= 1500 && v.moved) { v.moved = false; UA.screens.hunt.act.lock(v); }
      }; look();
    },
    down: (v, e) => { if (e.target.closest('[data-pic]') && !e.target.closest('button')) v.drag = [e.clientX, e.clientY]; },
    move: (v, e) => { if (!v.drag || !e.buttons) { v.drag = null; return; } const s = v.s, k = s.zoom * (v.root.getBoundingClientRect().width / v.o.w); const [pw, ph] = pictureSize(s, v.o), keep = (x, size) => Math.max(size / 2 / s.zoom, Math.min(PIC.w - size / 2 / s.zoom, x)); s.px = keep(s.px - (e.clientX - v.drag[0]) / k, pw); s.py = keep(s.py - (e.clientY - v.drag[1]) / k, ph || s.picH); v.drag = [e.clientX, e.clientY]; v.moved = true; v.draw(); },
    act: {
      torch: (v) => (v.s.torch = !v.s.torch),
      lock: (v) => {
        const s = v.s; if (s.done) return; const name = nearest(s.seen); s.best = Math.max(s.best, s.live);
        if (s.live >= s.need) Object.assign(s, { done: true, hold: 100, say: ['right', `Found it: ${s.live} %`] }); else Object.assign(s, { misses: (s.misses || 0) + 1, say: ['wrong', `${s.live} %, looks like ${name.toLowerCase()}. Try something closer.`] });
        v.draw();
      },
    },
  };

  /* ---------- ringing: Activity ---------- */
  const KIND = { squats: ['Do {n} squats, phone in hand', 'squats'], steps: ['Walk {n} steps', 'steps'], jacks: ['Do {n} jumping jacks, phone in a pocket', 'jumping jacks'], shake: ['Shake the phone hard', 'shakes'] };
  UA.screens.activity = {
    moment: 'ring',
    state: (o) => ({ now: '06:31', label: o.font > 1.3 ? LONG : 'Work', kind: 'squats', total: 15, n: 0, say: null, quiet: false, moving: true, beat: 0, misses: 0 }),
    draw: (s, o) => {
      const left = s.total - s.n, q = s.n / s.total, three = String(left).length > 2, size = o.wide ? 120 : o.big ? 104 : three ? 164 : 200, under = three && !o.wide && !o.big;
      const title = `<h2 class="${o.big || o.wide ? 't20' : 't24'} b task">${KIND[s.kind][0].replace('{n}', s.total)}</h2>`;
      const count = left ? `<p class="b" style="font-size:${size}px;line-height:.86;letter-spacing:-.05em;text-align:center;white-space:nowrap" aria-live="polite" aria-label="${left} to go">${left}<span class="t36" style="letter-spacing:-.02em;${under ? 'display:block;margin-top:6px' : 'margin-left:.3em'}">to go</span></p>` : `<p class="b" style="font-size:${Math.min(84, size * 0.6)}px;line-height:${size * 0.86}px;letter-spacing:-.05em;text-align:center;white-space:nowrap">All done</p>`;
      const track = `<div class="track" role="progressbar" aria-label="${s.n} of ${s.total}" aria-valuenow="${s.n}" aria-valuemax="${s.total}">${[0, 1, 2, 3].map((i) => `<i style="--p:${Math.max(0, Math.min(1, q * 4 - i)) * 100}%"></i>`).join('')}</div>`;
      const note = s.say ? P.say(s.say[0], s.say[1]) : s.quiet ? P.say('quiet', 'Quieter while you work') : '';
      const offer = s.offer ? `<button class="btn line" data-do="instead" style="margin:0 auto">Do ${s.offer} instead</button>` : '';
      const force = s.kind === 'shake' ? `<div style="display:flex;align-items:center;gap:14px" aria-label="How hard you shake"><span class="t16 b">How hard</span><div class="scale grow"><i class="now" style="width:${s.force || 0}%"></i><i class="need" style="left:60%"></i></div></div>` : '';
      const mid = `<div style="flex:none;padding:0 ${o.big ? 16 : 28}px;display:grid;gap:${o.big || o.wide ? 12 : 18}px">${o.big || o.wide ? title : ''}${count}${track}${force}<div style="min-height:40px">${note}</div>${offer}</div>`;
      if (o.wide) return `${P.status(o, s.now)}<div class="cols"><div style="width:400px;flex:none">${P.head(s, o)}${P.under(s)}${P.stage(400, 262, 380)}</div><div class="grow"><div class="body" style="display:grid;align-content:center">${mid}</div>${P.exits(s, o)}</div></div>${P.bar()}`;
      if (o.big) return `${P.status(o, s.now)}${P.bigHead(s, o)}<div class="body">${P.under(s)}${mid}${P.about(s)}</div>${P.exits(s, o)}${P.bar()}`;
      return `${P.status(o, s.now)}${P.head(s, o)}${P.under(s)}<div style="flex:none;padding-top:16px;position:relative;z-index:2">${title}</div>${P.stage(o.w, 262 - (s.chain ? 46 : 0) - (s.note ? 62 : 0) - (s.kind === 'shake' ? 24 : 0) - (s.offer ? 74 : 0), 372, true)}<div style="height:10px;flex:none"></div>${mid}<div style="height:12px"></div>${P.exits(s, o)}${P.bar()}`;
    },
    scene: (s, o) => ({ pose: 'ring', partial: s.total > 8, progress: P.whole(s, s.n / s.total), digits: UA.time(s.now, o).digits, beat: s.beat, wrong: s.misses }),
    down: (v, e) => { if (e.target.closest('.exits') || e.target.closest('button')) return; const s = v.s; if (s.n >= s.total) return; s.n += s.kind === 'steps' ? 5 : 1; s.beat++; s.quiet = true; s.say = s.n >= s.total ? ['right', 'Done'] : null; v.draw(); },
  };
})();
