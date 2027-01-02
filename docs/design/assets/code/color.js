/* What the app's own rules do with colours (R-303), so that the playable Color Hunt grades like the app. */
(function () {
  const lab = (hex) => {
    const [r, g, b] = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255).map((v) => (v <= 0.04045 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4));
    const f = (t) => (t > 216 / 24389 ? Math.cbrt(t) : ((24389 / 27) * t + 16) / 116);
    const x = f((0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047), y = f(0.2126 * r + 0.7152 * g + 0.0722 * b), z = f((0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883);
    return [116 * y - 16, 500 * (x - y), 200 * (y - z)];
  };
  const delta = (A, B) => { /* CIEDE2000 */
    const [L1, a1, b1] = lab(A), [L2, a2, b2] = lab(B), R = Math.PI / 180, C = (Math.hypot(a1, b1) + Math.hypot(a2, b2)) / 2;
    const G = 0.5 * (1 - Math.sqrt(C ** 7 / (C ** 7 + 25 ** 7))), p1 = a1 * (1 + G), p2 = a2 * (1 + G), C1 = Math.hypot(p1, b1), C2 = Math.hypot(p2, b2);
    const h = (b, a) => (Math.atan2(b, a) / R + 360) % 360, h1 = h(b1, p1), h2 = h(b2, p2), dL = L2 - L1, dC = C2 - C1;
    let dh = C1 * C2 ? h2 - h1 : 0; if (dh > 180) dh -= 360; if (dh < -180) dh += 360;
    const dH = 2 * Math.sqrt(C1 * C2) * Math.sin((dh / 2) * R), L = (L1 + L2) / 2, Cm = (C1 + C2) / 2;
    let H = h1 + h2; if (C1 * C2) { if (Math.abs(h1 - h2) > 180) H += H < 360 ? 360 : -360; H /= 2; }
    const T = 1 - 0.17 * Math.cos((H - 30) * R) + 0.24 * Math.cos(2 * H * R) + 0.32 * Math.cos((3 * H + 6) * R) - 0.2 * Math.cos((4 * H - 63) * R);
    const SL = 1 + (0.015 * (L - 50) ** 2) / Math.sqrt(20 + (L - 50) ** 2), SC = 1 + 0.045 * Cm, SH = 1 + 0.015 * Cm * T;
    const RT = -2 * Math.sqrt(Cm ** 7 / (Cm ** 7 + 25 ** 7)) * Math.sin(60 * Math.exp(-(((H - 275) / 25) ** 2)) * R);
    return Math.sqrt((dL / SL) ** 2 + (dC / SC) ** 2 + (dH / SH) ** 2 + RT * (dC / SC) * (dH / SH));
  };
  window.match = (a, b) => { const d = delta(a, b); return Math.floor(d <= 5 ? 100 - 2 * d : d < 40 ? 90 * ((40 - d) / 35) ** 1.2 : 0); };
  window.PALETTE = { 'Tomato red': '#D7322B', 'Banana yellow': '#F2D23C', 'Leaf green': '#3E8E41', 'Sky blue': '#4A90D9', Orange: '#F08A24', 'Snow white': '#F4F4F2', Charcoal: '#2E2E30', 'Lime green': '#8CC63F', 'Hot pink': '#E0338A', Turquoise: '#1FB5C4', 'Royal blue': '#2A46DA', 'Light grey': '#B8B8B6', 'Chocolate brown': '#4A2C20', 'Cardboard brown': '#B48A5C', Navy: '#22325C', 'Forest green': '#24553A', Brick: '#9C3D2E', Mustard: '#C9A227', Denim: '#4B6584', 'Wood brown': '#8A5A35', Pink: '#E58FB0', Purple: '#6A4C93', Teal: '#2A8C8C', Beige: '#D8C3A0', Olive: '#7A7A3A', Burgundy: '#6D2333', Lavender: '#B7A6D6', Mint: '#A8D8B9', 'Stone grey': '#8E8E8A', Terracotta: '#C46A4A', Peach: '#F4B48C' };
  window.nearest = (hex) => Object.entries(window.PALETTE).map(([n, h]) => [delta(hex, h), n]).sort((a, b) => a[0] - b[0])[0][1];
})();
