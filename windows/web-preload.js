const { ipcRenderer } = require('electron');

let state = 'idle';
let blocks = [];
let currentIndex = 0;
let options = { voiceName: '', rate: 1, blockSize: 80, scrollRatio: 0.35 };
let overlayRoot = null;
let highlightEls = [];
let programmaticScroll = false;
let autoScrollLocked = false;

const SKIP_TAGS = new Set(['SCRIPT', 'STYLE', 'NOSCRIPT', 'IFRAME', 'SVG', 'CANVAS', 'TEXTAREA', 'INPUT', 'SELECT']);
const BLOCK_TAGS = new Set(['P', 'LI', 'H1', 'H2', 'H3', 'H4', 'H5', 'H6', 'BLOCKQUOTE', 'FIGCAPTION', 'TD', 'TH', 'PRE', 'ARTICLE', 'SECTION', 'DD', 'DT', 'ADDRESS', 'SUMMARY', 'DETAILS']);
const BLOCK_CONTAINER_TAGS = new Set(['DIV', 'ARTICLE', 'SECTION', 'MAIN', 'ASIDE', 'HEADER', 'FOOTER', 'NAV', 'TD', 'TH', 'LI', 'DD', 'DT', 'FIGURE', 'FORM', 'FIELDSET', 'DETAILS', 'SUMMARY']);

function ensureOverlay() {
  if (overlayRoot && document.body.contains(overlayRoot)) return overlayRoot;
  overlayRoot = document.createElement('div');
  overlayRoot.id = 'tts-overlay-root';
  overlayRoot.style.cssText = 'position:absolute;top:0;left:0;width:0;height:0;pointer-events:none;z-index:2147483646;';
  document.body.appendChild(overlayRoot);
  return overlayRoot;
}

function clearHighlight() {
  for (const el of highlightEls) {
    if (el.parentNode) el.parentNode.removeChild(el);
  }
  highlightEls = [];
}

function rectContains(a, b) {
  return a.left <= b.left + 0.5 && a.top <= b.top + 0.5 && a.right >= b.right - 0.5 && a.bottom >= b.bottom - 0.5;
}

function filterNestedRects(rects) {
  const arr = Array.from(rects).filter(r => r.width > 0 || r.height > 0);
  const out = [];
  for (let i = 0; i < arr.length; i++) {
    const r = arr[i];
    let keep = true;
    for (let j = 0; j < arr.length; j++) {
      if (i === j) continue;
      const o = arr[j];
      if (rectContains(r, o) && (r.width > o.width + 1 || r.height > o.height + 1)) {
        keep = false;
        break;
      }
    }
    if (keep) out.push(r);
  }
  return out;
}

function drawHighlight(range) {
  clearHighlight();
  const root = ensureOverlay();
  const rects = filterNestedRects(range.getClientRects());
  const sx = window.scrollX;
  const sy = window.scrollY;
  for (const r of rects) {
    if (r.width === 0 && r.height === 0) continue;
    const el = document.createElement('div');
    el.style.cssText = 'position:absolute;pointer-events:none;background:rgba(255,220,0,0.25);border-radius:2px;';
    el.style.left = (r.left + sx) + 'px';
    el.style.top = (r.top + sy) + 'px';
    el.style.width = r.width + 'px';
    el.style.height = r.height + 'px';
    root.appendChild(el);
    highlightEls.push(el);
  }
}

function scrollToBlock(range) {
  const rect = range.getBoundingClientRect();
  if (rect.height === 0 && rect.width === 0) return;
  const targetY = window.scrollY + rect.top - window.innerHeight * options.scrollRatio;
  programmaticScroll = true;
  window.scrollTo({ top: targetY, behavior: 'smooth' });
  setTimeout(() => { programmaticScroll = false; }, 600);
}

function isBlockVisible(el) {
  if (!el) return false;
  const rect = el.getBoundingClientRect();
  return rect.width > 0 && rect.height > 0;
}

function findBlockAncestor(node) {
  let el = node.parentElement;
  while (el && el !== document.body) {
    if (SKIP_TAGS.has(el.tagName)) return null;
    if (BLOCK_TAGS.has(el.tagName)) return el;
    el = el.parentElement;
  }
  // 兜底：不返回 body（否则整页变成一块巨大高亮，盖住所有文字），
  // 而是向上找最近的块级容器；实在没有就用父元素。
  let p = node.parentElement;
  while (p && p !== document.body) {
    if (BLOCK_CONTAINER_TAGS.has(p.tagName)) return p;
    p = p.parentElement;
  }
  return node.parentElement || document.body;
}

function collectBlocks() {
  const blockMap = new Map();
  const order = [];
  const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, {
    acceptNode(node) {
      if (!node.nodeValue || !node.nodeValue.trim()) return NodeFilter.FILTER_REJECT;
      const parent = node.parentElement;
      if (!parent || SKIP_TAGS.has(parent.tagName)) return NodeFilter.FILTER_REJECT;
      return NodeFilter.FILTER_ACCEPT;
    }
  });
  let node;
  while ((node = walker.nextNode())) {
    const blockEl = findBlockAncestor(node);
    if (!blockEl) continue;
    let entry = blockMap.get(blockEl);
    if (!entry) {
      entry = { el: blockEl, segs: [] };
      blockMap.set(blockEl, entry);
      order.push(entry);
    }
    entry.segs.push({ node, text: node.nodeValue });
  }
  return order.filter(b => isBlockVisible(b.el) && b.segs.length > 0);
}

function splitText(text, maxSize) {
  if (text.length <= maxSize) return [{ start: 0, end: text.length }];
  const chunks = [];
  const SENT_END = /[。！？!?;；]/;
  const PHRASE_END = /[，,、]/;
  let start = 0;
  const len = text.length;
  while (start < len) {
    const end = Math.min(start + maxSize, len);
    if (end >= len) {
      chunks.push({ start, end: len });
      break;
    }
    let cut = -1;
    for (let i = end - 1; i >= start; i--) {
      if (SENT_END.test(text[i])) { cut = i + 1; break; }
    }
    if (cut === -1 || cut === start) {
      for (let i = end - 1; i >= start; i--) {
        if (PHRASE_END.test(text[i])) { cut = i + 1; break; }
      }
    }
    if (cut === -1 || cut === start) cut = end;
    chunks.push({ start, end: cut });
    start = cut;
  }
  return chunks;
}

function mapOffset(segs, offset) {
  let acc = 0;
  for (const seg of segs) {
    const len = seg.text.length;
    if (offset <= acc + len) {
      return { node: seg.node, offset: offset - acc };
    }
    acc += len;
  }
  const last = segs[segs.length - 1];
  return { node: last.node, offset: last.text.length };
}

function buildAllBlocks() {
  const groups = collectBlocks();
  const out = [];
  for (const group of groups) {
    const fullText = group.segs.map(s => s.text).join('');
    if (!fullText.trim()) continue;
    const defs = splitText(fullText, options.blockSize);
    for (const d of defs) {
      const sub = fullText.slice(d.start, d.end);
      if (!sub.trim()) continue;
      const s = mapOffset(group.segs, d.start);
      const e = mapOffset(group.segs, d.end);
      out.push({
        startNode: s.node, startOffset: s.offset,
        endNode: e.node, endOffset: e.offset,
        text: sub
      });
    }
  }
  return out;
}

function buildRange(block) {
  const range = document.createRange();
  try {
    range.setStart(block.startNode, block.startOffset);
    range.setEnd(block.endNode, block.endOffset);
  } catch (e) {
    return null;
  }
  return range;
}

function speakCurrent() {
  if (state !== 'reading') return;
  if (currentIndex >= blocks.length) { finishReading(); return; }
  const block = blocks[currentIndex];
  const range = buildRange(block);
  if (!range) { currentIndex++; speakCurrent(); return; }

  drawHighlight(range);
  if (!autoScrollLocked) scrollToBlock(range);
  ipcRenderer.send('tts:block-state', { index: currentIndex, total: blocks.length });

  const utter = new SpeechSynthesisUtterance(block.text);
  utter.rate = options.rate;
  const voices = window.speechSynthesis.getVoices();
  if (options.voiceName) {
    const v = voices.find(vo => vo.name === options.voiceName);
    if (v) utter.voice = v;
  }
  utter.onend = () => {
    if (state !== 'reading') return;
    currentIndex++;
    speakCurrent();
  };
  utter.onerror = () => {
    if (state !== 'reading') return;
    currentIndex++;
    speakCurrent();
  };
  window.speechSynthesis.speak(utter);
}

function finishReading() {
  state = 'idle';
  currentIndex = 0;
  autoScrollLocked = false;
  clearHighlight();
  ipcRenderer.send('tts:state', { state: 'idle', index: 0, total: 0 });
}

window.addEventListener('scroll', () => {
  if (state !== 'reading' || programmaticScroll) return;
  autoScrollLocked = true;
}, { passive: true });

// ── 双击朗读：从点击处所在的块开始读 ──
function ensureBlocks() {
  if (blocks.length > 0) return true;
  blocks = buildAllBlocks();
  return blocks.length > 0;
}

function findBlockIndexAt(node, offset) {
  for (let i = 0; i < blocks.length; i++) {
    const r = buildRange(blocks[i]);
    if (!r) continue;
    try {
      if (r.isPointInRange(node, offset)) return i;
    } catch (e) {}
  }
  return -1;
}

function findNextBlockIndex(node, offset) {
  for (let i = 0; i < blocks.length; i++) {
    const r = buildRange(blocks[i]);
    if (!r) continue;
    try {
      if (r.comparePoint(node, offset) === 1) return i;
    } catch (e) {}
  }
  return -1;
}

function caretRangeFromPointCompat(x, y) {
  if (document.caretRangeFromPoint) {
    return document.caretRangeFromPoint(x, y);
  }
  if (document.caretPositionFromPoint) {
    const pos = document.caretPositionFromPoint(x, y);
    if (!pos) return null;
    const r = document.createRange();
    try {
      r.setStart(pos.offsetNode, pos.offset);
      r.collapse(true);
    } catch (e) { return null; }
    return r;
  }
  return null;
}

document.addEventListener('dblclick', (e) => {
  if (!window.speechSynthesis) return;
  const range = caretRangeFromPointCompat(e.clientX, e.clientY);
  if (!range || !range.startContainer) return;
  const node = range.startContainer;
  if (node.nodeType !== Node.TEXT_NODE) return;
  const offset = range.startOffset;

  if (!ensureBlocks()) {
    ipcRenderer.send('tts:state', { state: 'idle', error: 'no-content', index: 0, total: 0 });
    return;
  }

  let idx = findBlockIndexAt(node, offset);
  if (idx === -1) idx = findNextBlockIndex(node, offset);
  if (idx === -1) return;

  try { window.speechSynthesis.cancel(); } catch (err) {}
  state = 'reading';
  currentIndex = idx;
  autoScrollLocked = false;
  ipcRenderer.send('tts:state', { state: 'reading', index: idx, total: blocks.length });
  speakCurrent();
}, true);

function sendVoices() {
  try {
    const voices = window.speechSynthesis.getVoices();
    ipcRenderer.send('tts:voices', voices.map(v => ({ name: v.name, lang: v.lang, local: v.localService })));
    return voices.length;
  } catch (e) {
    return 0;
  }
}

function pollVoices(remaining) {
  if (!window.speechSynthesis) return;
  const n = sendVoices();
  if (n > 0) return;
  if (remaining <= 0) return;
  setTimeout(() => pollVoices(remaining - 1), 500);
}

if (window.speechSynthesis) {
  window.speechSynthesis.onvoiceschanged = sendVoices;
  pollVoices(12);
}

ipcRenderer.on('tts:start', () => {
  if (state === 'reading') return;
  if (state === 'paused') {
    state = 'reading';
    try { window.speechSynthesis.resume(); } catch (e) {}
    ipcRenderer.send('tts:state', { state: 'reading', index: currentIndex, total: blocks.length });
    return;
  }
  blocks = buildAllBlocks();
  if (!blocks.length) {
    ipcRenderer.send('tts:state', { state: 'idle', error: 'no-content', index: 0, total: 0 });
    return;
  }
  currentIndex = 0;
  state = 'reading';
  ipcRenderer.send('tts:state', { state: 'reading', index: 0, total: blocks.length });
  speakCurrent();
});

ipcRenderer.on('tts:pause', () => {
  if (state !== 'reading') return;
  state = 'paused';
  try { window.speechSynthesis.pause(); } catch (e) {}
  ipcRenderer.send('tts:state', { state: 'paused', index: currentIndex, total: blocks.length });
});

ipcRenderer.on('tts:stop', () => {
  state = 'idle';
  try { window.speechSynthesis.cancel(); } catch (e) {}
  clearHighlight();
  currentIndex = 0;
  blocks = [];
  autoScrollLocked = false;
  ipcRenderer.send('tts:state', { state: 'idle', index: 0, total: 0 });
});

ipcRenderer.on('tts:set-options', (e, opts) => {
  if (!opts) return;
  if (typeof opts.voiceName === 'string') options.voiceName = opts.voiceName;
  if (opts.rate !== undefined) options.rate = Math.max(0.5, Math.min(2, parseFloat(opts.rate) || 1));
  if (opts.blockSize !== undefined) options.blockSize = Math.max(20, Math.min(500, parseInt(opts.blockSize) || 80));
  if (opts.scrollRatio !== undefined) options.scrollRatio = Math.max(0, Math.min(1, parseFloat(opts.scrollRatio) || 0.35));
});

ipcRenderer.on('tts:scroll-to-current', () => {
  if (currentIndex >= blocks.length) return;
  autoScrollLocked = false;
  const r = buildRange(blocks[currentIndex]);
  if (r) scrollToBlock(r);
});

// ── 下载拦截：blob:/data: 协议的上报，普通 http(s) 放给 Electron ──
document.addEventListener('click', (e) => {
  let a = e.target;
  while (a && a !== document && a.tagName !== 'A') a = a.parentElement;
  if (!a || a.tagName !== 'A') return;
  if (!a.hasAttribute('download')) return;
  const href = a.href || '';
  if (!/^(blob:|data:)/i.test(href)) return;
  e.preventDefault();
  e.stopPropagation();
  ipcRenderer.send('download:blocked', {
    name: a.getAttribute('download') || '',
    kind: href.startsWith('blob:') ? 'blob' : 'data'
  });
}, true);

// ── 快捷键：网页层的 before-input-event 对 Ctrl+T/W 等按键不可靠
// （被 Chromium 默认处理提前消费），改用 renderer 层 keydown + preventDefault + IPC。
document.addEventListener('keydown', (e) => {
  const ctrl = e.ctrlKey || e.metaKey;
  const alt = e.altKey;
  const k = (e.key || '').toLowerCase();

  if (ctrl && e.shiftKey && !alt && k === 't') {
    e.preventDefault();
    ipcRenderer.send('shortcut:key', 'reopen-tab');
  } else if (ctrl && !e.shiftKey && !alt && /^[1-9]$/.test(e.key || '')) {
    e.preventDefault();
    ipcRenderer.send('shortcut:key', 'jump-tab-' + e.key);
  } else if (ctrl && !e.shiftKey && !alt && k === 't') {
    e.preventDefault();
    ipcRenderer.send('shortcut:key', 'new-tab');
  } else if (ctrl && !e.shiftKey && !alt && k === 'w') {
    e.preventDefault();
    ipcRenderer.send('shortcut:key', 'close-tab');
  } else if (ctrl && !e.shiftKey && !alt && k === 'l') {
    e.preventDefault();
    ipcRenderer.send('shortcut:key', 'focus-address');
  } else if ((ctrl && !e.shiftKey && !alt && k === 'r') || (!ctrl && !alt && k === 'f5')) {
    e.preventDefault();
    ipcRenderer.send('shortcut:key', 'reload');
  } else if (ctrl && k === 'tab') {
    e.preventDefault();
    ipcRenderer.send('shortcut:key', e.shiftKey ? 'prev-tab' : 'next-tab');
  } else if (alt && e.key === 'ArrowLeft') {
    e.preventDefault();
    ipcRenderer.send('shortcut:key', 'back');
  } else if (alt && e.key === 'ArrowRight') {
    e.preventDefault();
    ipcRenderer.send('shortcut:key', 'forward');
  }
}, true);

ipcRenderer.send('tts:ready');
