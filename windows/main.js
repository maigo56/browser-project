const { app, BrowserWindow, WebContentsView, ipcMain, dialog, session } = require('electron');
const path = require('path');
const fs = require('fs');

// ── 便携模式：所有数据落在程序目录 ──
// electron-builder 的 portable target 运行时会解压到 %TEMP% 里启动，
// 此时 process.execPath 指向临时目录，不是用户双击的那个 exe。
// 真正的便携根目录在 PORTABLE_EXECUTABLE_DIR 环境变量里。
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

let portableWriteFail = false;
if (app.isPackaged && !isDirWritable(portableRoot)) {
  portableWriteFail = true;
} else {
  try {
    fs.mkdirSync(userDataDir, { recursive: true });
    fs.mkdirSync(downloadsDir, { recursive: true });
  } catch (e) {
    portableWriteFail = true;
  }
}

if (!portableWriteFail) {
  app.setPath('userData', userDataDir);
  app.setPath('sessionData', userDataDir);
  app.setPath('logs', path.join(userDataDir, 'logs'));
  app.setPath('downloads', downloadsDir);
}

function resolveUiPath() {
  const packaged = path.join(__dirname, 'shared', 'ui', 'index.html');
  if (fs.existsSync(packaged)) return packaged;
  return path.join(__dirname, '..', 'shared', 'ui', 'index.html');
}

// ── 收藏持久化 ──
const bookmarksPath = path.join(userDataDir, 'bookmarks.json');

function readBookmarks() {
  try {
    return JSON.parse(fs.readFileSync(bookmarksPath, 'utf8'));
  } catch (e) {
    return [];
  }
}

function writeBookmarks(list) {
  try {
    fs.writeFileSync(bookmarksPath, JSON.stringify(list, null, 2), 'utf8');
    return true;
  } catch (e) {
    return false;
  }
}

// ── 窗口与多标签 ──
const TAB_BAR_HEIGHT = 80;

let mainWindow = null;
let tabs = [];
let activeTabId = null;
let nextTabId = 1;

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1200,
    height: 800,
    minWidth: 800,
    minHeight: 600,
    titleBarStyle: 'hidden',
    backgroundColor: '#f5f6f7',
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: false
    }
  });

  mainWindow.loadFile(resolveUiPath());

  mainWindow.on('resize', () => layoutActiveView());
  mainWindow.on('maximize', () => layoutActiveView());
  mainWindow.on('unmaximize', () => layoutActiveView());

  mainWindow.on('closed', () => {
    mainWindow = null;
    tabs = [];
    activeTabId = null;
  });
}

function layoutActiveView() {
  if (!mainWindow || activeTabId === null) return;
  const tab = tabs.find(t => t.id === activeTabId);
  if (!tab || !tab.view) return;
  const [w, h] = mainWindow.getContentSize();
  tab.view.setBounds({ x: 0, y: TAB_BAR_HEIGHT, width: w, height: Math.max(0, h - TAB_BAR_HEIGHT) });
}

function tabSnapshot(t) {
  return { id: t.id, title: t.title || '新标签页', url: t.url || '', active: t.id === activeTabId };
}

function notifyTabs() {
  if (!mainWindow || mainWindow.isDestroyed()) return;
  if (mainWindow.webContents.isDestroyed()) return;
  const list = tabs.map(tabSnapshot);
  try {
    mainWindow.webContents.send('tabs:updated', list);
  } catch (e) {}
}

function notifyNavState() {
  if (!mainWindow || mainWindow.isDestroyed()) return;
  if (mainWindow.webContents.isDestroyed()) return;
  const tab = tabs.find(t => t.id === activeTabId);
  if (!tab) {
    try {
      mainWindow.webContents.send('tab:nav-state', { canGoBack: false, canGoForward: false, loading: false });
    } catch (e) {}
    return;
  }
  const wc = tab.view.webContents;
  try {
    mainWindow.webContents.send('tab:nav-state', {
      canGoBack: wc.canGoBack(),
      canGoForward: wc.canGoForward(),
      loading: wc.isLoading()
    });
  } catch (e) {}
}

function createTab(url) {
  const id = nextTabId++;
  const view = new WebContentsView({
    webPreferences: {
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true
    }
  });
  mainWindow.contentView.addChildView(view);

  const tab = { id, view, title: '新标签页', url: url || '' };
  tabs.push(tab);

  view.webContents.on('page-title-updated', (e, title) => {
    tab.title = title;
    notifyTabs();
  });
  view.webContents.on('did-navigate', (e, navUrl) => {
    tab.url = navUrl;
    notifyTabs();
    if (id === activeTabId) notifyNavState();
  });
  view.webContents.on('did-navigate-in-page', (e, navUrl) => {
    tab.url = navUrl;
    notifyTabs();
    if (id === activeTabId) notifyNavState();
  });
  view.webContents.on('did-start-loading', () => {
    if (id === activeTabId) notifyNavState();
  });
  view.webContents.on('did-stop-loading', () => {
    if (id === activeTabId) notifyNavState();
  });

  const target = url && url.trim() ? url : 'about:blank';
  view.webContents.loadURL(target).catch(() => {});

  switchTab(id);
  return id;
}

function switchTab(id) {
  if (!mainWindow) return;
  if (activeTabId !== null) {
    const prev = tabs.find(t => t.id === activeTabId);
    if (prev && prev.view) prev.view.setVisible(false);
  }
  const tab = tabs.find(t => t.id === id);
  if (!tab) return;
  activeTabId = id;
  tab.view.setVisible(true);
  layoutActiveView();
  notifyTabs();
  notifyNavState();
}

function closeTab(id) {
  const idx = tabs.findIndex(t => t.id === id);
  if (idx === -1) return;
  const tab = tabs[idx];
  if (mainWindow) {
    try { mainWindow.contentView.removeChildView(tab.view); } catch (e) {}
  }
  try { tab.view.webContents.close(); } catch (e) {}
  tabs.splice(idx, 1);

  if (activeTabId === id) {
    if (tabs.length > 0) {
      const nextIdx = Math.min(idx, tabs.length - 1);
      switchTab(tabs[nextIdx].id);
    } else {
      activeTabId = null;
      notifyTabs();
      notifyNavState();
    }
  } else {
    notifyTabs();
  }
}

// ── IPC：窗口控制 ──
ipcMain.on('win:minimize', () => { if (mainWindow) mainWindow.minimize(); });
ipcMain.on('win:toggle-maximize', () => {
  if (!mainWindow) return;
  if (mainWindow.isMaximized()) mainWindow.unmaximize();
  else mainWindow.maximize();
});
ipcMain.on('win:close', () => { if (mainWindow) mainWindow.close(); });

// ── IPC：标签管理 ──
ipcMain.handle('tab:create', (e, url) => createTab(url));
ipcMain.handle('tab:switch', (e, id) => switchTab(id));
ipcMain.handle('tab:close', (e, id) => closeTab(id));
ipcMain.handle('tab:navigate', (e, url) => {
  if (activeTabId === null) return;
  const tab = tabs.find(t => t.id === activeTabId);
  if (tab) tab.view.webContents.loadURL(url).catch(() => {});
});
ipcMain.handle('tab:get-list', () => tabs.map(tabSnapshot));

// ── IPC：导航控制 ──
ipcMain.handle('tab:go-back', () => {
  if (activeTabId === null) return;
  const tab = tabs.find(t => t.id === activeTabId);
  if (tab && tab.view.webContents.canGoBack()) tab.view.webContents.goBack();
});
ipcMain.handle('tab:go-forward', () => {
  if (activeTabId === null) return;
  const tab = tabs.find(t => t.id === activeTabId);
  if (tab && tab.view.webContents.canGoForward()) tab.view.webContents.goForward();
});
ipcMain.handle('tab:reload', () => {
  if (activeTabId === null) return;
  const tab = tabs.find(t => t.id === activeTabId);
  if (tab) tab.view.webContents.reload();
});

// ── IPC：收藏 ──
ipcMain.handle('app:get-bookmarks', () => readBookmarks());
ipcMain.handle('app:add-bookmark', (e, bm) => {
  const list = readBookmarks();
  list.push(bm);
  writeBookmarks(list);
  return list;
});
ipcMain.handle('app:remove-bookmark', (e, idx) => {
  const list = readBookmarks();
  if (idx >= 0 && idx < list.length) {
    list.splice(idx, 1);
    writeBookmarks(list);
  }
  return list;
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

  // 下载处理：静默保存到 Downloads 目录，同名自动加序号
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
      if (mainWindow && !mainWindow.isDestroyed()) {
        try {
          mainWindow.webContents.send('download:done', { state, path: target, filename });
        } catch (err) {}
      }
    });
  });

  createWindow();

  mainWindow.webContents.on('did-finish-load', () => {
    if (tabs.length === 0) createTab('');
  });

  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit();
});
