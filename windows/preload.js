const { contextBridge, ipcRenderer } = require('electron');

// 暴露给页面（shared/ui 里的 app.js）的壳能力。
// TTS 引擎 / 浮窗相关接口在后续批次补 main 进程 handler。
contextBridge.exposeInMainWorld('browserShell', {
  platform: 'win',

  // ── 窗口控制 ──
  minimize: () => ipcRenderer.send('win:minimize'),
  toggleMaximize: () => ipcRenderer.send('win:toggle-maximize'),
  close: () => ipcRenderer.send('win:close'),

  // ── 标签管理 ──
  createTab: (url) => ipcRenderer.invoke('tab:create', url || ''),
  switchTab: (id) => ipcRenderer.invoke('tab:switch', id),
  closeTab: (id) => ipcRenderer.invoke('tab:close', id),
  navigate: (url) => ipcRenderer.invoke('tab:navigate', url),
  getTabList: () => ipcRenderer.invoke('tab:get-list'),

  // ── 导航控制 ──
  goBack: () => ipcRenderer.invoke('tab:go-back'),
  goForward: () => ipcRenderer.invoke('tab:go-forward'),
  reload: () => ipcRenderer.invoke('tab:reload'),

  // ── 收藏 ──
  getBookmarks: () => ipcRenderer.invoke('app:get-bookmarks'),
  addBookmark: (bm) => ipcRenderer.invoke('app:add-bookmark', bm),
  removeBookmark: (idx) => ipcRenderer.invoke('app:remove-bookmark', idx),

  // ── 事件订阅 ──
  onTabsUpdated: (callback) => {
    if (typeof callback !== 'function') return () => {};
    const listener = (_event, list) => callback(list);
    ipcRenderer.on('tabs:updated', listener);
    return () => ipcRenderer.removeListener('tabs:updated', listener);
  },

  onNavState: (callback) => {
    if (typeof callback !== 'function') return () => {};
    const listener = (_event, state) => callback(state);
    ipcRenderer.on('tab:nav-state', listener);
    return () => ipcRenderer.removeListener('tab:nav-state', listener);
  },

  onDownloadDone: (callback) => {
    if (typeof callback !== 'function') return () => {};
    const listener = (_event, info) => callback(info);
    ipcRenderer.on('download:done', listener);
    return () => ipcRenderer.removeListener('download:done', listener);
  }
});
