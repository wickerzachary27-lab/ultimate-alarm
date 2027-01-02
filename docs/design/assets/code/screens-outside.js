/* What Android shows of the app: notifications, widget, quick settings tile, launcher icon, start screen.
   Android draws the shade and the tile itself, so here it's only a plain stand-in with the phone's own font. */
(function () {
  const UA = window.UA, P = UA.parts;
  /* The launcher icon on Android's 108 × 108 field: 07, and the zero is still asleep. The same for all three colour sets. */
  const MARK = { back: '#1d2227', lying: '#8a959b', up: '#f4efe6' };
  const line = (d, x, y, r, s, c, w = 30) => `<path d="${digitPath(d)}" transform="translate(${x} ${y}) rotate(${r}) scale(${s})" fill="none" stroke="${c}" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round"/>`;
  UA.launcher = (part, c = MARK) => (part === 'back' ? `<path d="M0 0h108v108H0z" fill="${c.back}"/>` : part === 'one' ? `<mask id="gap"><path d="M0 0h108v108H0z" fill="#fff"/>${line(7, 67, 53.5, 0, 0.37, '#000', 50)}</mask><g mask="url(#gap)">${line(0, 45, 63.5, 64, 0.29, c.up)}</g>${line(7, 67, 53.5, 0, 0.37, c.up)}` : line(0, 45, 63.5, 64, 0.29, c.lying) + line(7, 67, 53.5, 0, 0.37, c.back, 50) + line(7, 67, 53.5, 0, 0.37, c.up));
  const mark = (size, shape, c) => `<svg width="${size}" height="${size}" viewBox="18 18 72 72" style="display:block;border-radius:${shape}" role="img" aria-label="Ultimate Alarm">${UA.launcher('back', c)}${c ? UA.launcher('one', c) : UA.launcher('front')}</svg>`;
  /* In the status bar and on notifications there's one colour and 24 dp: the standing 7 alone with its bell stroke would be too thin, so it's both digits again. */
  const small = (size, c) => `<svg width="${size}" height="${size}" viewBox="25 26 56 56" style="display:block">${UA.launcher('one', { up: c })}</svg>`;
  const SYS = { light: { shade: '#dfe2e6', card: '#f8f9fb', ink: '#1a1c1f', quiet: '#4a4e54', act: '#0b4a75', wall: '#9aa7b0', tile: '#c9cdd3' }, dark: { shade: '#0e1013', card: '#1f2226', ink: '#eceef1', quiet: '#b6bbc2', act: '#a9cdec', wall: '#2a3238', tile: '#34383e' } };
  const sys = (o) => SYS[o.light ? 'light' : 'dark'], frame = (c, inner, bg) => `<div style="flex:1;min-height:0;overflow:auto;background:${bg || c.shade};color:${c.ink};font:400 16px/1.35 Roboto,sans-serif;letter-spacing:0;display:flex;flex-direction:column">${inner}</div>`;
  const status = (c, t, o) => `<div style="color:${c.ink};background:inherit">${P.status(o, t)}</div>`;
  const note = (c, title, text, when, act, loud) => `<article style="background:${c.card};border-radius:24px;padding:14px 16px;display:flex;gap:14px"><span style="flex:none;width:36px;height:36px;border-radius:50%;background:${MARK.back};display:grid;place-items:center">${small(26, MARK.up)}</span><div style="flex:1;min-width:0"><p style="font-size:12px;color:${c.quiet};display:flex;justify-content:space-between;gap:8px"><span>Ultimate Alarm${loud ? `, ${loud}` : ''}</span><span>${when}</span></p><h3 style="font-weight:500;font-size:16px">${title}</h3><p style="font-size:14px;color:${c.quiet}">${text}</p>${act ? `<button style="min-height:48px;margin:2px 0 -10px;color:${c.act};font-weight:500;font-size:14px">${act}</button>` : ''}</div></article>`;

  UA.screens.shade = {
    state: {},
    draw: (s, o) => {
      const c = sys(o), t = (x) => P.say_time(x, o);
      const all = [[`Alarm ${t('06:30')} · Work`, 'Tap to open the challenge', 'now', '', 'ringing'], ['Are you up?', `Tap within 52 seconds or Work rings again.`, 'now', 'I’m up'], [`Work is snoozed`, `Rings again at ${t('06:41')}`, '1 min', ''], ['Gentle wake-up', `Work rings at ${t('06:30')}`, '3 min', 'Stop the soft sound'], ['Time to wind down', `Asleep by ${t('22:30')} gives you 8 h before your ${t('06:30')} alarm.`, '22:15', ''], [`Missed alarm ${t('07:15')} · Class`, 'The phone was switched off. Tap for details.', '9:02', '']];
      return frame(c, `${status(c, '06:31', o)}<div style="padding:10px 12px 20px;display:grid;gap:6px">${all.map((a) => note(c, ...a)).join('')}</div>`);
    },
    scene: () => ({}), act: {},
  };
  UA.screens.popup = {
    state: {},
    draw: (s, o) => {
      const c = SYS.light, bars = Array.from({ length: 9 }, (_, i) => `<i style="display:block;height:14px;border-radius:7px;background:#c3c8ce;width:${[92, 84, 96, 70, 0, 90, 95, 80, 55][i]}%"></i>`).join('');
      return frame(c, `${status(c, '06:30', o)}<div style="position:absolute;left:8px;right:8px;top:38px;border-radius:28px;box-shadow:0 8px 28px rgb(0 0 0/.35)">${note(c, `Alarm ${P.say_time('06:30', o)} · Work`, 'Tap to open the challenge', 'now', '', 'ringing').replace('border-radius:24px', 'border-radius:28px')}</div><div style="padding:150px 24px;display:grid;gap:16px"><i style="display:block;height:200px;border-radius:18px;background:#c3c8ce"></i>${bars}</div>`, '#eef0f3');
    },
    scene: () => ({}), act: {},
  };

  /* ---------- widget: the colours of the set, the phone's own font, no 3D ---------- */
  UA.screens.widget = {
    state: { none: false },
    draw: (s, o) => {
      const big = o.big, z = (n) => UA.sp(n, o.font), wall = sys(o).wall, k = LOOK[o.set][o.light ? 'light' : 'dark'], x = UA.time('06:30', o), font = 'font-family:Roboto,sans-serif;letter-spacing:0';
      const box = (w, h, inner, name) => `<div><div style="width:${w}px;height:${h}px;border-radius:28px;background:${k.ground};color:${k.ink};overflow:hidden;position:relative;${font}" role="button">${inner}</div><p style="font:500 14px/1.3 Roboto,sans-serif;letter-spacing:0;text-align:center;margin-top:8px;color:${o.light ? '#10161a' : '#eceef1'}">${name}</p></div>`;
      const time = (size) => `<b style="font-size:${size}px;line-height:1;font-weight:700;letter-spacing:-.03em">${x.text}</b>${x.half ? `<small style="font-size:16px;font-weight:500;margin-left:5px">${x.half}</small>` : ''}`, bell = `<span style="color:${k.accent}">${icon('bell', 22)}</span>`;
      const body = (day, name, size, most = 99) => s.none ? `<div style="height:100%;display:flex;gap:10px;align-items:center;padding:0 18px">${bell}<span style="font-size:${Math.min(28, z(18))}px;font-weight:500">No alarm</span></div>` : `<div style="height:100%;display:flex;flex-direction:column;justify-content:center;padding:0 18px">${`<p style="white-space:nowrap">${time(size)}</p>`}<p style="display:flex;gap:6px;align-items:center;font-size:${Math.min(most, z(16))}px;line-height:1.1;font-weight:500;margin-top:6px;white-space:nowrap">${big ? '' : bell}<span style="overflow:hidden;text-overflow:ellipsis">${day}${name ? ` · ${name}` : ''}</span></p></div>`;
      const wide = s.none ? `<div style="height:100%;display:grid;align-content:center;padding:0 24px;gap:12px"><p style="display:flex;gap:10px;align-items:center;font-size:24px;font-weight:700">${bell}No alarm set</p><p style="font-size:16px">Tap to set one</p></div>` : `<div style="height:100%;display:flex;align-items:center;gap:6px;padding:0 0 0 20px"><div style="flex:none;min-width:150px">${body('Tomorrow', 'Work', 50).replace('padding:0 18px', 'padding:0')}</div>${big ? '' : `<div style="flex:1;min-width:0">${P.scene(150, 120, 450, 190, 'margin-left:-4px')}</div>`}</div>`;
      const snooze = `<div style="height:100%;display:flex;flex-direction:column;justify-content:center;padding:0 18px"><p style="white-space:nowrap"><b style="font-size:40px;line-height:1">${UA.time('06:41', o).text}</b></p><p style="display:flex;gap:6px;align-items:center;font-size:${z(16)}px;line-height:1.1;font-weight:500;margin-top:6px">${big ? '' : `<span style="color:${k.accent}">${icon('snooze', 22)}</span>`}Snoozed</p></div>`;
      return `<div style="flex:1;background:${wall};display:flex;flex-direction:column;align-items:center">${`<div style="align-self:stretch;color:${o.light ? '#10161a' : '#eceef1'}">${P.status(o, '23:18')}</div>`}<div style="display:grid;gap:34px;justify-items:center;margin-top:50px">${box(330, 150, wide, '4 × 2')}<div style="display:flex;gap:20px">${box(155, 110, body('Tomorrow', '', 40, 26), '2 × 1')}${s.none ? '' : box(155, 110, snooze, 'while snoozed')}</div></div></div>`;
    },
    scene: (s, o) => ({ pose: 'sleep', digits: UA.time('06:30', o).digits }), act: {},
  };

  /* ---------- quick settings tile ---------- */
  UA.screens.tile = {
    state: {},
    draw: (s, o) => {
      const c = SYS.dark, tile = (on, a, b) => `<div style="height:76px;border-radius:28px;display:flex;gap:14px;align-items:center;padding:0 18px;background:${on ? '#d5e3ee' : c.tile};color:${on ? '#0d2230' : c.ink}"><span style="flex:none">${icon('bell', 24)}</span><span style="min-width:0"><b style="display:block;font-weight:500;font-size:15px;line-height:1.25">${a}</b><span style="font-size:14px;line-height:1.25;display:block">${b}</span></span></div>`;
      const other = (w) => `<div style="height:76px;border-radius:28px;background:${c.card};display:flex;align-items:center;gap:14px;padding:0 20px"><i style="width:24px;height:24px;border-radius:50%;background:#555b62"></i><i style="width:${w}px;height:12px;border-radius:6px;background:#555b62"></i></div>`;
      return frame(c, `${status(c, '23:18', o)}<div style="padding:40px 14px;display:grid;grid-template-columns:1fr 1fr;gap:10px">${other(70)}${other(50)}${tile(1, 'Next alarm', `Tomorrow ${P.say_time('06:30', o)}`)}${other(64)}</div><div style="padding:10px 14px;display:grid;grid-template-columns:1fr 1fr;gap:10px">${tile(1, 'Snoozed', `Rings ${P.say_time('06:41', o)}`)}${tile(0, 'Next alarm', 'No alarm set')}</div>`);
    },
    scene: () => ({}), act: {},
  };

  /* ---------- launcher icon and start screen ---------- */
  UA.screens.launcher = {
    state: {},
    draw: () => {
      const cell = (inner, name) => `<div style="display:grid;gap:10px;justify-items:center;font:500 14px/1.3 Roboto,sans-serif;letter-spacing:0;text-align:center">${inner}${name}</div>`, tint = (back, up) => ({ back, up });
      return `<div style="flex:1;background:#b9c3c9;color:#0c1013;padding:60px 24px;display:flex;flex-direction:column;gap:44px;align-items:center">${cell(mark(216, '50%'), 'Circle')}<div style="display:flex;gap:30px">${cell(mark(104, '28px'), 'Rounded square')}${cell(mark(104, '50% 50% 20px 50%'), 'Drop')}</div><div style="display:flex;gap:26px">${cell(mark(76, '50%', tint('#dbe7ee', '#173142')), 'One colour,<br>light')}${cell(mark(76, '50%', tint('#22323c', '#c4dbe8')), 'One colour,<br>dark')}${cell(mark(48, '50%'), 'Real size')}${cell(`<span style="width:48px;height:48px;display:grid;place-items:center">${small(24, '#0c1013')}</span>`, 'Status bar')}</div></div>`;
    },
    scene: () => ({}), act: {},
  };
  UA.screens.start = {
    state: {},
    draw: (s, o) => { const bg = o.light ? '#e3e8e9' : '#14181b', ink = o.light ? '#1d2227' : '#f4efe6'; return `<div style="flex:1;background:${bg};color:${ink};display:flex;flex-direction:column">${P.status(o, '23:18')}<div style="flex:1;display:grid;place-items:center">${mark(168, '50%')}</div>${P.bar()}</div>`; },
    scene: () => ({}), act: {}, start: (v) => v.later(700, () => v.go('list', {})),
  };
})();
