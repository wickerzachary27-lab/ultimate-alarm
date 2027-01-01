/* Every icon of the app: 24 × 24, drawn with one round line of 2.4. tools/icons.js writes each one to ../icons as an SVG file.
   A path that starts with "fill:" is filled instead of drawn. */
window.ICONS = {
  plus: ['M12 4.5v15M4.5 12h15'], minus: ['M5 12h14'], back: ['M19.5 12H5M11 5.5 4.5 12l6.5 6.5'], close: ['M5.5 5.5l13 13M18.5 5.5l-13 13'],
  check: ['M4.5 12.8l5 5L19.5 7'], cross: ['M6.5 6.5l11 11M17.5 6.5l-11 11'], open: ['M5.5 9l6.5 6.5L18.5 9'], next: ['M9 5.5l6.5 6.5L9 18.5'],
  arrow: ['M4.5 12h14M13 6l6 6-6 6'], erase: ['M9 5.5h10.5v13H9L3.5 12zM12 9.7l4.6 4.6M16.6 9.7L12 14.3'],
  trash: ['M4.5 7h15M9 7V4.5h6V7M6.5 7l1 12.5h9l1-12.5M10.4 11v5M13.6 11v5'], undo: ['M8.5 5L4 9.5 8.5 14M4.5 9.5H14a5 5 0 0 1 0 10h-3'],
  nap: ['M12 6a7.5 7.5 0 1 0 0 15 7.5 7.5 0 0 0 0-15z', 'M12 10v3.7l2.6 1.8M9.5 2.8h5'], stats: ['M5 20v-6M12 20V4.5M19 20v-10'],
  settings: ['M4 7h8.5M17.5 7H20M4 17h2.5M11.5 17H20', 'M15 4.8a2.2 2.2 0 1 0 0 4.4 2.2 2.2 0 0 0 0-4.4zM9 14.8a2.2 2.2 0 1 0 0 4.4 2.2 2.2 0 0 0 0-4.4z'],
  bell: ['M6 16.5V11a6 6 0 0 1 12 0v5.5l1.5 1.5h-15zM10 21h4'], snooze: ['M4.5 6h7l-7 8h7M14.5 12h5l-5 6.5h5'],
  sound: ['M4.5 9.5v5h3.5l4.5 4v-13L8 9.5zM16 9.2a4 4 0 0 1 0 5.6'], quiet: ['M4.5 9.5v5h3.5l4.5 4v-13L8 9.5zM16.5 12h3.5'],
  sun: ['M5.5 17a6.5 6.5 0 0 1 13 0M2.5 17h19M12 4v2.8M4.6 8.6l1.9 1.6M19.4 8.6l-1.9 1.6M7.5 20.5h9'], ask: ['M8.3 8.8a3.7 3.7 0 1 1 5.4 3.3c-1.1.6-1.7 1.3-1.7 2.7M12 19v.01'],
  swap: ['M4.5 8.5h14M14.5 4.5l4 4-4 4M19.5 15.5h-14M9.5 11.5l-4 4 4 4'], hint: ['M12 10.8v6M12 7v.01', 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z'],
  warn: ['M12 4.2L2.8 20h18.4zM12 10.2v4.3M12 17.2v.01'], torch: ['M7.5 3.5h9v4l-2.3 3v10h-4.4v-10l-2.3-3zM12 13.5v1.5'],
  camera: ['M4 8h3.5L9 5.5h6L16.5 8H20v11H4z', 'M12 10.2a3.2 3.2 0 1 0 0 6.4 3.2 3.2 0 0 0 0-6.4z'], lock: ['M6 11h12v9H6zM8.5 11V8a3.5 3.5 0 0 1 7 0v3'],
  math: ['M4 7.5h6M7 4.5v6M14 7.5h6M4.8 14.8l4.4 4.4M9.2 14.8l-4.4 4.4M14 15.5h6M14 19h6'], phrase: ['M3 6.5h18v11H3zM7 10.2v.01M10.4 10.2v.01M13.7 10.2v.01M17 10.2v.01M8 14h8'],
  memory: ['M4.5 4.5H10V10H4.5zM14 4.5h5.5V10H14zM4.5 14H10v5.5H4.5z', 'fill:M14 14h5.5v5.5H14z'], shake: ['M8.5 4.5h7v15h-7zM4.8 8.5v7M2 10.5v3M19.2 8.5v7M22 10.5v3'],
  code: ['M4 5v14M7.7 5v14M12 5v14M15 5v14M20 5v14'], hunt: ['M12 3.5c3.5 4.2 5.5 7 5.5 10a5.5 5.5 0 0 1-11 0c0-3 2-5.8 5.5-10z', 'M9.5 14a2.6 2.6 0 0 0 2.5 2.5'],
  text: ['M4 8V4.5h3.5M16.5 4.5H20V8M20 16v3.5h-3.5M7.5 19.5H4V16M8.5 9h7M12 9v6.5'], activity: ['M13.5 4.3v.01', 'M7 11.5l3-3 3.5 1 2 3h3M10.5 13.5l3-4M10.5 13.5l3.5 2.5v4.5M9.5 16.5L6 19.5'],
  hand: ['M9 12V5.5a1.5 1.5 0 0 1 3 0V11V4.5a1.5 1.5 0 0 1 3 0V11V6.5a1.5 1.5 0 0 1 3 0V15a6 6 0 0 1-6 6c-3 0-4.5-1.5-6-4l-2-3.5a1.5 1.5 0 0 1 2.5-1.5L9 14'],
  battery: ['M4 8h14v8H4zM21 11v2', 'fill:M6.5 10.5h6v3h-6z'], access: ['M12 4.2v.01M5 8.5c4.5 1.3 9.5 1.3 14 0M12 9.5v5M12 14.5l-3 5.5M12 14.5l3 5.5'],
  file: ['M6 3.5h8l4 4v13H6zM14 3.5v4h4'], play: ['fill:M8 5.5l10.5 6.5L8 18.5z'], drag: ['M5 9h14M5 15h14'],
};
window.icon = (name, size = 24, extra = '') => `<svg class="ic" width="${size}" height="${size}" viewBox="0 0 24 24" aria-hidden="true" ${extra}>${(window.ICONS[name] || []).map((p) => p.startsWith('fill:') ? `<path d="${p.slice(5)}" fill="currentColor" stroke="none"/>` : `<path d="${p}"/>`).join('')}</svg>`;
