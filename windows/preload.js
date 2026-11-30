const { contextBridge, ipcRenderer } = require('electron');

// 暴露给页面（shared/ui 里的 app.js）的壳能力。
// 下载目录 / TTS 引擎 / 浮窗相关接口在后续批次补 main 进程 handler。
contextBridge.exposeInMainWorld('browserShell', {
  platform: 'win',

  // ── 窗口控制 ──
  minimize: () => ipcRenderer.send('win:minimize'),
  toggleMaximize: () => ipcRenderer.send('win:toggle-maximize'),
  close: () => ipcRenderer.send('win:close'),

  // ── 标签管理 ──
  // createTab 返回新标签 id（Promise<number>）
  createTab: (url) => ipcRenderer.invoke('tab:create', url || ''),
  switchTab: (id) => ipcRenderer.invoke('tab:switch', id),
  closeTab: (id) => ipcRenderer.invoke('tab:close', id),
  navigate: (url) => ipcRenderer.invoke('tab:navigate', url),
  getTabList: () => ipcRenderer.invoke('tab:get-list'),

  // ── 事件订阅 ──
  // 不把 event 对象暴露给页面，只回传数据
  onTabsUpdated: (callback) => {
    if (typeof callback !== 'function') return () => {};
    const listener = (_event, list) => callback(list);
    ipcRenderer.on('tabs:updated', listener);
    return () => ipcRenderer.removeListener('tabs:updated', listener);
  }

  // 预留：main 进程尚未注册这些 handler，UI 在 handler 就绪前不要调用
  // getDownloadsDir: () => ipcRenderer.invoke('app:get-downloads-dir'),
  // setDownloadsDir: (dir) => ipcRenderer.invoke('app:set-downloads-dir', dir)
});
