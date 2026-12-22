const { app, BrowserWindow, WebContentsView, ipcMain, dialog, session } = require('electron');
const path = require('path');
const fs = require('fs');

// ── 日志缓冲 ──
const winLogBuffer = [];
function pushWinLog(tag, msg) {
  try {
    const now = new Date();
    const t = String(now.getHours()).padStart(2, '0') + ':' + String(now.getMinutes()).padStart(2, '0') + ':' + String(now.getSeconds()).padStart(2, '0') + '.' + String(now.getMilliseconds()).padStart(3, '0');
    winLogBuffer.push(t + ' ' + tag + ' ' + msg);
    while (winLogBuffer.length > 500) winLogBuffer.shift();
  } catch (e) {}
}
function _fmtArgs(args) {
  try {
    return Array.prototype.slice.call(args).map(a => (typeof a === 'string' ? a : JSON.stringify(a))).join(' ');
  } catch (e) { return ''; }
}
const _origConsoleLog = console.log.bind(console);
const _origConsoleError = console.error.bind(console);
const _origConsoleWarn = console.warn.bind(console);
console.log = function () { try { pushWinLog('[main]', _fmtArgs(arguments)); } catch (e) {}; _origConsoleLog.apply(console, arguments); };
console.error = function () { try { pushWinLog('[main-err]', _fmtArgs(arguments)); } catch (e) {}; _origConsoleError.apply(console, arguments); };
console.warn = function () { try { pushWinLog('[main-warn]', _fmtArgs(arguments)); } catch (e) {}; _origConsoleWarn.apply(console, arguments); };

// ── 便携模式：所有运行期数据落在程序目录 ──
// 注意：electron-builder portable target 会把 exe 解压到 %TEMP% 再启动，
// 这是 portable 的固有机机制，不可更改；好在退出时该目录会被自动清理。
// 我们能做的是把 userData/sessionData/logs/downloads/temp/crashDumps/cache 全部重定向。
function resolvePortableRoot() {
  if (!app.isPackaged) {
    return path.join(__dirname, '..');
  }
  if (process.env.PORTABLE_EXECUTABLE_DIR) {
    return process.env.PORTABLE_EXECUTABLE_DIR;
  }
  return path.dirname(process.execPath);
}

function isDirWritable(dir) {
  try {
    fs.mkdirSync(dir, { recursive: true });
    const probe = path.join(dir, '.write-test-' + Date.now());
    fs.writeFileSync(probe, 'ok');
    fs.unlinkSync(probe);
    return true;
  } catch (e) {
    return false;
  }
}

const portableRoot = resolvePortableRoot();
const userDataDir = path.join(portableRoot, 'AppData');
const downloadsDir = path.join(portableRoot, 'Downloads');
const tempDir = path.join(portableRoot, 'Temp');
const crashDumpsDir = path.join(portableRoot, 'CrashDumps');

let portableWriteFail = false;
if (app.isPackaged && !isDirWritable(portableRoot)) {
  portableWriteFail = true;
} else {
  try {
    fs.mkdirSync(userDataDir, { recursive: true });
    fs.mkdirSync(downloadsDir, { recursive: true });
    fs.mkdirSync(tempDir, { recursive: true });
    fs.mkdirSync(crashDumpsDir, { recursive: true });
  } catch (e) {
    portableWriteFail = true;
  }
}

if (!portableWriteFail) {
  app.setPath('userData', userDataDir);
  app.setPath('sessionData', userDataDir);
  app.setPath('logs', path.join(userDataDir, 'logs'));
  app.setPath('downloads', downloadsDir);
  app.setPath('temp', tempDir);
  app.setPath('crashDumps', crashDumpsDir);
  process.env.TMP = tempDir;
  process.env.TEMP = tempDir;
  process.env.TMPDIR = tempDir;
  app.commandLine.appendSwitch('disk-cache-dir', path.join(userDataDir, 'Cache'));
}

function resolveUiPath() {
  const packaged = path.join(__dirname, 'shared', 'ui', 'index.html');
  if (fs.existsSync(packaged)) return packaged;
  return path.join(__dirname, '..', 'shared', 'ui', 'index.html');
}

// ── 书签持久化（树结构：文件夹 + 书签）──
// 数据格式：[{type, id, ...}]
//   folder: {type:"folder", id:"f_N", name, parentId, createdAt}
//   bookmark: {type:"bookmark", id:"b_N", title, url, parentId, tags:[], addedAt}
// parentId 为 null 表示根目录，数组顺序即同级显示顺序
const bookmarksPath = path.join(userDataDir, 'bookmarks.json');
let nextBookmarkId = 1;
let nextFolderId = 1;

function scanBookmarkIds(list) {
  for (const item of list) {
    if (!item || !item.id) continue;
    const sid = String(item.id);
    if (item.type === 'bookmark' && sid.startsWith('b_')) {
      const n = parseInt(sid.substring(2), 10);
      if (n >= nextBookmarkId) nextBookmarkId = n + 1;
    }
    if (item.type === 'folder' && sid.startsWith('f_')) {
      const n = parseInt(sid.substring(2), 10);
      if (n >= nextFolderId) nextFolderId = n + 1;
    }
  }
}

function readBookmarks() {
  try {
    const data = JSON.parse(fs.readFileSync(bookmarksPath, 'utf8'));
    if (!Array.isArray(data)) return [];
    if (data.length === 0) return data;
    scanBookmarkIds(data);
    let needsUpgrade = false;
    for (const o of data) {
      if (!o || typeof o !== 'object') continue;
      if (!o.type) { needsUpgrade = true; break; }
    }
    if (needsUpgrade) {
      console.warn('[readBookmarks] upgrading ' + data.length + ' items (some without type)');
      try {
        const ts = new Date().toISOString().replace(/[:.]/g, '-').substring(0, 19);
        fs.writeFileSync(bookmarksPath + '.pre_upgrade_' + ts, JSON.stringify(data, null, 2), 'utf8');
      } catch (e) {}
      const newArr = [];
      for (const o of data) {
        if (!o || typeof o !== 'object') continue;
        if (!o.type) {
          newArr.push({
            type: 'bookmark',
            id: 'b_' + (nextBookmarkId++),
            title: o.title || o.url || '',
            url: o.url || '',
            parentId: null,
            tags: [],
            addedAt: typeof o.addedAt === 'number' ? o.addedAt : Date.now()
          });
        } else {
          newArr.push(o);
        }
      }
      writeBookmarks(newArr);
      return newArr;
    }
    return data;
  } catch (e) {
    console.error('[readBookmarks] parse failed', e);
    return [];
  }
}

function writeBookmarks(list) {
  try {
    let prevCount = 0;
    try { const prev = JSON.parse(fs.readFileSync(bookmarksPath, 'utf8')); if (Array.isArray(prev)) prevCount = prev.length; } catch (e) {}
    const nextCount = Array.isArray(list) ? list.length : 0;
    if (prevCount >= 5 && nextCount < prevCount / 2) {
      try {
        const ts = new Date().toISOString().replace(/[:.]/g, '-');
        fs.copyFileSync(bookmarksPath, bookmarksPath + '.suspicious-' + ts);
      } catch (e) {}
    }
    fs.writeFileSync(bookmarksPath, JSON.stringify(list, null, 2), 'utf8');
    return true;
  } catch (e) { return false; }
}

function collectDescendantIds(list, folderId) {
  const ids = [folderId];
  const queue = [folderId];
  while (queue.length > 0) {
    const cur = queue.shift();
    for (const item of list) {
      if (item.parentId === cur) {
        ids.push(item.id);
        if (item.type === 'folder') queue.push(item.id);
      }
    }
  }
  return ids;
}

function isDescendantFolder(list, ancestorId, nodeId) {
  if (!ancestorId || !nodeId) return false;
  if (ancestorId === nodeId) return true;
  let cur = list.find(x => x.id === nodeId);
  while (cur && cur.parentId) {
    if (cur.parentId === ancestorId) return true;
    cur = list.find(x => x.id === cur.parentId);
  }
  return false;
}

function addBookmarkFs(bm) {
  const list = readBookmarks();
  const id = 'b_' + (nextBookmarkId++);
  const entry = {
    type: 'bookmark',
    id,
    title: (bm && bm.title) || (bm && bm.url) || '',
    url: (bm && bm.url) || '',
    parentId: (bm && bm.parentId) || null,
    tags: Array.isArray(bm && bm.tags) ? bm.tags.filter(t => typeof t === 'string' && t.trim()) : [],
    addedAt: Date.now()
  };
  list.push(entry);
  writeBookmarks(list);
  return list;
}

function updateBookmarkFs(id, patch) {
  const list = readBookmarks();
  const item = list.find(x => x.id === id);
  if (!item) return list;
  if (patch && typeof patch.title === 'string') item.title = patch.title;
  if (patch && typeof patch.url === 'string') item.url = patch.url;
  if (patch && patch.parentId !== undefined) item.parentId = patch.parentId || null;
  if (patch && Array.isArray(patch.tags)) {
    item.tags = patch.tags.filter(t => typeof t === 'string' && t.trim());
  }
  writeBookmarks(list);
  return list;
}

function removeBookmarkFs(id) {
  if (typeof id !== 'string' || !id.trim()) return readBookmarks();
  const list = readBookmarks();
  const newList = list.filter(x => x.id !== id);
  writeBookmarks(newList);
  return newList;
}

function moveBookmarkFs(id, newParentId, beforeId) {
  if (typeof id !== 'string' || !id.trim()) return readBookmarks();
  const list = readBookmarks();
  const idx = list.findIndex(x => x.id === id);
  if (idx < 0) return list;
  const item = list[idx];
  const targetParent = newParentId || null;
  if (item.type === 'folder' && targetParent && isDescendantFolder(list, id, targetParent)) {
    return list;
  }
  list.splice(idx, 1);
  item.parentId = targetParent;
  let insertIdx = list.length;
  if (beforeId) {
    const beforeIdx = list.findIndex(x => x.id === beforeId);
    if (beforeIdx >= 0) insertIdx = beforeIdx;
  }
  list.splice(insertIdx, 0, item);
  writeBookmarks(list);
  return list;
}

function createFolderFs(name, parentId) {
  const list = readBookmarks();
  const id = 'f_' + (nextFolderId++);
  list.push({
    type: 'folder',
    id,
    name: name || '新建文件夹',
    parentId: parentId || null,
    createdAt: Date.now()
  });
  writeBookmarks(list);
  return list;
}

function renameFolderFs(id, name) {
  const list = readBookmarks();
  const item = list.find(x => x.id === id && x.type === 'folder');
  if (item) { item.name = name || item.name; writeBookmarks(list); }
  return list;
}

function deleteFolderFs(id) {
  if (typeof id !== 'string' || !id.trim()) {
    console.warn('[deleteFolder] blocked empty id');
    return readBookmarks();
  }
  const list = readBookmarks();
  const folder = list.find(x => x.id === id && x.type === 'folder');
  if (!folder) {
    console.warn('[deleteFolder] folder not found: ' + id);
    return list;
  }
  const toDelete = collectDescendantIds(list, id);
  console.log('[deleteFolder] deleting ' + toDelete.length + ' items from folder ' + id + ' (' + (folder.name || '') + '), total before=' + list.length);
  const set = new Set(toDelete);
  const newList = list.filter(x => !set.has(x.id));
  console.log('[deleteFolder] after delete, total=' + newList.length);
  writeBookmarks(newList);
  return newList;
}

function getBookmarkTagsFs() {
  const list = readBookmarks();
  const set = new Set();
  for (const item of list) {
    if (item.type === 'bookmark' && Array.isArray(item.tags)) {
      for (const t of item.tags) if (typeof t === 'string' && t.trim()) set.add(t.trim());
    }
  }
  return Array.from(set).sort();
}

function findBookmarkByUrlFs(url) {
  if (!url) return null;
  const list = readBookmarks();
  return list.find(x => x.type === 'bookmark' && x.url === url) || null;
}

// ── 朗读设置持久化 ──
const settingsPath = path.join(userDataDir, 'settings.json');

// ── 标签关联（tab_links.json）──
const tabLinksPath = path.join(userDataDir, 'tab_links.json');
function readTabLinks() {
  const arr = readJsonSafe(tabLinksPath, null);
  return Array.isArray(arr) ? arr : [];
}
function writeTabLinks(arr) { return writeJsonSafe(tabLinksPath, arr); }
function addTabLink(localTabId, link) {
  if (!link || !link.remoteDeviceId || !link.remoteTabId) return;
  const list = readTabLinks();
  const newList = list.filter(l => l.localTabId !== localTabId);
  newList.push({
    localTabId: localTabId,
    remoteDeviceId: link.remoteDeviceId,
    remoteTabId: link.remoteTabId,
    remoteUrl: link.remoteUrl || '',
    createdAt: Date.now()
  });
  writeTabLinks(newList);
}
function removeTabLink(localTabId) {
  const list = readTabLinks();
  const newList = list.filter(l => l.localTabId !== localTabId);
  if (newList.length !== list.length) writeTabLinks(newList);
}
function getTabLinkByLocalId(localTabId) {
  const list = readTabLinks();
  return list.find(l => l.localTabId === localTabId) || null;
}
function readSettings() {
  try {
    const data = JSON.parse(fs.readFileSync(settingsPath, 'utf8'));
    return data && typeof data === 'object' ? data : {};
  } catch (e) {
    return {};
  }
}
function writeSettings(data) {
  try {
    fs.writeFileSync(settingsPath, JSON.stringify(data, null, 2), 'utf8');
    return true;
  } catch (e) {
    return false;
  }
}
const tabsStatePath = path.join(userDataDir, 'tabs.json');
let tabsStateWriteTimer = null;

function serializeTabsState() {
  return {
    activeIndex: tabs.findIndex(t => t.id === activeTabId),
    nextTabId: nextTabId,
    tabs: tabs.map(t => ({ id: t.id, url: t.pendingUrl || t.url || '', title: t.title || '' }))
  };
}

function saveTabsState(forceEmpty) {
  if (!forceEmpty && tabs.length === 0) return;
  if (tabsStateWriteTimer) clearTimeout(tabsStateWriteTimer);
  tabsStateWriteTimer = setTimeout(() => {
    tabsStateWriteTimer = null;
    if (!forceEmpty && tabs.length === 0) return;
    try { fs.writeFileSync(tabsStatePath, JSON.stringify(serializeTabsState(), null, 2), 'utf8'); } catch (e) {}
  }, 800);
}

function saveTabsStateSync(forceEmpty) {
  if (!forceEmpty && tabs.length === 0) return;
  if (tabsStateWriteTimer) { clearTimeout(tabsStateWriteTimer); tabsStateWriteTimer = null; }
  try { fs.writeFileSync(tabsStatePath, JSON.stringify(serializeTabsState(), null, 2), 'utf8'); } catch (e) {}
}

function loadTabsState() {
  try {
    const data = JSON.parse(fs.readFileSync(tabsStatePath, 'utf8'));
    if (data && Array.isArray(data.tabs)) return data;
  } catch (e) {}
  return null;
}

// ── 设备标识 / 局域网设备清单 / WebDAV 配置 ──
const devicePath = path.join(userDataDir, 'device.json');
const devicesPath = path.join(userDataDir, 'devices.json');
const webdavPath = path.join(userDataDir, 'webdav.json');
const lanConfigPath = path.join(userDataDir, 'lan.json');

function readJsonSafe(p, fallback) {
  try {
    const data = JSON.parse(fs.readFileSync(p, 'utf8'));
    return data !== null && typeof data === 'object' ? data : fallback;
  } catch (e) { return fallback; }
}
function writeJsonSafe(p, data) {
  try { fs.writeFileSync(p, JSON.stringify(data, null, 2), 'utf8'); return true; } catch (e) { return false; }
}
function randomHex(n) {
  const bytes = require('crypto').randomBytes(n);
  return bytes.toString('hex');
}
function getOrCreateDevice() {
  let d = readJsonSafe(devicePath, null);
  if (d && typeof d.deviceId === 'string' && d.deviceId) {
    if (typeof d.deviceName !== 'string' || !d.deviceName) {
      const suffix = d.deviceId.substring(0, 4);
      d.deviceName = (process.platform === 'win32' ? 'Win-' : 'PC-') + suffix;
      writeJsonSafe(devicePath, d);
    }
    return d;
  }
  const id = randomHex(16);
  const suffix = id.substring(0, 4);
  d = { deviceId: id, deviceName: (process.platform === 'win32' ? 'Win-' : 'PC-') + suffix, createdAt: Date.now() };
  writeJsonSafe(devicePath, d);
  return d;
}
function readDevices() {
  const arr = readJsonSafe(devicesPath, null);
  return Array.isArray(arr) ? arr : [];
}
function writeDevices(arr) { return writeJsonSafe(devicesPath, arr); }
function readWebdavConfig() {
  const c = readJsonSafe(webdavPath, null);
  if (!c) return { url: '', username: '', password: '', remoteDir: 'portablebrowser/', autoSync: false };
  return {
    url: typeof c.url === 'string' ? c.url : '',
    username: typeof c.username === 'string' ? c.username : '',
    password: typeof c.password === 'string' ? c.password : '',
    remoteDir: (typeof c.remoteDir === 'string' && c.remoteDir.trim()) ? c.remoteDir.trim() : 'portablebrowser/',
    autoSync: !!c.autoSync
  };
}
function writeWebdavConfig(c) { return writeJsonSafe(webdavPath, c); }
function readLanConfig() {
  const c = readJsonSafe(lanConfigPath, null);
  if (!c) return { autoPush: false, serverPort: 18080, serverToken: '', serverAutoStart: false };
  return {
    autoPush: !!c.autoPush,
    serverPort: (typeof c.serverPort === 'number' && c.serverPort > 0 && c.serverPort < 65536) ? c.serverPort : 18080,
    serverToken: typeof c.serverToken === 'string' ? c.serverToken : '',
    serverAutoStart: !!c.serverAutoStart
  };
}
function writeLanConfig(c) { return writeJsonSafe(lanConfigPath, c); }
const currentDevice = getOrCreateDevice();

let syncDirtyTimer = null;
let periodicSyncTimer = null;

function collectSyncPayload() {
  const d = getOrCreateDevice();
  const s = readSettings();
  return {
    version: 1,
    deviceId: d.deviceId || '',
    deviceName: d.deviceName || '',
    updatedAt: Date.now(),
    data: {
      bookmarks: readBookmarks(),
      history: loadHistory(),
      settings: { rate: s.rate, blockSize: s.blockSize, scrollRatio: s.scrollRatio }
    },
    resolvedKeys: getResolvedKeyTags()
  };
}

function buildSyncJson() {
  return JSON.stringify(collectSyncPayload(), null, 2);
}

// ── WebDAV 客户端 ──
function buildWebdavUrl(cfg, suffix) {
  let base = (cfg.url || '').trim();
  if (!base) return '';
  if (!base.endsWith('/')) base += '/';
  let dir = (cfg.remoteDir || 'portablebrowser/').trim();
  while (dir.startsWith('/')) dir = dir.substring(1);
  if (dir && !dir.endsWith('/')) dir += '/';
  const s = (suffix || '').replace(/^\/+/, '');
  return base + dir + s;
}

function webdavRequest(cfg, method, fullUrl, body, extraHeaders) {
  return new Promise((resolve) => {
    try {
      const u = new URL(fullUrl);
      const isHttps = u.protocol === 'https:';
      const lib = isHttps ? require('https') : require('http');
      const auth = 'Basic ' + Buffer.from((cfg.username || '') + ':' + (cfg.password || '')).toString('base64');
      const headers = Object.assign({
        'Authorization': auth,
        'User-Agent': 'PortableBrowser/0.4'
      }, extraHeaders || {});
      if (body) headers['Content-Length'] = Buffer.byteLength(body);
      const options = {
        method: method,
        hostname: u.hostname,
        port: u.port || (isHttps ? 443 : 80),
        path: u.pathname + (u.search || ''),
        headers: headers,
        timeout: 15000
      };
      const req = lib.request(options, (res) => {
        const chunks = [];
        res.on('data', (c) => chunks.push(c));
        res.on('end', () => {
          const text = Buffer.concat(chunks).toString('utf8');
          resolve({ ok: res.statusCode >= 200 && res.statusCode < 300, status: res.statusCode, body: text });
        });
      });
      req.on('timeout', () => {
        try { req.destroy(); } catch (e) {}
        resolve({ ok: false, status: 0, error: '请求超时' });
      });
      req.on('error', (e) => {
        resolve({ ok: false, status: 0, error: e.message || String(e) });
      });
      if (body) req.write(body);
      req.end();
    } catch (e) {
      resolve({ ok: false, status: 0, error: e.message || String(e) });
    }
  });
}

async function webdavEnsureDir(cfg, suffix) {
  const url = buildWebdavUrl(cfg, suffix);
  if (!url) return { ok: false, error: '未配置 WebDAV' };
  const r = await webdavRequest(cfg, 'MKCOL', url);
  if (r.ok || r.status === 405 || r.status === 301 || r.status === 409) return { ok: true };
  return { ok: false, error: '无法创建目录（HTTP ' + r.status + '）：' + (r.error || '') };
}

async function webdavTestConnection(cfg) {
  if (!cfg.url) return { ok: false, error: '未配置服务器地址' };
  const baseUrl = cfg.url.endsWith('/') ? cfg.url : cfg.url + '/';
  const r = await webdavRequest(cfg, 'PROPFIND', baseUrl, '', { 'Depth': '0' });
  if (r.ok) return { ok: true };
  if (r.status === 401 || r.status === 403) return { ok: false, error: '认证失败（用户名或密码错误）' };
  if (r.status === 404) return { ok: false, error: '路径不存在（404）' };
  return { ok: false, error: '连接失败（HTTP ' + r.status + '）：' + (r.error || '') };
}

async function webdavUpload(cfg) {
  if (!cfg.url) return { ok: false, error: '未配置 WebDAV' };
  const d = getOrCreateDevice();
  const dir1 = await webdavEnsureDir(cfg, '');
  if (!dir1.ok) return dir1;
  const dir2 = await webdavEnsureDir(cfg, 'devices/');
  if (!dir2.ok) return dir2;
  const safeName = (d.deviceName || 'device').replace(/[^a-zA-Z0-9\u4e00-\u9fa5_-]/g, '_');
  const safeId = (d.deviceId || 'unknown').substring(0, 16);
  const fileName = safeName + '__' + safeId + '.json';
  const payload = collectSyncPayload();
  const body = JSON.stringify(payload, null, 2);
  const url = buildWebdavUrl(cfg, 'devices/' + fileName);
  const r = await webdavRequest(cfg, 'PUT', url, body, { 'Content-Type': 'application/json' });
  if (r.ok) return { ok: true, url: url, deviceId: d.deviceId };
  return { ok: false, error: '上传失败（HTTP ' + r.status + '）：' + (r.error || '') };
}

async function webdavListDevices(cfg) {
  if (!cfg.url) return { ok: false, error: '未配置 WebDAV' };
  const url = buildWebdavUrl(cfg, 'devices/');
  const r = await webdavRequest(cfg, 'PROPFIND', url, '', { 'Depth': '1' });
  if (!r.ok) return { ok: false, error: '列目录失败（HTTP ' + r.status + '）：' + (r.error || '') };
  const list = [];
  const re = /<(?:[a-zA-Z0-9]+:)?href>([^<]+)<\/(?:[a-zA-Z0-9]+:)?href>/g;
  const self = getOrCreateDevice();
  const selfIdShort = (self.deviceId || '').substring(0, 16);
  const seen = new Set();
  let m;
  while ((m = re.exec(r.body)) !== null) {
    const href = m[1];
    if (!href.endsWith('.json')) continue;
    const name = decodeURIComponent((href.split('/').pop()) || '');
    if (!name.endsWith('.json')) continue;
    const stem = name.substring(0, name.length - 5);
    const parts = stem.split('__');
    let deviceName = '', deviceId = '';
    if (parts.length >= 2) {
      deviceName = parts[0];
      deviceId = parts.slice(1).join('__');
    } else {
      deviceId = stem;
    }
    if (!deviceId) continue;
    if (seen.has(deviceId)) continue;
    seen.add(deviceId);
    const isSelf = deviceId === selfIdShort;
    list.push({ deviceId: deviceId, deviceName: deviceName || deviceId.substring(0, 8), fileName: name, href: href, isSelf: isSelf });
  }
  return { ok: true, devices: list };
}

async function webdavPullDevice(cfg, deviceId, fileName) {
  if (!cfg.url) return { ok: false, error: '未配置 WebDAV' };
  if (!fileName && !deviceId) return { ok: false, error: '设备 ID 为空' };
  const url = buildWebdavUrl(cfg, 'devices/' + (fileName || (deviceId + '.json')));
  const r = await webdavRequest(cfg, 'GET', url, '', {});
  if (!r.ok) return { ok: false, error: '下载失败（HTTP ' + r.status + '）：' + (r.error || '') };
  try {
    const payload = JSON.parse(r.body);
    return { ok: true, payload: payload };
  } catch (e) {
    return { ok: false, error: '解析失败：' + (e.message || String(e)) };
  }
}

async function performWebdavUpload(manual) {
  const cfg = readWebdavConfig();
  if (!cfg.url) return { ok: false, error: '未配置 WebDAV' };
  const r = await webdavUpload(cfg);
  if (!manual && !r.ok) console.warn('[webdav auto] upload failed:', r.error);
  return r;
}

// ── 局域网服务端 ──
let lanServer = null;
let lanServerPort = 0;
let lanServerToken = '';

function getLocalIps() {
  const result = [];
  try {
    const os = require('os');
    const ifaces = os.networkInterfaces();
    for (const name of Object.keys(ifaces)) {
      for (const it of ifaces[name]) {
        if (it && it.family === 'IPv4' && !it.internal) {
          result.push({ iface: name, address: it.address });
        }
      }
    }
  } catch (e) {}
  return result;
}

function readBody(req) {
  return new Promise((resolve) => {
    const chunks = [];
    let total = 0;
    const maxSize = 5 * 1024 * 1024;
    req.on('data', (c) => {
      total += c.length;
      if (total > maxSize) { try { req.destroy(); } catch (e) {} resolve(''); return; }
      chunks.push(c);
    });
    req.on('end', () => resolve(Buffer.concat(chunks).toString('utf8')));
    req.on('error', () => resolve(''));
  });
}

function lanSendJson(res, status, obj) {
  const body = JSON.stringify(obj);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(body),
    'Access-Control-Allow-Origin': '*'
  });
  res.end(body);
}

function lanCheckAuth(req) {
  if (!lanServerToken) return false;
  const auth = req.headers['authorization'] || '';
  return auth === 'Bearer ' + lanServerToken;
}

async function handleLanRequest(req, res) {
  const url = (req.url || '/').split('?')[0];
  const method = (req.method || 'GET').toUpperCase();
  if (method === 'OPTIONS') {
    res.writeHead(204, { 'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Methods': 'GET, POST, OPTIONS', 'Access-Control-Allow-Headers': 'Authorization, Content-Type' });
    res.end();
    return;
  }
  if (method === 'GET' && url === '/ping') {
    const d = getOrCreateDevice();
    lanSendJson(res, 200, { ok: true, deviceId: d.deviceId || '', deviceName: d.deviceName || '' });
    return;
  }
  if (method === 'POST' && url === '/auth') {
    const body = await readBody(req);
    let token = '';
    try { token = JSON.parse(body).token || ''; } catch (e) {}
    if (token && token === lanServerToken) {
      lanSendJson(res, 200, { ok: true });
    } else {
      lanSendJson(res, 401, { ok: false, error: '配对码不正确' });
    }
    return;
  }
  if (!lanCheckAuth(req)) {
    lanSendJson(res, 401, { ok: false, error: '未授权，请先完成配对' });
    return;
  }
  if (method === 'GET' && url === '/data') {
    lanSendJson(res, 200, { ok: true, payload: collectSyncPayload() });
    return;
  }
  if (method === 'POST' && url === '/data') {
    try {
      const body = await readBody(req);
      const payload = JSON.parse(body);
      const result = applySyncPayload(payload, 'merge', 'lan');
      sendToUi('lan:data-imported', result);
      if (result && result.ok && Array.isArray(result.conflicts) && result.conflicts.length > 0) {
        try {
          let srcIp = (req.socket && req.socket.remoteAddress) || '';
          if (srcIp.startsWith('::ffff:')) srcIp = srcIp.substring(7);
          const devList = readDevices();
          const dev = devList.find(d => d.host === srcIp);
          if (dev && dev.port && dev.token) {
            const single = readConflicts();
            if (single && Array.isArray(single.items) && single.items.length > 0) {
              await lanHttpRequest(dev.host, dev.port, 'POST', '/conflict-list', single, dev.token, 5000);
            }
          }
        } catch (e) {}
      }
      lanSendJson(res, 200, { ok: true, result: result });
    } catch (e) {
      lanSendJson(res, 400, { ok: false, error: e.message || '请求格式错误' });
    }
    return;
  }
  if (method === 'GET' && url === '/tabs') {
    lanSendJson(res, 200, { ok: true, tabs: tabs.map(tabSnapshot) });
    return;
  }
  if (method === 'POST' && url === '/tabs/close') {
    try {
      const body = await readBody(req);
      const obj = JSON.parse(body);
      const tabId = obj.tabId;
      if (typeof tabId !== 'number') { lanSendJson(res, 400, { ok: false, error: '缺少 tabId' }); return; }
      const exists = tabs.find(t => t.id === tabId);
      if (!exists) { lanSendJson(res, 404, { ok: false, error: '标签页不存在' }); return; }
      closeTab(tabId);
      lanSendJson(res, 200, { ok: true });
    } catch (e) {
      lanSendJson(res, 400, { ok: false, error: e.message || '请求格式错误' });
    }
    return;
  }
  if (method === 'POST' && url === '/conflict-list') {
    try {
      const body = await readBody(req);
      const obj = JSON.parse(body);
      if (!obj || typeof obj !== 'object' || !Array.isArray(obj.items)) {
        lanSendJson(res, 400, { ok: false, error: '冲突列表格式无效' });
        return;
      }
      const incomingId = typeof obj.id === 'number' ? obj.id : 0;
      const existing = readConflicts();
      const existingId = existing && typeof existing.id === 'number' ? existing.id : 0;
      if (incomingId && incomingId >= existingId) {
        const entry = {
          id: incomingId,
          source: obj.source || 'lan',
          createdAt: obj.createdAt || Date.now(),
          items: obj.items.map(it => {
            const origResolved = it && (it.resolved === 'local' || it.resolved === 'remote') ? it.resolved : null;
            const flippedResolved = origResolved === 'local' ? 'remote' : (origResolved === 'remote' ? 'local' : null);
            return {
              id: it && it.id ? String(it.id) : ('ci_' + Math.random().toString(36).substring(2, 8)),
              type: it && it.type ? it.type : '',
              key: it && it.key ? it.key : '',
              reason: it && it.reason ? it.reason : '',
              local: it && it.remote !== undefined ? it.remote : null,
              remote: it && it.local !== undefined ? it.local : null,
              resolved: flippedResolved
            };
          })
        };
        writeConflicts(entry);
        sendToUi('sync:conflicts-changed', entry);
      }
      lanSendJson(res, 200, { ok: true });
    } catch (e) {
      lanSendJson(res, 400, { ok: false, error: e.message || '请求格式错误' });
    }
    return;
  }
  if (method === 'POST' && url === '/peer-add') {
    try {
      const body = await readBody(req);
      const obj = JSON.parse(body);
      const peerId = obj.id;
      let peerHost = obj.host || '';
      let srcIp = (req.socket && req.socket.remoteAddress) || '';
      if (srcIp.startsWith('::ffff:')) srcIp = srcIp.substring(7);
      if (/^\d+\.\d+\.\d+\.\d+$/.test(srcIp)) peerHost = srcIp;
      const peerPort = obj.port;
      const peerToken = obj.token || '';
      if (!peerId || !peerHost || !peerPort || !peerToken) {
        lanSendJson(res, 400, { ok: false, error: '缺少必要字段' });
        return;
      }
      const self = getOrCreateDevice();
      if (peerId === self.deviceId) {
        lanSendJson(res, 200, { ok: true, skipped: true });
        return;
      }
      const list = readDevices();
      const idx = list.findIndex(d => d.id === peerId);
      const entry = {
        id: peerId,
        name: obj.name || ('设备-' + peerId.substring(0, 6)),
        host: peerHost,
        port: peerPort,
        token: peerToken,
        lastConnectedAt: Date.now()
      };
      if (idx >= 0) {
        const prev = list[idx];
        entry.autoSync = prev.autoSync !== false;
        list[idx] = entry;
      } else {
        entry.autoSync = true;
        list.push(entry);
      }
      writeDevices(list);
      lanSendJson(res, 200, { ok: true });
    } catch (e) {
      lanSendJson(res, 400, { ok: false, error: e.message || '请求格式错误' });
    }
    return;
  }
  lanSendJson(res, 404, { ok: false, error: '未知接口' });
}

function startLanServer(port) {
  if (lanServer) {
    return Promise.resolve({ ok: true, port: lanServerPort, token: lanServerToken, ips: getLocalIps() });
  }
  const cfg0 = readLanConfig();
  const actualPort = (typeof port === 'number' && port > 0 && port < 65536) ? port : cfg0.serverPort;
  return new Promise((resolve) => {
    try {
      const http = require('http');
      const srv = http.createServer((req, res) => {
        handleLanRequest(req, res).catch((e) => {
          try { lanSendJson(res, 500, { ok: false, error: e.message || '内部错误' }); } catch (err) {}
        });
      });
      srv.on('error', (e) => {
        lanServer = null;
        lanServerPort = 0;
        resolve({ ok: false, error: e.message || String(e) });
      });
      srv.listen(actualPort, '0.0.0.0', () => {
        lanServer = srv;
        lanServerPort = actualPort;
        const cfg = readLanConfig();
        if (!cfg.serverToken) {
          lanServerToken = randomHex(16);
          cfg.serverToken = lanServerToken;
        } else {
          lanServerToken = cfg.serverToken;
        }
        cfg.serverPort = actualPort;
        cfg.serverAutoStart = true;
        writeLanConfig(cfg);
        resolve({ ok: true, port: lanServerPort, token: lanServerToken, ips: getLocalIps() });
      });
    } catch (e) {
      resolve({ ok: false, error: e.message || String(e) });
    }
  });
}

function stopLanServer() {
  if (!lanServer) return Promise.resolve({ ok: true });
  return new Promise((resolve) => {
    try {
      lanServer.close(() => {
        lanServer = null;
        lanServerPort = 0;
        const cfg = readLanConfig();
        cfg.serverAutoStart = false;
        writeLanConfig(cfg);
        resolve({ ok: true });
      });
    } catch (e) {
      lanServer = null;
      lanServerPort = 0;
      const cfg = readLanConfig();
      cfg.serverAutoStart = false;
      writeLanConfig(cfg);
      resolve({ ok: false, error: e.message || String(e) });
    }
  });
}

function getLanServerStatus() {
  return {
    running: !!lanServer,
    port: lanServerPort,
    token: lanServerToken,
    ips: getLocalIps()
  };
}

// ── 局域网客户端 ──
function lanHttpRequest(host, port, method, path2, body, token, timeoutMs) {
  return new Promise((resolve) => {
    try {
      const http = require('http');
      const bodyStr = body ? JSON.stringify(body) : '';
      const headers = { 'User-Agent': 'PortableBrowser/0.4' };
      if (token) headers['Authorization'] = 'Bearer ' + token;
      if (bodyStr) {
        headers['Content-Type'] = 'application/json; charset=utf-8';
        headers['Content-Length'] = Buffer.byteLength(bodyStr);
      }
      const options = {
        method: method,
        hostname: host,
        port: port,
        path: path2,
        headers: headers,
        timeout: timeoutMs || 5000
      };
      const req = http.request(options, (res) => {
        const chunks = [];
        res.on('data', (c) => chunks.push(c));
        res.on('end', () => {
          const text = Buffer.concat(chunks).toString('utf8');
          let json = null;
          try { json = JSON.parse(text); } catch (e) {}
          resolve({ ok: res.statusCode >= 200 && res.statusCode < 300, status: res.statusCode, json: json, text: text });
        });
      });
      req.on('timeout', () => {
        try { req.destroy(); } catch (e) {}
        resolve({ ok: false, status: 0, error: '请求超时' });
      });
      req.on('error', (e) => {
        resolve({ ok: false, status: 0, error: e.message || String(e) });
      });
      if (bodyStr) req.write(bodyStr);
      req.end();
    } catch (e) {
      resolve({ ok: false, status: 0, error: e.message || String(e) });
    }
  });
}

async function lanPing(host, port) {
  const r = await lanHttpRequest(host, port, 'GET', '/ping', null, null, 3000);
  if (r.ok && r.json && r.json.ok) {
    return { ok: true, deviceId: r.json.deviceId || '', deviceName: r.json.deviceName || '' };
  }
  return { ok: false, error: r.error || ('HTTP ' + r.status) };
}

async function lanConnect(host, port, token) {
  if (!host || !port || !token) return { ok: false, error: '缺少 host / port / token' };
  const ping = await lanPing(host, port);
  if (!ping.ok) return { ok: false, error: '无法连接设备：' + (ping.error || '未知') };
  const auth = await lanHttpRequest(host, port, 'POST', '/auth', { token: token }, null, 3000);
  if (!auth.ok || !auth.json || !auth.json.ok) {
    return { ok: false, error: (auth.json && auth.json.error) || '配对码不正确' };
  }
  const list = readDevices();
  const idx = list.findIndex(d => d.id === ping.deviceId);
  const entry = {
    id: ping.deviceId,
    name: ping.deviceName || ('设备-' + ping.deviceId.substring(0, 6)),
    host: host,
    port: port,
    token: token,
    lastConnectedAt: Date.now()
  };
  if (idx >= 0) {
    entry.autoSync = list[idx].autoSync !== false;
    list[idx] = entry;
  } else {
    entry.autoSync = true;
    list.push(entry);
  }
  writeDevices(list);
  let reversePaired = false;
  let reverseError = '';
  try {
    if (lanServer && lanServerPort && lanServerToken) {
      const self = getOrCreateDevice();
      const ips = getLocalIps();
      const myHost = ips.length > 0 ? ips[0].address : '';
      if (myHost) {
        const peerBody = {
          id: self.deviceId,
          name: self.deviceName || 'Win',
          host: myHost,
          port: lanServerPort,
          token: lanServerToken
        };
        const rr = await lanHttpRequest(host, port, 'POST', '/peer-add', peerBody, token, 5000);
        if (rr.ok && rr.json && rr.json.ok) {
          reversePaired = true;
        } else {
          reverseError = (rr.json && rr.json.error) || rr.error || ('HTTP ' + rr.status);
        }
      } else {
        reverseError = '未找到本机 IP';
      }
    } else {
      reverseError = '本机局域网同步未启用，对方无法反连';
    }
  } catch (e) {
    reverseError = e.message || String(e);
  }
  return { ok: true, device: entry, reversePaired: reversePaired, reverseError: reverseError };
}

async function lanPullData(deviceId) {
  const r = await lanRequestDevice(deviceId, 'GET', '/data', null, 8000);
  if (!r.ok || !r.json || !r.json.ok) return { ok: false, error: (r.json && r.json.error) || (r.error || ('HTTP ' + r.status)) };
  return { ok: true, payload: r.json.payload };
}

async function lanPushData(deviceId) {
  const payload = collectSyncPayload();
  const r = await lanRequestDevice(deviceId, 'POST', '/data', payload, 15000);
  if (!r.ok || !r.json || !r.json.ok) return { ok: false, error: (r.json && r.json.error) || (r.error || ('HTTP ' + r.status)) };
  return { ok: true, result: r.json.result };
}

async function lanGetTabs(deviceId) {
  const r = await lanRequestDevice(deviceId, 'GET', '/tabs', null, 5000);
  if (!r.ok || !r.json || !r.json.ok) return { ok: false, error: (r.json && r.json.error) || (r.error || ('HTTP ' + r.status)) };
  return { ok: true, tabs: r.json.tabs || [] };
}

async function lanPushConflictList(deviceId) {
  const single = readConflicts();
  if (!single || !Array.isArray(single.items) || single.items.length === 0) {
    return { ok: true, skipped: true };
  }
  const r = await lanRequestDevice(deviceId, 'POST', '/conflict-list', single, 5000);
  if (!r.ok || !r.json || !r.json.ok) {
    return { ok: false, error: (r.json && r.json.error) || (r.error || ('HTTP ' + r.status)) };
  }
  return { ok: true };
}

async function lanCloseTab(deviceId, tabId) {
  const r = await lanRequestDevice(deviceId, 'POST', '/tabs/close', { tabId: tabId }, 5000);
  if (!r.ok || !r.json || !r.json.ok) return { ok: false, error: (r.json && r.json.error) || (r.error || ('HTTP ' + r.status)) };
  return { ok: true };
}

async function lanRequestDevice(deviceId, method, path2, body, timeoutMs) {
  const list = readDevices();
  const dev = list.find(d => d.id === deviceId);
  if (!dev) return { ok: false, status: 0, error: '设备未配对', json: null };
  const targets = [];
  if (dev.host && dev.port) targets.push({ host: dev.host, port: dev.port });
  if (Array.isArray(dev.altHosts)) {
    for (const alt of dev.altHosts) {
      if (alt && alt.host && alt.port) targets.push({ host: alt.host, port: alt.port });
    }
  }
  if (targets.length === 0) return { ok: false, status: 0, error: '设备无地址', json: null };
  const timeout = timeoutMs || 5000;
  let lastErr = '';
  for (let i = 0; i < targets.length; i++) {
    const t = targets[i];
    try {
      const r = await lanHttpRequest(t.host, t.port, method, path2, body, dev.token, timeout);
      if (r.status !== 0) return r;
      lastErr = r.error || '网络错误';
    } catch (e) {
      lastErr = e.message || String(e);
    }
  }
  return { ok: false, status: 0, error: lastErr || '所有地址都无法连接', json: null };
}

function lanListDevices() {
  return readDevices();
}

function lanRemoveDevice(deviceId) {
  const list = readDevices();
  const newList = list.filter(d => d.id !== deviceId);
  writeDevices(newList);
  return newList;
}

function lanUpdateDevice(deviceId, patch) {
  const list = readDevices();
  let changed = false;
  for (const d of list) {
    if (d.id === deviceId) {
      if (patch && typeof patch.name === 'string' && patch.name.trim()) d.name = patch.name.trim();
      if (patch && typeof patch.host === 'string' && patch.host.trim()) d.host = patch.host.trim();
      if (patch && patch.port !== undefined) { const p = parseInt(patch.port, 10); if (p > 0 && p < 65536) d.port = p; }
      if (patch && typeof patch.token === 'string') d.token = patch.token;
      if (patch && Array.isArray(patch.altHosts)) {
        d.altHosts = patch.altHosts.filter(a => a && a.host && a.port).map(a => ({
          host: String(a.host).trim(),
          port: parseInt(a.port, 10) || 0
        })).filter(a => a.host && a.port > 0 && a.port < 65536);
      }
      changed = true;
      break;
    }
  }
  if (changed) writeDevices(list);
  return list;
}

function lanUpdateDeviceAutoSync(deviceId, autoSync) {
  const list = readDevices();
  let changed = false;
  for (const d of list) {
    if (d.id === deviceId) { d.autoSync = !!autoSync; changed = true; break; }
  }
  if (changed) writeDevices(list);
  return list;
}

async function onLanAutoPush() {
  try {
    const list = readDevices();
    if (!list.length) return;
    const payload = collectSyncPayload();
    for (const dev of list) {
      if (dev.autoSync === false) continue;
      const r = await lanHttpRequest(dev.host, dev.port, 'POST', '/data', payload, dev.token, 15000);
      if (!r.ok || !r.json || !r.json.ok) {
        console.warn('[lan auto] push to ' + (dev.name || dev.id) + ' failed: ' + ((r.json && r.json.error) || r.error || ('HTTP ' + r.status)));
      }
    }
  } catch (e) {
    console.warn('[lan auto] error', e);
  }
}

function performWebdavUploadSync() {
  const cfg = readWebdavConfig();
  if (!cfg.url) return;
  webdavUpload(cfg).then(r => {
    if (!r.ok) console.warn('[webdav exit] upload failed:', r.error);
  }).catch(e => console.warn('[webdav exit] upload error:', e));
}

const conflictsPath = path.join(userDataDir, 'conflicts.json');

function getResolvedKeyTags() {
  const single = readConflicts();
  if (!single || !Array.isArray(single.items)) return [];
  const out = [];
  for (const it of single.items) {
    if (it && (it.resolved === 'local' || it.resolved === 'remote') && it.type && it.key) {
      out.push(it.type + '::' + it.key);
    }
  }
  return out;
}

function readConflicts() {
  const data = readJsonSafe(conflictsPath, null);
  if (data && typeof data === 'object' && !Array.isArray(data) && Array.isArray(data.items) && data.id) {
    return data;
  }
  if (Array.isArray(data) && data.length > 0) {
    const first = data[0];
    if (first && typeof first === 'object' && Array.isArray(first.items)) return first;
  }
  return null;
}
function writeConflicts(single) {
  if (!single) {
    try { fs.unlinkSync(conflictsPath); } catch (e) {}
    return true;
  }
  return writeJsonSafe(conflictsPath, single);
}
function getConflictsForIpc() {
  const single = readConflicts();
  return single ? [single] : [];
}

function pruneResolvedConflicts() {
  const single = readConflicts();
  if (!single) return [];
  const items = Array.isArray(single.items) ? single.items : [];
  for (const it of items) {
    if (it.resolved && it.localBackup) delete it.localBackup;
  }
  const remaining = items.filter(it => !it.resolved);
  if (remaining.length === 0) {
    writeConflicts(null);
    return [];
  }
  single.items = remaining;
  writeConflicts(single);
  return [single];
}

function compareBookmark(local, remote) {
  const l = { title: local.title || '', parentId: local.parentId || '', tags: Array.isArray(local.tags) ? local.tags.slice().sort() : [] };
  const r = { title: remote.title || '', parentId: remote.parentId || '', tags: Array.isArray(remote.tags) ? remote.tags.slice().sort() : [] };
  const diffs = [];
  if (l.title !== r.title) diffs.push('title');
  if (l.parentId !== r.parentId) diffs.push('parentId');
  if (JSON.stringify(l.tags) !== JSON.stringify(r.tags)) diffs.push('tags');
  return diffs;
}

function compareHistory(local, remote) {
  const l = { title: local.title || '', visitedAt: local.visitedAt || 0 };
  const r = { title: remote.title || '', visitedAt: remote.visitedAt || 0 };
  const diffs = [];
  if (l.title !== r.title) diffs.push('title');
  if (l.visitedAt !== r.visitedAt) diffs.push('visitedAt');
  return diffs;
}

function extractBookmarkOrder(list) {
  const groups = {};
  for (const item of list) {
    const pid = item.parentId || '';
    if (!groups[pid]) groups[pid] = [];
    groups[pid].push(item.id);
  }
  return groups;
}

function isOrderDifferent(a, b) {
  if (a.length !== b.length) return true;
  for (let i = 0; i < a.length; i++) {
    if (a[i] !== b[i]) return true;
  }
  return false;
}

function detectOrderConflict(localList, remoteList) {
  const lo = extractBookmarkOrder(localList);
  const ro = extractBookmarkOrder(remoteList);
  const allParents = new Set([...Object.keys(lo), ...Object.keys(ro)]);
  for (const pid of allParents) {
    const lArr = lo[pid] || [];
    const rArr = ro[pid] || [];
    if (lArr.length < 2 || rArr.length < 2) continue;
    const rSet = new Set(rArr);
    const lSet = new Set(lArr);
    const lCommon = lArr.filter(id => rSet.has(id));
    const rCommon = rArr.filter(id => lSet.has(id));
    if (lCommon.length >= 2 && isOrderDifferent(lCommon, rCommon)) return true;
  }
  return false;
}

function applyBookmarkOrder(list, orderMap) {
  const groups = {};
  for (const item of list) {
    const pid = item.parentId || '';
    if (!groups[pid]) groups[pid] = [];
    groups[pid].push(item);
  }
  const result = [];
  const rootOrder = orderMap[''] || [];
  const rootItems = groups[''] || [];
  const rootUsed = new Set();
  for (const id of rootOrder) {
    const it = rootItems.find(x => x.id === id);
    if (it) { result.push(it); rootUsed.add(id); }
  }
  for (const it of rootItems) {
    if (!rootUsed.has(it.id)) result.push(it);
  }
  for (const pid of Object.keys(groups)) {
    if (pid === '') continue;
    const order = orderMap[pid] || [];
    const items = groups[pid];
    const used = new Set();
    for (const id of order) {
      const it = items.find(x => x.id === id);
      if (it) { result.push(it); used.add(id); }
    }
    for (const it of items) {
      if (!used.has(it.id)) result.push(it);
    }
  }
  return result;
}

function mergeBookmarks(localList, remoteList, resolvedSet) {
  resolvedSet = resolvedSet || new Set();
  const result = localList.slice();
  const conflicts = [];
  const byUrl = new Map();
  for (const b of localList) if (b.type === 'bookmark' && b.url) byUrl.set(b.url, b);
  for (const rb of remoteList) {
    if (rb.type !== 'bookmark' || !rb.url) continue;
    const lb = byUrl.get(rb.url);
    if (!lb) {
      result.push(rb);
      continue;
    }
    const diffs = compareBookmark(lb, rb);
    if (diffs.length > 0) {
      if (resolvedSet.has('bookmark::' + rb.url)) {
        const idx = result.findIndex(x => x.type === 'bookmark' && x.url === rb.url);
        if (idx >= 0) result[idx] = rb;
        byUrl.set(rb.url, rb);
      } else {
        conflicts.push({
          type: 'bookmark',
          key: rb.url,
          reason: diffs.join(', '),
          local: lb,
          remote: rb
        });
      }
    }
  }
  const remoteFolders = remoteList.filter(x => x.type === 'folder');
  const localIds = new Set(localList.map(x => x.id));
  for (const rf of remoteFolders) {
    if (!localIds.has(rf.id)) result.push(rf);
  }
  try {
    if (resolvedSet.has('bookmark-order::__bookmark_order__')) {
      try {
        const reordered = applyBookmarkOrder(result, extractBookmarkOrder(remoteList));
        result.splice(0, result.length, ...reordered);
      } catch (e) {}
    } else if (detectOrderConflict(localList, remoteList)) {
      conflicts.push({
        type: 'bookmark-order',
        key: '__bookmark_order__',
        reason: '书签排序不一致',
        local: { order: extractBookmarkOrder(localList) },
        remote: { order: extractBookmarkOrder(remoteList) }
      });
    }
  } catch (e) {}
  return { merged: result, conflicts };
}

function mergeHistory(localList, remoteList, resolvedSet) {
  resolvedSet = resolvedSet || new Set();
  const result = localList.slice();
  const conflicts = [];
  const byKey = new Map();
  for (const h of localList) {
    const key = (h.url || '') + '|' + String(h.visitedAt || 0);
    byKey.set(key, h);
  }
  for (const rh of remoteList) {
    const key = (rh.url || '') + '|' + String(rh.visitedAt || 0);
    const lh = byKey.get(key);
    if (!lh) {
      result.push(rh);
      continue;
    }
    const diffs = compareHistory(lh, rh);
    if (diffs.length > 0) {
      if (resolvedSet.has('history::' + key)) {
        const idx = result.findIndex(h => ((h.url || '') + '|' + (h.visitedAt || 0)) === key);
        if (idx >= 0) result[idx] = rh;
      } else {
        conflicts.push({
          type: 'history',
          key: key,
          reason: diffs.join(', '),
          local: lh,
          remote: rh
        });
      }
    }
  }
  return { merged: result, conflicts };
}

function mergeSettings(local, remote) {
  const diffs = [];
  const keys = ['rate', 'blockSize', 'scrollRatio'];
  for (const k of keys) {
    if (String(local[k] ?? '') !== String(remote[k] ?? '')) {
      diffs.push(k);
      try { console.log('[mergeSettings] diff ' + k + ': local=' + String(local[k] ?? '') + ' remote=' + String(remote[k] ?? '')); } catch (e) {}
    }
  }
  if (diffs.length === 0) return { merged: local, conflicts: [] };
  return {
    merged: local,
    conflicts: [{
      type: 'settings',
      key: 'settings',
      reason: diffs.join(', '),
      local: local,
      remote: remote
    }]
  };
}

function autoCleanResolvedConflicts() {
  try {
    const single = readConflicts();
    const existing = single ? [single] : [];
    if (!existing.length) return;
    const curBm = readBookmarks();
    const curHist = loadHistory();
    const curSett = readSettings();
    const newList = [];
    for (const entry of existing) {
      const items = Array.isArray(entry.items) ? entry.items : [];
      const remaining = [];
      for (const item of items) {
        if (item.resolved) { remaining.push(item); continue; }
        let consistent = false;
        if (item.type === 'bookmark' && item.remote) {
          const cur = curBm.find(b => b.type === 'bookmark' && b.url === item.key);
          if (cur) {
            const rTags = Array.isArray(item.remote.tags) ? item.remote.tags.slice().sort() : [];
            const cTags = Array.isArray(cur.tags) ? cur.tags.slice().sort() : [];
            if ((item.remote.title || '') === (cur.title || '') &&
                (item.remote.parentId || '') === (cur.parentId || '') &&
                JSON.stringify(rTags) === JSON.stringify(cTags)) consistent = true;
          }
        } else if (item.type === 'history' && item.remote) {
          const cur = curHist.find(h => ((h.url || '') + '|' + (h.visitedAt || 0)) === item.key);
          if (cur && (cur.title || '') === (item.remote.title || '')) consistent = true;
        } else if (item.type === 'settings' && item.remote) {
          const keys = ['rate', 'blockSize', 'scrollRatio'];
          let all = true;
          for (const k of keys) if (String(curSett[k] ?? '') !== String(item.remote[k] ?? '')) { all = false; break; }
          if (all) consistent = true;
        } else if (item.type === 'bookmark-order') {
          const rOrder = (item.remote && item.remote.order) || {};
          const cOrder = extractBookmarkOrder(curBm);
          let allSame = true;
          for (const pid of Object.keys(rOrder)) {
            const rIds = rOrder[pid] || [];
            const cIds = cOrder[pid] || [];
            const rSet = new Set(rIds);
            const cSet = new Set(cIds);
            const rCommon = rIds.filter(id => cSet.has(id));
            const cCommon = cIds.filter(id => rSet.has(id));
            if (JSON.stringify(rCommon) !== JSON.stringify(cCommon)) { allSame = false; break; }
          }
          if (allSame) consistent = true;
        }
        if (!consistent) remaining.push(item);
      }
      if (remaining.length > 0) { entry.items = remaining; newList.push(entry); }
    }
    writeConflicts(newList.length > 0 ? newList[0] : null);
  } catch (e) {}
}

function applySyncPayload(payload, mode, source) {
  if (!payload || typeof payload !== 'object' || !payload.data) {
    return { ok: false, error: '导入数据格式无效' };
  }
  const data = payload.data;
  const incomingBookmarks = Array.isArray(data.bookmarks) ? data.bookmarks : [];
  const incomingHistory = Array.isArray(data.history) ? data.history : [];
  const incomingSettings = data.settings && typeof data.settings === 'object' ? data.settings : {};
  const localBookmarks = readBookmarks();
  const localHistory = loadHistory();
  const localSettings = readSettings();
  if (mode === 'overwrite') {
    console.log('[import] overwrite mode: bookmarks=' + incomingBookmarks.length + ' history=' + incomingHistory.length);
    writeBookmarks(incomingBookmarks);
    historyCache = incomingHistory.slice();
    scheduleHistoryWrite();
    const curSett = readSettings();
    const mergedSett = Object.assign({}, curSett, incomingSettings, { voiceName: curSett.voiceName || '' });
    writeSettings(mergedSett);
    loadTtsOptions();
    return { ok: true, mode: 'overwrite', stats: {
      bookmarks: incomingBookmarks.length,
      history: incomingHistory.length
    }, conflicts: [] };
  }
  console.log('[import] merge mode: localBm=' + localBookmarks.length + ' incBm=' + incomingBookmarks.length);
  const resolvedSet = new Set();
  if (Array.isArray(payload.resolvedKeys)) {
    for (const tag of payload.resolvedKeys) if (typeof tag === 'string') resolvedSet.add(tag);
  }
  const bm = mergeBookmarks(localBookmarks, incomingBookmarks, resolvedSet);
  const hist = mergeHistory(localHistory, incomingHistory, resolvedSet);
  const sett = mergeSettings(localSettings, incomingSettings);
  console.log('[import] merge result: mergedBm=' + bm.merged.length);
  writeBookmarks(bm.merged);
  historyCache = hist.merged;
  scheduleHistoryWrite();
  try { autoCleanResolvedConflicts(); } catch (e) {}
  if (resolvedSet.size > 0) {
    try {
      const single0 = readConflicts();
      if (single0 && Array.isArray(single0.items)) {
        const remaining0 = single0.items.filter(it => {
          const tag = (it.type || '') + '::' + (it.key || '');
          return !resolvedSet.has(tag);
        });
        if (remaining0.length === 0) {
          writeConflicts(null);
        } else if (remaining0.length !== single0.items.length) {
          single0.items = remaining0;
          writeConflicts(single0);
        }
      }
    } catch (e) {}
  }
  const allConflicts = [].concat(bm.conflicts, hist.conflicts, sett.conflicts);
  const bmLenChanged = bm.merged.length !== localBookmarks.length;
  const histLenChanged = hist.merged.length !== localHistory.length;
  if (bmLenChanged || histLenChanged) {
    try { markSyncDirty(); } catch (e) {}
  }
  if (allConflicts.length > 0) {
    const entry = {
      id: Date.now(),
      source: source || 'unknown',
      createdAt: Date.now(),
      items: allConflicts.map(c => ({
        id: 'ci_' + Math.random().toString(36).substring(2, 8),
        type: c.type,
        key: c.key,
        reason: c.reason,
        local: c.local,
        remote: c.remote,
        resolved: null
      }))
    };
    writeConflicts(entry);
  }
  return { ok: true, mode: 'merge', stats: {
    bookmarks: bm.merged.length,
    history: hist.merged.length
  }, conflicts: allConflicts.map(c => ({ type: c.type, key: c.key, reason: c.reason })) };
}

function markSyncDirty() {
  const webdav = readWebdavConfig();
  const lanCfg = readLanConfig();
  const webdavEnabled = !!webdav.autoSync && !!webdav.url;
  const lanEnabled = readDevices().some(d => d.autoSync !== false);
  if (!webdavEnabled && !lanEnabled) return;
  if (syncDirtyTimer) clearTimeout(syncDirtyTimer);
  syncDirtyTimer = setTimeout(() => {
    syncDirtyTimer = null;
    if (webdavEnabled) onAutoSyncTick();
    if (lanEnabled && typeof onLanAutoPush === 'function') onLanAutoPush();
  }, 30 * 1000);
}

function startPeriodicSync() {
  if (periodicSyncTimer) clearInterval(periodicSyncTimer);
  const cfg = readWebdavConfig();
  if (!cfg.autoSync || !cfg.url) { periodicSyncTimer = null; return; }
  periodicSyncTimer = setInterval(onAutoSyncTick, 10 * 60 * 1000);
}

function onAutoSyncTick() {
  const cfg = readWebdavConfig();
  if (!cfg.autoSync || !cfg.url) return;
  try {
    if (typeof performWebdavUpload === 'function') performWebdavUpload(false);
  } catch (e) {}
}

function triggerExitBackup() {
  const cfg = readWebdavConfig();
  if (!cfg.url) return;
  try {
    if (typeof performWebdavUploadSync === 'function') performWebdavUploadSync();
  } catch (e) {}
}

startPeriodicSync();

function loadTtsOptions() {
  const saved = readSettings();
  if (!saved || typeof saved !== 'object') return;
  if (typeof saved.voiceName === 'string') ttsOptions.voiceName = saved.voiceName;
  if (saved.rate !== undefined) ttsOptions.rate = Math.max(0.5, Math.min(2, parseFloat(saved.rate) || 1));
  if (saved.blockSize !== undefined) ttsOptions.blockSize = Math.max(20, Math.min(500, parseInt(saved.blockSize) || 80));
  if (saved.scrollRatio !== undefined) ttsOptions.scrollRatio = Math.max(0, Math.min(1, parseFloat(saved.scrollRatio) || 0.35));
}
function persistTtsOptions() {
  const all = readSettings();
  all.voiceName = ttsOptions.voiceName;
  all.rate = ttsOptions.rate;
  all.blockSize = ttsOptions.blockSize;
  all.scrollRatio = ttsOptions.scrollRatio;
  writeSettings(all);
}

// ── 窗口与视图 ──
// 架构：主窗口 webContents 不加载内容，全部由两个 WebContentsView 承载：
//   webView (每个标签一个)：y = TOP_UI_HEIGHT 到底部，承载网页
//   uiView (全局唯一)：y = 0 到 currentUiHeight，承载浏览器 UI + 弹层
// uiView 始终添加在最后，保证在最上层，弹层可以盖住网页。
const TOP_UI_HEIGHT = 80;

let mainWindow = null;
let uiView = null;
let tabs = [];
let activeTabId = null;
let nextTabId = 1;
let currentUiHeight = TOP_UI_HEIGHT;
let closedTabs = [];
let nextClosedTabId = 1;
const MAX_CLOSED_TABS = 30;
const CLOSED_TAB_TTL_MS = 30 * 24 * 60 * 60 * 1000;

const historyPath = path.join(userDataDir, 'history.json');
let historyCache = null;
let historyNextId = 1;
let historyWriteTimer = null;
let historyDirty = false;

function getValidClosedTabs() {
  const now = Date.now();
  return closedTabs.filter(t => (now - (t.closedAt || 0)) < CLOSED_TAB_TTL_MS);
}

function loadHistory() {
  if (historyCache !== null) return historyCache;
  try {
    const data = JSON.parse(fs.readFileSync(historyPath, 'utf8'));
    if (Array.isArray(data)) {
      historyCache = data;
      let maxId = 0;
      for (const e of data) { if (typeof e.id === 'number' && e.id > maxId) maxId = e.id; }
      historyNextId = maxId + 1;
    } else {
      historyCache = [];
    }
  } catch (e) {
    historyCache = [];
  }
  return historyCache;
}

function scheduleHistoryWrite() {
  historyDirty = true;
  if (historyWriteTimer) return;
  historyWriteTimer = setTimeout(() => {
    historyWriteTimer = null;
    if (!historyDirty) return;
    historyDirty = false;
    try { fs.writeFileSync(historyPath, JSON.stringify(historyCache || []), 'utf8'); } catch (e) {}
  }, 800);
}

function updateLastHistoryTitle(url, title) {
  if (!url || !title) return;
  const list = loadHistory();
  for (let i = list.length - 1; i >= 0; i--) {
    const e = list[i];
    if (e.url === url) {
      if (e.title !== title) { e.title = title; scheduleHistoryWrite(); }
      return;
    }
  }
}

function recordVisit(url, title) {
  if (!url || url === 'about:blank') return;
  if (url.startsWith('file:///android_asset') || url.startsWith('devtools://')) return;
  const list = loadHistory();
  const now = Date.now();
  const last = list[list.length - 1];
  if (last && last.url === url && (now - (last.visitedAt || 0)) < 5 * 60 * 1000) {
    last.visitedAt = now;
    if (title) last.title = title;
    scheduleHistoryWrite();
    return;
  }
  list.push({ id: historyNextId++, url: url, title: title || '', visitedAt: now });
  scheduleHistoryWrite();
}

function deleteHistoryEntry(id) {
  const list = loadHistory();
  const idx = list.findIndex(e => e.id === id);
  if (idx >= 0) { list.splice(idx, 1); scheduleHistoryWrite(); }
  return list;
}

function deleteHistoryBefore(timestamp) {
  const list = loadHistory();
  const newList = list.filter(e => (e.visitedAt || 0) >= timestamp);
  historyCache = newList;
  scheduleHistoryWrite();
  return newList;
}

function getHistorySize() {
  try { return fs.statSync(historyPath).size; } catch (e) { return 0; }
}
let ttsOptions = { voiceName: '', rate: 1, blockSize: 80, scrollRatio: 0.35 };
loadTtsOptions();
let ttsVoices = [];
let ttsBarView = null;
let ttsBarHeight = 0;
const TTS_BAR_FULL_HEIGHT = 28;

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1200,
    height: 800,
    minWidth: 800,
    minHeight: 600,
    titleBarStyle: 'hidden',
    backgroundColor: '#f5f6f7'
  });

  uiView = new WebContentsView({
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: false
    }
  });
  uiView.webContents.loadFile(resolveUiPath());
  if (typeof uiView.setBackgroundColor === 'function') {
    uiView.setBackgroundColor('#00000000');
  }
  mainWindow.contentView.addChildView(uiView);
  attachShortcutHandler(uiView.webContents);

  uiView.webContents.on('console-message', (e, level, message) => {
    pushWinLog('[ui]', message);
  });

  // 底部朗读状态条：独立于 UI 层，只在朗读激活时出现
  ttsBarView = new WebContentsView({
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: false
    }
  });
  ttsBarView.webContents.loadFile(path.join(path.dirname(resolveUiPath()), 'tts-bar.html'));
  if (typeof ttsBarView.setBackgroundColor === 'function') {
    ttsBarView.setBackgroundColor('#e8f1fb');
  }
  ttsBarView.setVisible(false);
  mainWindow.contentView.addChildView(ttsBarView);

  mainWindow.on('resize', () => layoutViews());
  mainWindow.on('maximize', () => layoutViews());
  mainWindow.on('unmaximize', () => layoutViews());

  mainWindow.on('close', () => {
    saveTabsStateSync(false);
    triggerExitBackup();
  });

  mainWindow.on('closed', () => {
    mainWindow = null;
    uiView = null;
    tabs = [];
    activeTabId = null;
  });

  uiView.webContents.on('did-finish-load', () => {
    if (tabs.length > 0) return;
    const saved = loadTabsState();
    if (saved && saved.tabs && saved.tabs.length > 0) {
      if (typeof saved.nextTabId === 'number' && saved.nextTabId > 0) nextTabId = saved.nextTabId;
      saved.tabs.forEach(t => {
        const opt = { deferLoad: true, title: t.title || '' };
        if (typeof t.id === 'number' && t.id > 0) opt.id = t.id;
        createTab(t.url || '', opt);
      });
      const idx = (typeof saved.activeIndex === 'number' && saved.activeIndex >= 0 && saved.activeIndex < tabs.length) ? saved.activeIndex : 0;
      if (tabs[idx]) switchTab(tabs[idx].id);
    } else {
      createTab('');
    }
  });

  attachShortcutHandler(mainWindow.webContents);
}

function layoutViews() {
  if (!mainWindow) return;
  const [w, h] = mainWindow.getContentSize();
  const barH = ttsBarHeight;
  const webBottom = Math.max(TOP_UI_HEIGHT, h - barH);

  const tab = tabs.find(t => t.id === activeTabId);
  if (tab && tab.view) {
    tab.view.setBounds({ x: 0, y: TOP_UI_HEIGHT, width: w, height: Math.max(0, webBottom - TOP_UI_HEIGHT) });
  }

  if (uiView) {
    uiView.setBounds({ x: 0, y: 0, width: w, height: Math.min(currentUiHeight, h) });
  }

  if (ttsBarView) {
    if (barH > 0) {
      ttsBarView.setVisible(true);
      ttsBarView.setBounds({ x: 0, y: h - barH, width: w, height: barH });
    } else {
      ttsBarView.setVisible(false);
      ttsBarView.setBounds({ x: 0, y: h, width: w, height: 0 });
    }
  }
}

function setUiHeight(h) {
  currentUiHeight = Math.max(TOP_UI_HEIGHT, Math.min(h, 2000));
  layoutViews();
  return currentUiHeight;
}

function setTtsBarHeight(h) {
  const next = h > 0 ? TTS_BAR_FULL_HEIGHT : 0;
  if (next === ttsBarHeight) return;
  ttsBarHeight = next;
  layoutViews();
}

function sendToTtsBar(channel, payload) {
  if (!ttsBarView || ttsBarView.webContents.isDestroyed()) return;
  try { ttsBarView.webContents.send(channel, payload); } catch (e) {}
}

function sendToUi(channel, payload) {
  if (!uiView || uiView.webContents.isDestroyed()) return;
  try { uiView.webContents.send(channel, payload); } catch (e) {}
}

function tabSnapshot(t) {
  const u = (t.pendingUrl && t.pendingUrl !== 'about:blank') ? t.pendingUrl : (t.url || '');
  return { id: t.id, title: t.title || '新标签页', url: u, active: t.id === activeTabId };
}

function notifyTabs() {
  sendToUi('tabs:updated', tabs.map(tabSnapshot));
}

function notifyNavState() {
  const tab = tabs.find(t => t.id === activeTabId);
  if (!tab) {
    sendToUi('tab:nav-state', { canGoBack: false, canGoForward: false, loading: false });
    return;
  }
  const wc = tab.view.webContents;
  sendToUi('tab:nav-state', {
    canGoBack: wc.canGoBack(),
    canGoForward: wc.canGoForward(),
    loading: wc.isLoading()
  });
}

function notifyProgress(state, tabId) {
  sendToUi('tab:progress', { state, tabId });
}

function reopenClosedTab(id) {
  const valid = getValidClosedTabs();
  let target;
  if (typeof id === 'number' && id > 0) {
    target = valid.find(t => t.id === id);
  } else {
    target = valid[valid.length - 1];
  }
  if (!target) return false;
  const idx = closedTabs.indexOf(target);
  if (idx >= 0) closedTabs.splice(idx, 1);
  createTab(target.url);
  if (uiView) { try { uiView.webContents.focus(); } catch (e) {} }
  return true;
}

function attachShortcutHandler(wc) {
  wc.on('before-input-event', (event, input) => {
    if (input.type !== 'keyDown') return;
    const ctrl = input.control || input.meta;
    const alt = input.alt;
    const key = (input.key || '').toLowerCase();
    let handled = false;

    if (ctrl && input.shift && !alt && key === 't') {
      reopenClosedTab();
      handled = true;
    } else if (ctrl && !input.shift && !alt && /^[1-9]$/.test(key)) {
      const n = parseInt(key, 10);
      if (tabs.length >= n) switchTab(tabs[n - 1].id);
      handled = true;
    } else if (ctrl && !input.shift && !alt && key === 't') {
      createTab('');
      if (uiView) { try { uiView.webContents.focus(); } catch (e) {} }
      sendToUi('shortcut:focus-address');
      handled = true;
    } else if (ctrl && !input.shift && !alt && key === 'w') {
      if (activeTabId !== null) {
        const r = closeTab(activeTabId);
        if (r && r.needConfirm) sendToUi('shortcut:close-tab-confirm', { tabId: activeTabId, link: r.link });
      }
      handled = true;
    } else if (ctrl && !input.shift && !alt && key === 'l') {
      if (uiView) { try { uiView.webContents.focus(); } catch (e) {} }
      sendToUi('shortcut:focus-address');
      handled = true;
    } else if (ctrl && !input.shift && !alt && (key === 'r' || key === 'f5')) {
      const tab = tabs.find(t => t.id === activeTabId);
      if (tab) tab.view.webContents.reload();
      handled = true;
    } else if (ctrl && key === 'tab') {
      if (tabs.length >= 2) {
        const idx = tabs.findIndex(t => t.id === activeTabId);
        let next = input.shift ? idx - 1 : idx + 1;
        if (next < 0) next = tabs.length - 1;
        if (next >= tabs.length) next = 0;
        switchTab(tabs[next].id);
      }
      handled = true;
    } else if (alt && key === 'arrowleft') {
      const tab = tabs.find(t => t.id === activeTabId);
      if (tab && tab.view.webContents.canGoBack()) tab.view.webContents.goBack();
      handled = true;
    } else if (alt && key === 'arrowright') {
      const tab = tabs.find(t => t.id === activeTabId);
      if (tab && tab.view.webContents.canGoForward()) tab.view.webContents.goForward();
      handled = true;
    }

    if (handled) event.preventDefault();
  });
}

function createTab(url, options) {
  const deferLoad = options && options.deferLoad;
  const background = options && options.background;
  const initialTitle = (options && options.title) || '新标签页';
  const explicitId = options && typeof options.id === 'number' && options.id > 0 ? options.id : 0;
  // 从无标签状态恢复时，把 uiView 高度收回顶栏，让网页层正常显示
  if (tabs.length === 0) {
    setUiHeight(TOP_UI_HEIGHT);
  }
  const id = explicitId > 0 ? explicitId : nextTabId++;
  if (explicitId >= nextTabId) nextTabId = explicitId + 1;
  const view = new WebContentsView({
    webPreferences: {
      preload: path.join(__dirname, 'web-preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: false
    }
  });

  // 保证 uiView 在最上层：先移除 uiView，添加新 web view，再重新添加 uiView
  if (uiView && mainWindow) {
    try { mainWindow.contentView.removeChildView(uiView); } catch (e) {}
    if (ttsBarView) { try { mainWindow.contentView.removeChildView(ttsBarView); } catch (e) {} }
    mainWindow.contentView.addChildView(view);
    mainWindow.contentView.addChildView(uiView);
    if (ttsBarView) mainWindow.contentView.addChildView(ttsBarView);
  } else {
    mainWindow.contentView.addChildView(view);
  }

  const tab = { id, view, title: initialTitle, url: deferLoad ? 'about:blank' : (url || ''), pendingUrl: deferLoad ? (url || '') : '' };
  tabs.push(tab);
  if (options && options.linkTo) addTabLink(id, options.linkTo);
  if (deferLoad || background) { try { view.setVisible(false); } catch (e) {} }

  // 把 target="_blank" 链接和 window.open 拦截为在当前窗口新建标签，
  // 而不是弹出新窗口。action: 'deny' 阻止默认窗口创建。
  view.webContents.setWindowOpenHandler(({ url }) => {
    if (url && url !== 'about:blank') {
      createTab(url);
    }
    return { action: 'deny' };
  });

  view.webContents.on('context-menu', (e, params) => {
    if (!params.linkURL) return;
    sendToUi('web-context-menu', { linkURL: params.linkURL, x: params.x, y: params.y + TOP_UI_HEIGHT });
  });

  view.webContents.on('console-message', (e, level, message) => {
    pushWinLog('[page]', message);
  });

  view.webContents.on('page-title-updated', (e, title) => {
    if (tab.pendingUrl && !title) return;
    tab.title = title || tab.title;
    notifyTabs();
    const u = view.webContents.getURL();
    if (u && title) updateLastHistoryTitle(u, title);
    saveTabsState();
  });
  view.webContents.on('did-navigate', (e, navUrl) => {
    tab.url = navUrl;
    notifyTabs();
    if (id === activeTabId) notifyNavState();
    recordVisit(navUrl, tab.title);
    saveTabsState();
  });
  view.webContents.on('did-navigate-in-page', (e, navUrl) => {
    tab.url = navUrl;
    notifyTabs();
    if (id === activeTabId) notifyNavState();
  });
  view.webContents.on('did-start-loading', () => {
    if (id === activeTabId) { notifyProgress('loading', id); notifyNavState(); }
  });
  view.webContents.on('did-stop-loading', () => {
    if (id === activeTabId) { notifyProgress('done', id); notifyNavState(); }
    try { view.webContents.send('tts:set-options', ttsOptions); } catch (e) {}
  });

  const target = deferLoad ? 'about:blank' : (url && url.trim() ? url : 'about:blank');
  view.webContents.loadURL(target).catch(() => {});

  if (!deferLoad && !background) switchTab(id);
  if (!deferLoad) saveTabsState();
  return id;
}

function switchTab(id) {
  if (!mainWindow) return;
  if (activeTabId !== null) {
    const prev = tabs.find(t => t.id === activeTabId);
    if (prev && prev.view) {
      prev.view.setVisible(false);
      try { prev.view.webContents.send('tts:pause'); } catch (e) {}
    }
  }
  const tab = tabs.find(t => t.id === id);
  if (!tab) return;
  activeTabId = id;
  tab.view.setVisible(true);
  layoutViews();
  notifyTabs();
  notifyNavState();
  setTimeout(() => { try { tab.view.webContents.focus(); } catch (e) {} }, 0);
  if (tab.pendingUrl) {
    const u = tab.pendingUrl;
    tab.pendingUrl = '';
    tab.view.webContents.loadURL(u).catch(() => {});
  }
  saveTabsState();
}

async function closeTabWithRemote(id, closeRemote) {
  const link = getTabLinkByLocalId(id);
  if (!link) {
    doCloseTab(id);
    return { ok: true, remoteClosed: false };
  }
  let remoteOk = false;
  let remoteErr = '';
  if (closeRemote) {
    const r = await lanCloseTab(link.remoteDeviceId, link.remoteTabId).catch((e) => ({ ok: false, error: e.message || '未知错误' }));
    if (r && r.ok) remoteOk = true;
    else remoteErr = (r && r.error) || '未知错误';
  }
  removeTabLink(id);
  doCloseTab(id);
  return { ok: true, remoteClosed: remoteOk, error: remoteErr };
}

function closeTab(id) {
  const link = getTabLinkByLocalId(id);
  if (link) return { ok: false, needConfirm: true, link: link };
  doCloseTab(id);
  return { ok: true };
}

function doCloseTab(id) {
  const idx = tabs.findIndex(t => t.id === id);
  if (idx === -1) return;
  const tab = tabs[idx];
  if (tab.url && tab.url !== 'about:blank') {
    closedTabs.push({ id: nextClosedTabId++, url: tab.url, title: tab.title || '', closedAt: Date.now() });
    if (closedTabs.length > MAX_CLOSED_TABS) closedTabs.shift();
  }
  if (mainWindow) {
    try { mainWindow.contentView.removeChildView(tab.view); } catch (e) {}
  }
  try { tab.view.webContents.close(); } catch (e) {}
  tabs.splice(idx, 1);
  try { removeTabLink(id); } catch (e) {}

  if (activeTabId === id) {
    if (tabs.length > 0) {
      const nextIdx = Math.min(idx, tabs.length - 1);
      switchTab(tabs[nextIdx].id);
    } else {
      activeTabId = null;
      notifyTabs();
      notifyNavState();
      // 无标签时让 uiView 覆盖整个窗口：点击任何区域焦点都在 UI 层，
      // uiView 的 before-input-event 才能接管 Ctrl+T 等快捷键。
      if (mainWindow) {
        const [, h] = mainWindow.getContentSize();
        setUiHeight(h);
      }
      setTimeout(() => { try { if (uiView) uiView.webContents.focus(); } catch (e) {} }, 0);
    }
  } else {
    notifyTabs();
  }
  if (tabs.length === 0) saveTabsStateSync(true); else saveTabsState();
}

// ── IPC：窗口控制 ──
ipcMain.on('win:minimize', () => { if (mainWindow) mainWindow.minimize(); });
ipcMain.on('win:toggle-maximize', () => {
  if (!mainWindow) return;
  if (mainWindow.isMaximized()) mainWindow.unmaximize();
  else mainWindow.maximize();
});
ipcMain.on('win:close', () => { if (mainWindow) mainWindow.close(); });

// ── IPC：网页层快捷键（web-preload.js 发来）──
ipcMain.on('shortcut:key', (e, action) => {
  if (typeof action === 'string' && action.startsWith('jump-tab-')) {
    const n = parseInt(action.substring('jump-tab-'.length), 10);
    if (n >= 1 && n <= 9 && tabs.length >= n) switchTab(tabs[n - 1].id);
    return;
  }
  switch (action) {
    case 'reopen-tab':
      reopenClosedTab();
      break;
    case 'new-tab':
      createTab('');
      if (uiView) { try { uiView.webContents.focus(); } catch (e) {} }
      sendToUi('shortcut:focus-address');
      break;
    case 'close-tab':
      if (activeTabId !== null) {
        const r2 = closeTab(activeTabId);
        if (r2 && r2.needConfirm) sendToUi('shortcut:close-tab-confirm', { tabId: activeTabId, link: r2.link });
      }
      break;
    case 'focus-address':
      if (uiView) { try { uiView.webContents.focus(); } catch (e) {} }
      sendToUi('shortcut:focus-address');
      break;
    case 'reload': {
      const tab = tabs.find(t => t.id === activeTabId);
      if (tab) tab.view.webContents.reload();
      break;
    }
    case 'next-tab':
    case 'prev-tab': {
      if (tabs.length >= 2) {
        const idx = tabs.findIndex(t => t.id === activeTabId);
        let next = action === 'prev-tab' ? idx - 1 : idx + 1;
        if (next < 0) next = tabs.length - 1;
        if (next >= tabs.length) next = 0;
        switchTab(tabs[next].id);
      }
      break;
    }
    case 'back': {
      const tab = tabs.find(t => t.id === activeTabId);
      if (tab && tab.view.webContents.canGoBack()) tab.view.webContents.goBack();
      break;
    }
    case 'forward': {
      const tab = tabs.find(t => t.id === activeTabId);
      if (tab && tab.view.webContents.canGoForward()) tab.view.webContents.goForward();
      break;
    }
  }
});

// ── IPC：UI 高度（弹层用） ──
ipcMain.handle('ui:set-height', (e, h) => setUiHeight(h));
ipcMain.handle('ui:get-height', () => currentUiHeight);

// ── IPC：标签 ──
ipcMain.handle('tab:create', (e, url) => createTab(url));
ipcMain.handle('tab:switch', (e, id) => switchTab(id));
ipcMain.handle('tab:close', (e, id) => closeTab(id));
ipcMain.handle('tab:close-with-remote', (e, id, closeRemote) => closeTabWithRemote(id, !!closeRemote));
ipcMain.handle('tab:create-with-link', (e, url, linkTo) => createTab(url, { linkTo: linkTo || null }));
ipcMain.handle('tab:navigate', (e, url) => {
  if (activeTabId === null) {
    createTab(url);
    return;
  }
  const tab = tabs.find(t => t.id === activeTabId);
  if (tab) tab.view.webContents.loadURL(url).catch(() => {});
});
ipcMain.handle('tab:get-list', () => tabs.map(tabSnapshot));
ipcMain.handle('tab:get-closed', () => getValidClosedTabs());
ipcMain.handle('tab:reopen-closed', (e, id) => reopenClosedTab(typeof id === 'number' ? id : undefined));

// ── IPC：历史记录 ──
ipcMain.handle('history:get-all', () => loadHistory());
ipcMain.handle('history:delete-entry', (e, id) => deleteHistoryEntry(id));
ipcMain.handle('history:delete-before', (e, ts) => deleteHistoryBefore(ts));
ipcMain.handle('history:size', () => getHistorySize());

// ── IPC：导航 ──
ipcMain.handle('tab:go-back', () => {
  const tab = tabs.find(t => t.id === activeTabId);
  if (tab && tab.view.webContents.canGoBack()) tab.view.webContents.goBack();
});
ipcMain.handle('tab:go-forward', () => {
  const tab = tabs.find(t => t.id === activeTabId);
  if (tab && tab.view.webContents.canGoForward()) tab.view.webContents.goForward();
});
ipcMain.handle('tab:reload', () => {
  const tab = tabs.find(t => t.id === activeTabId);
  if (tab) tab.view.webContents.reload();
});

// ── IPC：书签（新接口）──
ipcMain.handle('bookmarks:get-all', () => readBookmarks());
ipcMain.handle('bookmarks:add', (e, bm) => { const r = addBookmarkFs(bm); markSyncDirty(); return r; });
ipcMain.handle('bookmarks:update', (e, id, patch) => { const r = updateBookmarkFs(id, patch); markSyncDirty(); return r; });
ipcMain.handle('bookmarks:remove', (e, id) => { const r = removeBookmarkFs(id); markSyncDirty(); return r; });
ipcMain.handle('bookmarks:move', (e, id, newParentId, beforeId) => { const r = moveBookmarkFs(id, newParentId, beforeId); markSyncDirty(); return r; });
ipcMain.handle('bookmarks:get-tags', () => getBookmarkTagsFs());
ipcMain.handle('bookmarks:find-by-url', (e, url) => findBookmarkByUrlFs(url));
ipcMain.handle('folders:create', (e, name, parentId) => { const r = createFolderFs(name, parentId); markSyncDirty(); return r; });
ipcMain.handle('folders:rename', (e, id, name) => { const r = renameFolderFs(id, name); markSyncDirty(); return r; });
ipcMain.handle('folders:delete', (e, id) => { const r = deleteFolderFs(id); markSyncDirty(); return r; });

// ── IPC：设备 / 同步配置 ──
ipcMain.handle('sync:get-device', () => getOrCreateDevice());
ipcMain.handle('sync:set-device-name', (e, name) => {
  const d = getOrCreateDevice();
  if (typeof name === 'string' && name.trim()) d.deviceName = name.trim();
  writeJsonSafe(devicePath, d);
  return d;
});
ipcMain.handle('sync:get-devices', () => readDevices());
ipcMain.handle('sync:get-webdav', () => readWebdavConfig());
ipcMain.handle('sync:import-file', async () => {
  try {
    const result = await dialog.showOpenDialog({
      title: '导入同步数据',
      properties: ['openFile'],
      filters: [{ name: 'JSON', extensions: ['json'] }]
    });
    if (result.canceled || !result.filePaths || result.filePaths.length === 0) {
      return { ok: false, canceled: true };
    }
    const content = fs.readFileSync(result.filePaths[0], 'utf8');
    const payload = JSON.parse(content);
    return { ok: true, payload: payload };
  } catch (e) {
    return { ok: false, error: e.message || String(e) };
  }
});
ipcMain.handle('sync:import-clip', () => {
  try {
    const { clipboard } = require('electron');
    const text = clipboard.readText();
    if (!text || !text.trim()) return { ok: false, error: '剪贴板为空' };
    const payload = JSON.parse(text);
    return { ok: true, payload: payload };
  } catch (e) {
    return { ok: false, error: '解析失败：' + (e.message || String(e)) };
  }
});
ipcMain.handle('sync:apply-import', (e, payload, mode, source) => {
  try {
    return applySyncPayload(payload, mode || 'merge', source || 'manual');
  } catch (e) {
    return { ok: false, error: e.message || String(e) };
  }
});
ipcMain.handle('sync:get-conflicts', () => getConflictsForIpc());
ipcMain.handle('sync:clear-conflicts', () => { writeConflicts(null); return []; });
ipcMain.handle('sync:prune-resolved', () => pruneResolvedConflicts());

// ── IPC：WebDAV ──
ipcMain.handle('webdav:test', () => webdavTestConnection(readWebdavConfig()));
ipcMain.handle('webdav:upload', () => webdavUpload(readWebdavConfig()));
ipcMain.handle('webdav:list-devices', () => webdavListDevices(readWebdavConfig()));
ipcMain.handle('webdav:pull', (e, deviceId, fileName) => webdavPullDevice(readWebdavConfig(), deviceId, fileName));

// ── IPC：局域网服务端 ──
ipcMain.handle('lan:start-server', (e, port) => startLanServer(port));
ipcMain.handle('lan:stop-server', () => stopLanServer());
ipcMain.handle('lan:get-status', () => getLanServerStatus());
ipcMain.handle('lan:get-config', () => readLanConfig());
ipcMain.handle('lan:set-config', (e, cfg) => {
  if (!cfg || typeof cfg !== 'object') return readLanConfig();
  const next = {
    autoPush: !!cfg.autoPush,
    serverPort: (typeof cfg.serverPort === 'number' && cfg.serverPort > 0 && cfg.serverPort < 65536) ? cfg.serverPort : 18080
  };
  writeLanConfig(next);
  return next;
});

// ── IPC：局域网客户端 ──
ipcMain.handle('lan:ping', (e, host, port) => lanPing(host, port));
ipcMain.handle('lan:connect', (e, host, port, token) => lanConnect(host, port, token));
ipcMain.handle('lan:pull-data', (e, deviceId) => lanPullData(deviceId));
ipcMain.handle('lan:push-data', (e, deviceId) => lanPushData(deviceId));
ipcMain.handle('lan:get-tabs', (e, deviceId) => lanGetTabs(deviceId));
ipcMain.handle('lan:close-tab', (e, deviceId, tabId) => lanCloseTab(deviceId, tabId));
ipcMain.handle('lan:list-devices', () => lanListDevices());
ipcMain.handle('lan:remove-device', (e, deviceId) => lanRemoveDevice(deviceId));
ipcMain.handle('lan:update-device-autosync', (e, deviceId, autoSync) => lanUpdateDeviceAutoSync(deviceId, autoSync));
ipcMain.handle('lan:push-conflict-list', (e, deviceId) => lanPushConflictList(deviceId));
ipcMain.handle('lan:update-device', (e, deviceId, patch) => lanUpdateDevice(deviceId, patch));
ipcMain.handle('sync:resolve-conflict-item', async (e, conflictId, itemId, choice) => {
  const single = readConflicts();
  if (!single) return [];
  const items = Array.isArray(single.items) ? single.items : [];
  const item = items.find(it => it.id === itemId);
  if (!item) return [single];
  if (choice === 'remote' && !item.localBackup) {
    if (item.type === 'bookmark') {
      const bms0 = readBookmarks();
      const oldB = bms0.find(b => b.type === 'bookmark' && b.url === item.key);
      if (oldB) item.localBackup = JSON.parse(JSON.stringify(oldB));
    } else if (item.type === 'history') {
      const hist0 = loadHistory();
      const oldH = hist0.find(h => ((h.url || '') + '|' + (h.visitedAt || 0)) === item.key);
      if (oldH) item.localBackup = JSON.parse(JSON.stringify(oldH));
    } else if (item.type === 'settings') {
      item.localBackup = JSON.parse(JSON.stringify(readSettings()));
    } else if (item.type === 'bookmark-order') {
      item.localBackup = JSON.parse(JSON.stringify(readBookmarks()));
    }
  }
  item.resolved = choice === 'local' ? 'local' : (choice === 'remote' ? 'remote' : null);
  if (choice === 'remote' && item.type === 'bookmark') {
    const bms = readBookmarks();
    const idx = bms.findIndex(b => b.type === 'bookmark' && b.url === item.key);
    if (idx >= 0) bms[idx] = item.remote;
    else bms.push(item.remote);
    writeBookmarks(bms);
  } else if (choice === 'remote' && item.type === 'history') {
    const hist = loadHistory();
    for (let i = 0; i < hist.length; i++) {
      const k = (hist[i].url || '') + '|' + String(hist[i].visitedAt || 0);
      if (k === item.key) { hist[i] = item.remote; break; }
    }
    scheduleHistoryWrite();
  } else if (choice === 'remote' && item.type === 'settings') {
    const curSett2 = readSettings();
    const mergedSett2 = Object.assign({}, item.remote, { voiceName: curSett2.voiceName || '' });
    writeSettings(mergedSett2);
    loadTtsOptions();
  } else if (choice === 'remote' && item.type === 'bookmark-order') {
    try {
      const bms = readBookmarks();
      const order = item.remote && item.remote.order ? item.remote.order : {};
      const newBms = applyBookmarkOrder(bms, order);
      writeBookmarks(newBms);
    } catch (e) {}
  }
  writeConflicts(single);
  return [single];
});

ipcMain.handle('sync:commit-conflicts', async () => {
  const single = readConflicts();
  if (!single) return { ok: true, skipped: true };
  const items = Array.isArray(single.items) ? single.items : [];
  const resolvedItems = items.filter(it => it.resolved === 'local' || it.resolved === 'remote');
  if (resolvedItems.length === 0) return { ok: true, skipped: true };
  const devList = readDevices();
  let anyTried = false;
  let anySuccess = false;
  try {
    const payload = collectSyncPayload();
    for (const dev of devList) {
      if (!dev.host || !dev.port || !dev.token) continue;
      anyTried = true;
      const r = await lanHttpRequest(dev.host, dev.port, 'POST', '/data', payload, dev.token, 15000);
      if (r.ok && r.json && r.json.ok) anySuccess = true;
    }
  } catch (e) {}
  if (!anyTried || anySuccess) {
    pruneResolvedConflicts();
    return { ok: true, pruned: true };
  }
  for (const it of resolvedItems) {
    if (it.resolved === 'remote' && it.localBackup) {
      if (it.type === 'bookmark') {
        const bms = readBookmarks();
        const idx = bms.findIndex(b => b.type === 'bookmark' && b.url === it.key);
        if (idx >= 0) bms[idx] = JSON.parse(JSON.stringify(it.localBackup));
        writeBookmarks(bms);
      } else if (it.type === 'history') {
        const hist = loadHistory();
        for (let i = 0; i < hist.length; i++) {
          const k = (hist[i].url || '') + '|' + String(hist[i].visitedAt || 0);
          if (k === it.key) { hist[i] = JSON.parse(JSON.stringify(it.localBackup)); break; }
        }
        scheduleHistoryWrite();
      } else if (it.type === 'settings') {
        writeSettings(it.localBackup);
        loadTtsOptions();
      } else if (it.type === 'bookmark-order') {
        writeBookmarks(it.localBackup);
      }
    }
    it.resolved = null;
    delete it.localBackup;
  }
  writeConflicts(single);
  return { ok: false, error: '推送失败，已回滚', rolledBack: resolvedItems.length };
});
ipcMain.handle('sync:export-file', async () => {
  try {
    const d = getOrCreateDevice();
    const ts = new Date().toISOString().replace(/[:.]/g, '-').substring(0, 19);
    const safeName = (d.deviceName || 'device').replace(/[^a-zA-Z0-9\u4e00-\u9fa5_-]/g, '_');
    const defaultPath = path.join(downloadsDir, 'portablebrowser-' + safeName + '-' + ts + '.json');
    const result = await dialog.showSaveDialog({
      title: '导出同步数据',
      defaultPath: defaultPath,
      filters: [{ name: 'JSON', extensions: ['json'] }]
    });
    if (result.canceled || !result.filePath) return { ok: false, canceled: true };
    fs.writeFileSync(result.filePath, buildSyncJson(), 'utf8');
    return { ok: true, path: result.filePath };
  } catch (e) {
    return { ok: false, error: e.message || String(e) };
  }
});
ipcMain.handle('sync:export-clip', () => {
  try {
    const { clipboard } = require('electron');
    clipboard.writeText(buildSyncJson());
    return { ok: true };
  } catch (e) {
    return { ok: false, error: e.message || String(e) };
  }
});
ipcMain.handle('sync:set-webdav', (e, cfg) => {
  if (!cfg || typeof cfg !== 'object') return readWebdavConfig();
  const next = {
    url: typeof cfg.url === 'string' ? cfg.url : '',
    username: typeof cfg.username === 'string' ? cfg.username : '',
    password: typeof cfg.password === 'string' ? cfg.password : '',
    remoteDir: (typeof cfg.remoteDir === 'string' && cfg.remoteDir.trim()) ? cfg.remoteDir.trim() : 'portablebrowser/',
    autoSync: !!cfg.autoSync
  };
  writeWebdavConfig(next);
  startPeriodicSync();
  return next;
});

// 旧接口兼容（前端已不用，保留兜底）
ipcMain.handle('app:get-bookmarks', () => readBookmarks());
ipcMain.handle('app:add-bookmark', (e, bm) => addBookmarkFs(bm));
ipcMain.handle('app:remove-bookmark', (e, idx) => {
  const list = readBookmarks();
  if (idx >= 0 && idx < list.length) {
    const item = list[idx];
    return removeBookmarkFs(item.id);
  }
  return list;
});

// ── IPC：TTS 朗读控制 ──
// UI 层调用控制指令，主进程转给当前标签的 webContents；
// 标签的 web-preload.js 执行实际朗读，状态回传给主进程再转 UI。
function getActiveWebContents() {
  const tab = tabs.find(t => t.id === activeTabId);
  return tab ? tab.view.webContents : null;
}

function findTabByWebContents(wc) {
  return tabs.find(t => t.view.webContents === wc);
}

ipcMain.handle('tts:start', () => {
  const wc = getActiveWebContents();
  if (wc) wc.send('tts:start');
});
ipcMain.handle('tts:pause', () => {
  const wc = getActiveWebContents();
  if (wc) wc.send('tts:pause');
});
ipcMain.handle('tts:stop', () => {
  const wc = getActiveWebContents();
  if (wc) wc.send('tts:stop');
});
ipcMain.handle('tts:set-options', (e, opts) => {
  if (!opts || typeof opts !== 'object') return;
  if (typeof opts.voiceName === 'string') ttsOptions.voiceName = opts.voiceName;
  if (opts.rate !== undefined) ttsOptions.rate = Math.max(0.5, Math.min(2, parseFloat(opts.rate) || 1));
  if (opts.blockSize !== undefined) ttsOptions.blockSize = Math.max(20, Math.min(500, parseInt(opts.blockSize) || 80));
  if (opts.scrollRatio !== undefined) ttsOptions.scrollRatio = Math.max(0, Math.min(1, parseFloat(opts.scrollRatio) || 0.35));
  persistTtsOptions();
  for (const t of tabs) {
    try { t.view.webContents.send('tts:set-options', ttsOptions); } catch (err) {}
  }
});
ipcMain.handle('tts:get-options', () => ({
  voiceName: ttsOptions.voiceName,
  rate: ttsOptions.rate,
  blockSize: ttsOptions.blockSize,
  scrollRatio: ttsOptions.scrollRatio,
  voices: ttsVoices
}));
ipcMain.handle('tts:scroll-to-current', () => {
  const wc = getActiveWebContents();
  if (wc) wc.send('tts:scroll-to-current');
});

ipcMain.on('tts:voices', (event, voices) => {
  if (!Array.isArray(voices)) return;
  ttsVoices = voices;
  sendToUi('tts:voices', voices);
});
ipcMain.on('tts:state', (event, data) => {
  const tab = findTabByWebContents(event.sender);
  if (tab && tab.id === activeTabId) {
    sendToUi('tts:state', data);
    sendToTtsBar('tts:state', data);
    if (data && (data.state === 'reading' || data.state === 'paused')) {
      setTtsBarHeight(TTS_BAR_FULL_HEIGHT);
    } else {
      setTtsBarHeight(0);
    }
  }
});
ipcMain.on('tts:block-state', (event, data) => {
  const tab = findTabByWebContents(event.sender);
  if (tab && tab.id === activeTabId) {
    sendToUi('tts:block-state', data);
    sendToTtsBar('tts:block-state', data);
  }
});
ipcMain.on('tts:ready', (event) => {
  const tab = findTabByWebContents(event.sender);
  if (tab) {
    try { tab.view.webContents.send('tts:set-options', ttsOptions); } catch (e) {}
  }
});

// ── 下载：blob/data 拦截提示 + 打开下载目录 ──
ipcMain.on('download:blocked', (event, info) => {
  const tab = findTabByWebContents(event.sender);
  if (tab && tab.id === activeTabId) {
    sendToUi('download:blocked', info || {});
  }
});
ipcMain.handle('web:context-open-new-tab', (e, url) => {
  if (typeof url !== 'string' || !url.trim()) return { ok: false };
  const id = createTab(url, { background: true });
  return { ok: true, id };
});
ipcMain.handle('logs:get', () => winLogBuffer.join('\n'));
ipcMain.handle('logs:clear', () => { winLogBuffer.length = 0; return true; });
ipcMain.handle('devtools:open', () => {
  const tab = tabs.find(t => t.id === activeTabId);
  if (!tab) {
    if (uiView) { try { uiView.webContents.openDevTools({ mode: 'detach' }); } catch (e) {} }
    return { ok: false, error: '没有打开的标签页' };
  }
  try {
    tab.view.webContents.openDevTools({ mode: 'detach' });
    return { ok: true };
  } catch (e) {
    return { ok: false, error: e.message || String(e) };
  }
});
ipcMain.handle('download:open-folder', () => {
  const { shell } = require('electron');
  try { shell.openPath(downloadsDir); } catch (e) {}
});

app.whenReady().then(() => {
  if (portableWriteFail) {
    dialog.showMessageBox({
      type: 'warning',
      title: '便携模式不可写',
      message: '当前程序所在目录不可写。',
      detail: '请将本程序移到桌面、D 盘等可写目录后重新运行，否则设置与数据可能无法保存。'
    });
  }

  session.defaultSession.on('will-download', (event, item) => {
    const filename = item.getFilename() || 'download';
    let target = path.join(downloadsDir, filename);
    let idx = 1;
    while (fs.existsSync(target)) {
      const ext = path.extname(filename);
      const base = path.basename(filename, ext);
      target = path.join(downloadsDir, base + ' (' + idx + ')' + ext);
      idx++;
    }
    item.setSavePath(target);
    item.once('done', (e, state) => {
      sendToUi('download:done', { state, path: target, filename });
    });
  });

  createWindow();

  try {
    const lanCfg = readLanConfig();
    if (lanCfg.serverAutoStart && lanCfg.serverPort) {
      startLanServer(lanCfg.serverPort).then(r => {
        if (!r.ok) console.warn('[lan auto-start] failed:', r.error);
      }).catch(() => {});
    }
  } catch (e) {}

  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on('before-quit', () => {
  saveTabsStateSync();
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit();
});
