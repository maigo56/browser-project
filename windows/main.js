const { app, BrowserWindow, dialog } = require('electron');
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

// 必须在 app ready 之前重定向，否则 Chromium 已经把缓存建到系统目录去了
if (!portableWriteFail) {
  app.setPath('userData', userDataDir);
  app.setPath('sessionData', userDataDir);
  app.setPath('logs', path.join(userDataDir, 'logs'));
  app.setPath('downloads', downloadsDir);
}

// ── 窗口 ──
let mainWindow = null;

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

  mainWindow.loadFile(path.join(__dirname, 'shared', 'ui', 'index.html'));
}

app.whenReady().then(() => {
  if (portableWriteFail) {
    dialog.showMessageBox({
      type: 'warning',
      title: '便携模式不可写',
      message: '当前程序所在目录不可写。',
      detail: '请将本程序移到桌面、D 盘等可写目录后重新运行，否则设置与数据可能无法保存。'
    });
  }

  createWindow();

  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit();
});
