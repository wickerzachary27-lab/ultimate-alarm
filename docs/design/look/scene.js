/* The 3D scene of "Get up": four digits that sleep, tumble and stand. One fragment shader draws all of it.
   It is plain GLSL ES 3.00, so it moves to Android's OpenGL ES 3.0 without a 3D library.
   Units are px of a 390 px wide phone, y points up, the floor is at 0. README.md explains the parts. */
(function () {
  const clamp = (x, a, b) => Math.min(b, Math.max(a, x));
  const rgb = (hex) => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255);
  const FLOOR = 314, WIDTH = 390, HEIGHT = 352;

  /* Each digit is a few lines that the shader thickens into one fat tube. Missing so far: 4, 5, 7, 8, 9. */
  const arc = (cx, cy, rx, ry, a, b) => {
    const n = Math.ceil(Math.abs(b - a) / 9);
    return Array.from({ length: n + 1 }, (_, i) => { const r = ((a + ((b - a) * i) / n) * Math.PI) / 180; return [cx + rx * Math.cos(r), cy + ry * Math.sin(r)]; });
  };
  const bezier = (a, b, c, d) => Array.from({ length: 17 }, (_, i) => {
    const t = i / 16, u = 1 - t;
    return [0, 1].map((k) => u * u * u * a[k] + 3 * u * u * t * b[k] + 3 * u * t * t * c[k] + t * t * t * d[k]);
  });
  const LINES = {
    0: [[...arc(0, 29, 20, 21, 0, 180), ...arc(0, -29, 20, 21, 180, 360), [20, 29]]],
    6: [arc(0, -22, 20, 28, 0, 360), bezier([-20, -22], [-21, 14], [-9, 38], [11, 50])],
    3: [arc(-1, 27, 19, 23, 150, -90), arc(-1, -23, 21, 27, 90, -150)],
    1: [[[-15, 31], [5, 50], [5, -50]]],
    2: [[...arc(0, 29, 20, 21, 165, 0), ...bezier([20, 29], [20, 4], [-19, -18], [-20, -50]), [20, -50]]],
  };
  const ORDER = ['0', '6', '3', '1', '2'];
  const path = (d) => LINES[d].map((l) => 'M' + l.map((p) => p[0].toFixed(1) + ' ' + (-p[1]).toFixed(1)).join('L')).join('');

  /* The texture the shader reads: for every point, how far it is from the digit's line. One digit is 64 × 104 texels. */
  const atlas = () => {
    const W = 64, H = 104, N = ORDER.length, data = new Float32Array(W * N * H);
    ORDER.forEach((g, c) => {
      for (let j = 0; j < H; j++) for (let i = 0; i < W; i++) {
        const x = ((i + 0.5) / W) * 96 - 48, y = ((j + 0.5) / H) * 156 - 78;
        let m = 1e9;
        for (const l of LINES[g]) for (let k = 0; k + 1 < l.length; k++) {
          const [ax, ay] = l[k], bx = l[k + 1][0] - ax, by = l[k + 1][1] - ay;
          const q = clamp(((x - ax) * bx + (y - ay) * by) / (bx * bx + by * by || 1), 0, 1);
          m = Math.min(m, (x - ax - bx * q) ** 2 + (y - ay - by * q) ** 2);
        }
        data[j * W * N + c * W + i] = Math.sqrt(m);
      }
    });
    return { w: W * N, h: H, data };
  };

  /* Where every digit wants to be, and the springs that take it there. The last two are the dots of the colon. */
  const spring = (o, target, k, d, dt) => {
    for (let n = 0; n < 4; n++) { const h = dt / 4; o.v += ((target - o.x) * k - o.v * d) * h; o.x += o.v * h; }
  };
  const crowd = () => {
    const X = [65, 143, 247, 325], D = Math.PI / 180, foot = (a) => 29 * Math.abs(Math.cos(a)) + 37.5;
    const SLEEP = [[88, 37, -90, 0], [182, 0, 38, 0], [301, 37, 90, -6], [306, 111, -97, 4]];
    const FIELDS = ['x', 'y', 'z', 'rz', 'ry', 'rx', 'sq'], body = [];
    const pose = (x, y, z, rz = 0, ry = 0, rx = 0, sq = 1) => ({ x, y, z, rz, ry, rx, sq });
    const want = (i, screen, solved, t) => {
      const up = solved >= 3 ? 4 : solved;
      if (i > 3) {
        const k = i - 4;
        if (screen === 'home') return pose(214 + k * 29, 13, 54 - k * 8);
        if (screen === 'up' || up === 4) return pose(195, 40 + k * 52, 0);
        return pose(195 + (k ? 9 : -9) * Math.sin(t * 2.3 + k), 13 + 92 * Math.abs(Math.sin(t * 3.1 + k * 1.3)), 30);
      }
      if (screen === 'home') {
        const s = SLEEP[i], breath = Math.sin(t * 1.05 + i * 1.3), a = (s[2] + 1.6 * breath) * D;
        return pose(s[0], (i === 1 ? foot(a) : s[1]) + breath * 0.8, s[3], a, (i % 2 ? -7 : 6) * D, (i === 3 ? 9 : -5) * D, 1 + breath * 0.018);
      }
      if (screen === 'up') {
        const w = Math.sin(t * 2.5 - i * 0.55), h = Math.max(0, w) ** 2;
        return pose(X[i], 66 + h * 17, 0, w * 3 * D, Math.sin(t * 0.8 + i) * 14 * D, 0, 1 + (h - 0.2) * 0.05);
      }
      if (i < up) return pose(X[i], 66, 0, 0, Math.sin(t * 0.8 + i) * 9 * D);
      const w = t * 5.6 + i * 1.9, a = ([-30, 36, -28, 26][i] + 24 * Math.sin(w * 0.5 + 0.7)) * D, hop = Math.abs(Math.sin(w));
      return pose([74, 146, 244, 308][i] + 5 * Math.sin(w * 0.5), foot(a) + hop * 30, i % 2 ? 26 : -24, a, 30 * Math.sin(w * 0.37 + i) * D, 14 * Math.sin(w * 0.5) * D, 0.94 + 0.09 * hop);
    };
    return (screen, solved, t, dt, still) => {
      for (let i = 0; i < 6; i++) {
        const w = want(i, screen, solved, still ? 0.4 : t);
        if (!body[i] || still) { body[i] = {}; for (const f of FIELDS) body[i][f] = { x: w[f], v: 0 }; continue; }
        const [k, d] = screen === 'home' ? [46, 9.5] : [210, 15], b = body[i];
        for (const f of FIELDS) spring(b[f], w[f], k, d, dt);
        const low = i < 4 ? foot(b.rz.x) * 0.93 : 13;
        if (b.y.x < low) { b.y.x = low; b.y.v = i < 4 ? Math.max(b.y.v, -0.3 * b.y.v) : Math.abs(b.y.v) * 0.4; }
      }
      return body.map((b) => Object.fromEntries(FIELDS.map((f) => [f, b[f].x])));
    };
  };

  const SHADER = `#version 300 es
precision highp float; precision highp int;
out vec4 outColor;
uniform vec2 uRes;                    /* size of the picture in pixels */
uniform sampler2D uAtlas;             /* distance to each digit's line */
uniform vec4 uP[4];                   /* digit: x, y, z, place in the atlas */
uniform vec3 uR[12];                  /* digit: the three rows of its inverse rotation */
uniform float uQ[4];                  /* digit: stretch along its height */
uniform vec3 uDot[2];                 /* dots of the colon: x, y, z */
uniform vec3 uGround, uShade, uDig, uDeep, uRim; uniform float uKey, uFloor; uniform vec2 uSway;
const float R = 16.8, DD = 860.;      /* thickness of a digit, distance of the camera */
float hash(vec2 p){ p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
vec3 local(int i, vec3 p){ vec3 q = p - uP[i].xyz; q = vec3(dot(uR[i*3], q), dot(uR[i*3+1], q), dot(uR[i*3+2], q)); q.y /= uQ[i]; return q; }
bool gNear;                           /* was the last distance a real one, or only a safe step? */
float digit(int i, vec3 p){
  float b = length(p - uP[i].xyz) - 78.; if (b > 60.) { gNear = false; return b; }
  vec3 q = local(i, p); float bx = length(max(abs(q) - vec3(37.5, 67.5, 17.5), 0.)); if (bx > 34.) { gNear = false; return bx; }
  gNear = true; vec2 c = clamp(q.xy, vec2(-46.5,-76.5), vec2(46.5,76.5));
  float d2 = textureLod(uAtlas, vec2((uP[i].w + (c.x + 48.)/96.)/${ORDER.length}., (c.y + 78.)/156.), 0.).r + length(q.xy - c);
  return length(vec2(d2, q.z)) - R;
}
int gI;
float map(vec3 p){
  float d = 1e5; gI = -1; bool real = true;
  for (int i = 0; i < 4; i++) { float k = digit(i, p); if (k < d) { d = k; gI = i; real = gNear; } }
  for (int i = 0; i < 2; i++) { float k = length(p - uDot[i]) - 13.; if (k < d) { d = k; gI = 4 + i; real = true; } }
  gNear = real; return d;
}
float shadow(vec3 p, vec3 l, float k){
  float r = 1., t = 4.;
  for (int i = 0; i < 26; i++) { float d = map(p + l*t); if (gNear) r = min(r, .5 + .5*k*d/t); if (r < .01) break; t += clamp(d, 3., 24.); if (t > 300.) break; }
  return smoothstep(0., 1., clamp(r, 0., 1.));
}
void main(){
  vec2 px = vec2(gl_FragCoord.x, uRes.y - gl_FragCoord.y) * 390. / uRes.x;
  vec3 ta = vec3(195., 66., 0.), ro = ta + vec3(uSway.x*150., 150. + uSway.y*46., DD);
  vec3 f = normalize(ta - ro), rt = normalize(cross(f, vec3(0.,1.,0.))), up = cross(rt, f);
  vec3 rd = normalize(rt*(px.x - 195.) + up*((uFloor - 66.) - px.y) + f*DD);
  vec3 L = normalize(vec3(-.42, .80, .46));
  float tf = rd.y < 0. ? -ro.y / rd.y : 1e5, t = DD - 190., hit = -1.;
  for (int i = 0; i < 64; i++) { float d = map(ro + rd*t); if (d < .12) { hit = t; break; } t += d*.92; if (t > min(tf, DD + 260.)) break; }
  vec3 c = vec3(0.); float al = 0.;   /* the screen paints the ground; this draws only digits and shadows */
  if (hit > 0.) {
    al = 1.; vec3 p = ro + rd*hit; map(p); int id = gI; vec2 e = vec2(.6, -.6);
    vec3 n = normalize(e.xyy*map(p + e.xyy) + e.yyx*map(p + e.yyx) + e.yxy*map(p + e.yxy) + e.xxx*map(p + e.xxx));
    float seam = 0.; if (id < 4) { vec3 q = local(id, p); seam = smoothstep(1.5, .4, abs(q.z)); }
    float sh = shadow(p + n*1.5, L, 7.), wrap = clamp(dot(n, L)*.62 + .38, 0., 1.), ndv = max(dot(n, -rd), 0.);
    float ao = clamp(.45 + map(p + n*14.)/14.*.55, 0., 1.) * mix(.62, 1., smoothstep(0., 40., p.y + n.y*18.));
    c = mix(uDeep, uDig, smoothstep(.02, .86, wrap * mix(.52, 1., sh))) * mix(.70, 1., ao);
    c += uGround * max(-n.y, 0.) * .30 * ao;                                   /* light thrown back by the ground */
    vec3 r = reflect(rd, n); float fr = pow(1. - ndv, 4.);
    float top = smoothstep(.40, .56, r.y) * smoothstep(.62, .46, abs(r.x + .12)) * smoothstep(-.35, .05, r.z);
    float strip = smoothstep(.66, .76, r.x) * smoothstep(.62, .30, abs(r.y - .10));
    c += vec3(1.,.965,.95) * (top*(.50 + .5*fr) + strip*.24) * uKey * mix(.45, 1., sh);  /* the two lamps */
    c += uRim * fr * .55;
    c *= 1. - .15*seam; c += uKey * .10 * smoothstep(.5, 1., seam) * max(n.y, 0.);       /* the seam around each digit */
  } else if (tf < 1e4) {
    vec3 p = ro + rd*tf; float near = 0.; for (int i = 0; i < 4; i++) near = max(near, smoothstep(230., 120., length(p - uP[i].xyz)));
    if (near > 0.) {
      float sh = shadow(p + vec3(0.,1.,0.), L, 4.2), ao = 0.; for (int i = 1; i < 4; i++) { float h = float(i)*11.; ao += clamp(1. - map(p + vec3(0., h, 0.))/h, 0., 1.) / float(i); }
      al = clamp((1. - sh)*.72 + ao*.42, 0., 1.) * near; c = uShade * al;
    }
  }
  c += (hash(gl_FragCoord.xy) - .5) / 140. * al;                               /* a little noise against banding */
  outColor = vec4(clamp(c, 0., 1.), al);                                       /* premultiplied alpha */
}`;

  /* A small WebGL2 runner for one canvas. Returns null when there is no WebGL2. */
  const open = (canvas) => {
    const gl = canvas.getContext('webgl2', { alpha: true, antialias: false, depth: false, stencil: false, preserveDrawingBuffer: true });
    if (!gl) return null;
    const make = (type, src) => { const s = gl.createShader(type); gl.shaderSource(s, src); gl.compileShader(s); if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(s)); return s; };
    const prog = gl.createProgram();
    gl.attachShader(prog, make(gl.VERTEX_SHADER, '#version 300 es\nlayout(location=0) in vec2 a;void main(){gl_Position=vec4(a,0.,1.);}'));
    gl.attachShader(prog, make(gl.FRAGMENT_SHADER, SHADER));
    gl.linkProgram(prog); gl.useProgram(prog);
    gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW);
    gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
    const a = atlas();
    gl.bindTexture(gl.TEXTURE_2D, gl.createTexture()); gl.texImage2D(gl.TEXTURE_2D, 0, gl.R16F, a.w, a.h, 0, gl.RED, gl.FLOAT, a.data);
    for (const [k, v] of [['MIN_FILTER', 'LINEAR'], ['MAG_FILTER', 'LINEAR'], ['WRAP_S', 'CLAMP_TO_EDGE'], ['WRAP_T', 'CLAMP_TO_EDGE']]) gl.texParameteri(gl.TEXTURE_2D, gl['TEXTURE_' + k], gl[v]);
    const at = (n) => gl.getUniformLocation(prog, n), one = (n, v) => gl['uniform' + v.length + 'f'](at(n), ...v), list = (n, size, v) => gl['uniform' + size + 'fv'](at(n), v);
    return (P, digits, m, sway) => {
      const rows = P.slice(0, 4).flatMap((p) => {
        const cz = Math.cos(p.rz), sz = Math.sin(p.rz), cy = Math.cos(p.ry), sy = Math.sin(p.ry), cx = Math.cos(p.rx), sx = Math.sin(p.rx);
        return [cy * cz, cx * sz + sx * sy * cz, sx * sz - cx * sy * cz, -cy * sz, cx * cz - sx * sy * sz, sx * cz + cx * sy * sz, sy, -sx * cy, cx * cy];
      });
      gl.viewport(0, 0, canvas.width, canvas.height);
      one('uRes', [canvas.width, canvas.height]); one('uFloor', [FLOOR]); one('uSway', sway);
      list('uP[0]', 4, P.slice(0, 4).flatMap((p, i) => [p.x, p.y, p.z, ORDER.indexOf(digits[i])]));
      list('uR[0]', 3, rows); list('uQ[0]', 1, P.slice(0, 4).map((p) => p.sq)); list('uDot[0]', 3, P.slice(4).flatMap((p) => [p.x, p.y, p.z]));
      one('uGround', m.ground); one('uShade', m.shade); one('uDig', m.dig); one('uDeep', m.deep); one('uRim', m.rim); one('uKey', m.key);
      gl.drawArrays(gl.TRIANGLES, 0, 3);
    };
  };

  /* The same poses without 3D: for phones and moments where 3D stays off. */
  const flat = (canvas) => {
    const x = canvas.getContext('2d');
    return (P, digits, set) => {
      const scale = canvas.width / WIDTH, line = (p, w, color) => { x.lineWidth = w; x.strokeStyle = color; x.stroke(p); };
      x.setTransform(1, 0, 0, 1, 0, 0); x.clearRect(0, 0, canvas.width, canvas.height); x.setTransform(scale, 0, 0, scale, 0, 0); x.lineCap = x.lineJoin = 'round';
      P.forEach((p, i) => {
        const w = i > 3 ? 13 : 30 * Math.abs(Math.sin(p.rz)) + 36, low = i > 3 ? 13 : 29 * Math.abs(Math.cos(p.rz)) + 37, air = Math.max(0, p.y - low);
        x.globalAlpha = 1 - Math.min(0.75, air / 70); x.fillStyle = set.scene.shade; x.beginPath(); x.ellipse(p.x, FLOOR + 3, w * (1 - Math.min(0.5, air / 120)), 7, 0, 0, 7); x.fill();
      });
      x.globalAlpha = 1;
      P.forEach((p, i) => {
        x.save(); x.translate(p.x, FLOOR - p.y); x.rotate(-p.rz); x.scale(1, p.sq);
        const d = new Path2D(i > 3 ? 'M0 0h.01' : path(digits[i])), w = i > 3 ? 26 : 33;
        line(d, w + 8, set.ground); line(d, w, set.scene.flat); x.restore();
      });
    };
  };

  /* Runs the scene. read() says what to show: { screen, solved, digits, set, flat, still }, set being one moment of a
     colour set. at: draw only the picture after that many seconds, the same one every time. */
  window.startScene = (canvas3d, canvasFlat, read, at) => {
    const scale = Math.min(3, window.devicePixelRatio || 1);
    for (const c of [canvas3d, canvasFlat]) { c.width = Math.round(WIDTH * scale); c.height = Math.round(HEIGHT * scale); }
    const draw3d = open(canvas3d), drawFlat = flat(canvasFlat), step = crowd(), sway = [0, 0];
    let m = null;
    const frame = (t, dt, show) => {
      const s = read(), P = step(s.screen, s.solved, t, dt, s.still), g = s.set.scene, e = s.still ? 1 : 1 - Math.exp(-dt * 7);
      const goal = { ground: rgb(s.set.ground), shade: rgb(g.shade), dig: rgb(g.dig), deep: rgb(g.deep), rim: rgb(g.rim), key: [g.key] };
      if (!m) m = structuredClone(goal);
      for (const k in goal) goal[k].forEach((v, i) => { m[k][i] += (v - m[k][i]) * e; });
      const tilt = s.still ? [0, 0] : [Math.sin(t * 0.55) * 0.75, Math.sin(t * 0.37 + 1) * 0.45], q = s.still ? 1 : 1 - Math.exp(-dt * 4);
      sway.forEach((v, i) => { sway[i] += (tilt[i] - v) * q; });
      const is3d = !!draw3d && !s.flat;
      canvas3d.hidden = !is3d; canvasFlat.hidden = is3d;
      if (show) (is3d ? draw3d(P, s.digits, m, sway) : drawFlat(P, s.digits, s.set));
    };
    if (at !== undefined) { const n = Math.max(1, Math.round(at * 60)); for (let i = 0; i < n; i++) frame(i / 60, 1 / 60, i === n - 1); return; }
    let last = 0;
    const tick = (now) => { requestAnimationFrame(tick); const dt = Math.min(0.05, (now - last) / 1000 || 0.016); last = now; frame(now / 1000, dt, true); };
    requestAnimationFrame(tick);
  };
})();
