/* Draws the shapes. Their form comes from the running game (content/shapes.json),
   the nine paints are in paints.png. One WebGL canvas draws them all. */
"use strict";
{
const root = document.body.dataset.root.replace(/\/?$/, "/");
const PAINTS = ["Blank", "Planks", "Stone bricks", "Bricks", "Copper", "Quartz", "Purple planks", "Moss", "Magma"];
const seen = [...document.querySelectorAll("canvas[data-shape]")];
const store = { get: k => { try { return localStorage.getItem(k); } catch { return null; } },
                set: (k, v) => { try { localStorage.setItem(k, v); } catch { /* private window */ } } };
let paint = Math.min(8, Math.max(0, Number(store.get("contour-paint") ?? 4) || 0));

const VERT = `attribute vec3 p;attribute vec3 n;attribute vec2 t;uniform mat3 turn;uniform vec3 mid;uniform vec4 fit;uniform vec3 eye;
varying vec2 uv;varying float lit;void main(){vec3 q=turn*(p-mid);
vec3 m=dot(n,eye)<0.?-n:n;vec3 s=m*m;lit=s.x*.62+s.y*(m.y>0.?1.:.5)+s.z*.8;uv=t;gl_Position=vec4(q.xy*fit.xy,-q.z/64.,1.);}`;
const FRAG = `precision mediump float;varying vec2 uv;varying float lit;uniform sampler2D tex;uniform float tile;uniform vec4 flat_;
void main(){if(flat_.a>0.){gl_FragColor=vec4(flat_.rgb*flat_.a,flat_.a);return;}
vec2 t=clamp(uv,.02,15.98);gl_FragColor=vec4(texture2D(tex,vec2((t.x+tile*16.)/144.,t.y/16.)).rgb*lit,1.);}`;

let gl, prog, at = {}, un = {}, shapes, meshes = new Map(), box;
const board = document.createElement("canvas");

function start(image) {
  gl = board.getContext("webgl", { antialias: true, alpha: true, premultipliedAlpha: true, preserveDrawingBuffer: true });
  if (!gl) return false;
  prog = gl.createProgram();
  for (const [kind, src] of [[gl.VERTEX_SHADER, VERT], [gl.FRAGMENT_SHADER, FRAG]]) {
    const s = gl.createShader(kind);
    gl.shaderSource(s, src);
    gl.compileShader(s);
    gl.attachShader(prog, s);
  }
  gl.linkProgram(prog);
  gl.useProgram(prog);
  for (const k of ["p", "n", "t"]) gl.enableVertexAttribArray(at[k] = gl.getAttribLocation(prog, k));
  for (const k of ["turn", "mid", "fit", "eye", "tile", "flat_"]) un[k] = gl.getUniformLocation(prog, k);
  gl.bindTexture(gl.TEXTURE_2D, gl.createTexture());
  gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGB, gl.RGB, gl.UNSIGNED_BYTE, image);
  for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, gl.NEAREST], [gl.TEXTURE_MAG_FILTER, gl.NEAREST],
    [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, k, v);
  gl.enable(gl.DEPTH_TEST);
  gl.depthFunc(gl.LEQUAL);
  return true;
}

function mesh(id) {
  if (meshes.has(id)) return meshes.get(id);
  const out = [];
  let high = 16;
  for (const q of shapes[id].quads) {
    const v = [0, 1, 2, 3].map(i => q.slice(i * 5, i * 5 + 5).map(x => x / 10));
    const a = v[0].map((x, i) => v[2][i] - x), b = v[1].map((x, i) => v[3][i] - x);
    let n = [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
    const l = Math.hypot(...n) || 1;
    n = n.map(x => x / l);
    for (const i of [0, 1, 2, 0, 2, 3]) out.push(v[i][0], v[i][1], v[i][2], ...n, v[i][3], v[i][4]);
    for (const c of v) high = Math.max(high, c[1]);
  }
  const m = { buffer: gl.createBuffer(), count: out.length / 8, high };
  gl.bindBuffer(gl.ARRAY_BUFFER, m.buffer);
  gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(out), gl.STATIC_DRAW);
  meshes.set(id, m);
  return m;
}

/* The edges of one whole block, so that you see how much of it a shape fills */
function edges(high) {
  box ??= new Map();
  if (box.has(high)) return box.get(high);
  const c = [0, 1, 2, 3, 4, 5, 6, 7].map(i => [i & 1 ? 16 : 0, i & 2 ? high : 0, i & 4 ? 16 : 0]), out = [];
  for (let i = 0; i < 8; i++) for (const b of [1, 2, 4]) if (!(i & b)) for (const k of [i, i | b]) out.push(...c[k], 0, 1, 0, 0, 0);
  const m = { buffer: gl.createBuffer(), count: out.length / 8 };
  gl.bindBuffer(gl.ARRAY_BUFFER, m.buffer);
  gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(out), gl.STATIC_DRAW);
  box.set(high, m);
  return m;
}
const use = m => {
  gl.bindBuffer(gl.ARRAY_BUFFER, m.buffer);
  gl.vertexAttribPointer(at.p, 3, gl.FLOAT, false, 32, 0);
  gl.vertexAttribPointer(at.n, 3, gl.FLOAT, false, 32, 12);
  gl.vertexAttribPointer(at.t, 2, gl.FLOAT, false, 32, 24);
};

function draw(c) {
  if (!gl || !shapes[c.dataset.shape]) return;
  const dpr = Math.min(3, devicePixelRatio || 1), w = Math.round(c.clientWidth * dpr), h = Math.round(c.clientHeight * dpr);
  if (!w || !h) return;
  if (board.width < w || board.height < h) { board.width = Math.max(board.width, w); board.height = Math.max(board.height, h); }
  const yaw = c.yaw ?? Number(c.dataset.yaw ?? 45) * Math.PI / 180, tip = c.tip ?? Number(c.dataset.tip ?? 30) * Math.PI / 180;
  const cy = Math.cos(yaw), sy = Math.sin(yaw), cx = Math.cos(tip), sx = Math.sin(tip);
  const turn = [cy, sx * sy, -cx * sy, 0, cx, sx, sy, -sx * cy, cx * cy];
  const m = mesh(c.dataset.shape), size = Math.min(w, h) / (m.high > 16 ? 41 : 28.5) * 2;
  gl.viewport(0, 0, w, h);
  gl.enable(gl.SCISSOR_TEST);
  gl.scissor(0, 0, w, h);
  gl.clearColor(0, 0, 0, 0);
  gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
  gl.uniformMatrix3fv(un.turn, false, turn);
  gl.uniform3f(un.mid, 8, m.high / 2, 8);
  gl.uniform4f(un.fit, size / w, size / h, 0, 0);
  gl.uniform3f(un.eye, -cx * sy, sx, cx * cy);
  gl.uniform1f(un.tile, paint);
  gl.uniform4f(un.flat_, 0, 0, 0, 0);
  use(m);
  gl.drawArrays(gl.TRIANGLES, 0, m.count);
  const e = edges(m.high);
  const col = (getComputedStyle(c).getPropertyValue("--edge").trim() || "80 120 150").split(/\s+/).map(x => x / 255);
  gl.uniform4f(un.flat_, col[0], col[1], col[2], .55);
  gl.enable(gl.BLEND);
  gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
  use(e);
  gl.drawArrays(gl.LINES, 0, e.count);
  gl.disable(gl.BLEND);
  c.width = w;
  c.height = h;
  c.getContext("2d").drawImage(board, 0, board.height - h, w, h, 0, 0, w, h);
}

/* Drag to turn, or the arrow keys */
function turnable(c) {
  c.tabIndex = 0;
  c.yaw = Number(c.dataset.yaw ?? 45) * Math.PI / 180;
  c.tip = Number(c.dataset.tip ?? 30) * Math.PI / 180;
  let from = null, touched = false, asked = 0;
  const soon = () => { asked ||= requestAnimationFrame(() => { asked = 0; draw(c); }); };
  c.addEventListener("pointerdown", e => { from = [e.clientX, e.clientY]; touched = true; c.setPointerCapture(e.pointerId); });
  c.addEventListener("pointermove", e => {
    if (!from) return;
    c.yaw += (e.clientX - from[0]) * .012;
    c.tip = Math.max(-1.3, Math.min(1.3, c.tip + (e.clientY - from[1]) * .01));
    from = [e.clientX, e.clientY];
    soon();
  });
  for (const k of ["pointerup", "pointercancel"]) c.addEventListener(k, () => { from = null; });
  c.addEventListener("keydown", e => {
    const d = { ArrowLeft: [-.2, 0], ArrowRight: [.2, 0], ArrowUp: [0, -.15], ArrowDown: [0, .15] }[e.key];
    if (!d) return;
    e.preventDefault();
    touched = true;
    c.yaw += d[0];
    c.tip = Math.max(-1.3, Math.min(1.3, c.tip + d[1]));
    soon();
  });
  if (c.hasAttribute("data-spin") && !matchMedia("(prefers-reduced-motion: reduce)").matches) {
    let last = 0;
    const go = t => {
      if (touched) return;
      if (c.near && t - last > 30) { c.yaw += Math.min(60, t - last) * .0004; last = t; draw(c); }
      requestAnimationFrame(go);
    };
    requestAnimationFrame(go);
  }
}

/* The hotbar: nine paints, keys 1 to 9 */
const bar = document.createElement("div");
bar.className = "hotbar";
bar.setAttribute("role", "radiogroup");
bar.setAttribute("aria-label", "Paint for every shape on this page");
bar.innerHTML = PAINTS.map((n, i) => `<button type="button" role="radio" title="${n} (key ${i + 1})" aria-label="${n}" style="--i:${i}"><i></i></button>`).join("");
function pick(i, by) {
  paint = i;
  store.set("contour-paint", i);
  document.documentElement.dataset.paint = i;
  [...bar.children].forEach((b, k) => { b.setAttribute("aria-checked", k === i); b.tabIndex = k === i ? 0 : -1; });
  for (const o of document.querySelectorAll("[data-paint-name]")) o.textContent = PAINTS[i].toLowerCase();
  if (by) bar.children[i].focus();
  for (const c of seen) { c.stale = true; if (c.near) { draw(c); c.stale = false; } }
}
bar.addEventListener("click", e => { const b = e.target.closest("button"); if (b) pick([...bar.children].indexOf(b)); });
bar.addEventListener("keydown", e => {
  const d = { ArrowRight: 1, ArrowDown: 1, ArrowLeft: -1, ArrowUp: -1 }[e.key];
  if (d) { e.preventDefault(); pick((paint + d + 9) % 9, true); }
});
addEventListener("keydown", e => {
  if (e.ctrlKey || e.metaKey || e.altKey || e.target.closest?.("input, textarea, dialog")) return;
  if (/^[1-9]$/.test(e.key)) pick(e.key - 1);
});

/* All shapes: click one, or type a part of its name */
const show = document.querySelector(".pick");
function choose(id, card) {
  const big = document.querySelector(".hero-shape canvas");
  if (!big) return;
  big.dataset.shape = id;
  big.yaw = Number(card.firstChild.dataset.yaw) * Math.PI / 180;
  big.tip = Number(card.firstChild.dataset.tip) * Math.PI / 180;
  for (const o of document.querySelectorAll("[data-shape-name]")) o.textContent = shapes[id].name;
  const more = document.querySelector("a[data-shape-link]");
  if (more) more.href = card.dataset.href;
  for (const b of show.querySelectorAll("[aria-pressed]")) b.setAttribute("aria-pressed", b === card);
  draw(big);
}
show?.addEventListener("click", e => { const b = e.target.closest("button[data-id]"); if (b && shapes) choose(b.dataset.id, b); });
const filter = document.querySelector(".filter input");
filter?.addEventListener("input", () => {
  const w = filter.value.toLowerCase().split(/\s+/).filter(Boolean);
  let n = 0;
  for (const a of document.querySelectorAll(".all a")) { a.hidden = !w.every(x => a.dataset.words.includes(x)); n += !a.hidden; }
  document.querySelector(".filter output").textContent = n === 1 ? "1 shape" : n + " shapes";
});

if (seen.length) {
  if (document.querySelector("[data-turn], .filter")) {
    document.body.append(bar);
    document.body.classList.add("painted");
  }
  pick(paint);
  const image = new Image();
  image.src = root + "brand/paints.png";
  Promise.all([fetch(root + "shapes.json").then(r => r.json()), image.decode()]).then(([data]) => {
    shapes = data;
    if (!start(image)) { document.body.classList.add("flat"); return; }
    const watch = new IntersectionObserver(all => {
      for (const { target: c, isIntersecting: on } of all) {
        c.near = on;
        if (on && c.stale !== false) { draw(c); c.stale = false; }
      }
    }, { rootMargin: "300px" });
    for (const c of seen) { if (c.hasAttribute("data-turn")) turnable(c); watch.observe(c); }
    addEventListener("resize", () => { for (const c of seen) { c.stale = true; if (c.near) { draw(c); c.stale = false; } } });
  });
}
}
