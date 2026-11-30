const { contextBridge, ipcRenderer } = require('electron');

// 暴露给页面（shared/ui 里的 app.js）的壳能力。
// 当前只接窗口控制；下载目录 / TTS 引擎 / 浮窗相关接口在后续批次补 main 进程 handler。
contextBridge.exposeInMainWorld('browserShell', {
  platform: 'win',

  minimize: () => ipcRenderer.send('win:minimize'),
  toggleMaximize: () => ipcRenderer.send('win:toggle-maximize'),
  close: () => ipcRenderer.send('win:close')

  // 预留：main 进程尚未注册这些 handler，UI 在 handler 就绪前不要调用
  // getDownloadsDir: () => ipcRenderer.invoke('app:get-downloads-dir'),
  // setDownloadsDir: (dir) => ipcRenderer.invoke('app:set-downloads-dir', dir)
});
