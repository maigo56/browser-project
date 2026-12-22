const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('browserShell', {
  platform: 'win',

  // ── 窗口控制 ──
  minimize: () => ipcRenderer.send('win:minimize'),
  toggleMaximize: () => ipcRenderer.send('win:toggle-maximize'),
  close: () => ipcRenderer.send('win:close'),

  // ── UI 高度（弹层覆盖网页区用） ──
  // UI 层是个独立视图；调用 setUiHeight(h) 让它临时增高到 h 像素，
  // 传 80 可恢复只显示顶栏。弹层关闭时应调用 setUiHeight(80)。
  setUiHeight: (h) => ipcRenderer.invoke('ui:set-height', h),
  getUiHeight: () => ipcRenderer.invoke('ui:get-height'),

  // ── 标签管理 ──
  createTab: (url) => ipcRenderer.invoke('tab:create', url || ''),
  switchTab: (id) => ipcRenderer.invoke('tab:switch', id),
  closeTab: (id) => ipcRenderer.invoke('tab:close', id),
  closeTabWithRemote: (id, closeRemote) => ipcRenderer.invoke('tab:close-with-remote', id, !!closeRemote),
  createTabWithLink: (url, linkTo) => ipcRenderer.invoke('tab:create-with-link', url || '', linkTo || null),
  navigate: (url) => ipcRenderer.invoke('tab:navigate', url),
  getTabList: () => ipcRenderer.invoke('tab:get-list'),
  getClosedTabs: () => ipcRenderer.invoke('tab:get-closed'),
  reopenClosedTab: (id) => ipcRenderer.invoke('tab:reopen-closed', typeof id === 'number' ? id : undefined),
  getHistory: () => ipcRenderer.invoke('history:get-all'),
  deleteHistoryEntry: (id) => ipcRenderer.invoke('history:delete-entry', id),
  deleteHistoryBefore: (ts) => ipcRenderer.invoke('history:delete-before', ts),
  getHistorySize: () => ipcRenderer.invoke('history:size'),

  // 同步配置
  getDevice: () => ipcRenderer.invoke('sync:get-device'),
  setDeviceName: (name) => ipcRenderer.invoke('sync:set-device-name', name),
  getDevices: () => ipcRenderer.invoke('sync:get-devices'),
  getWebdav: () => ipcRenderer.invoke('sync:get-webdav'),
  setWebdav: (cfg) => ipcRenderer.invoke('sync:set-webdav', cfg),
  exportSyncFile: () => ipcRenderer.invoke('sync:export-file'),
  exportSyncClip: () => ipcRenderer.invoke('sync:export-clip'),
  importSyncFile: () => ipcRenderer.invoke('sync:import-file'),
  importSyncClip: () => ipcRenderer.invoke('sync:import-clip'),
  applySyncImport: (payload, mode, source) => ipcRenderer.invoke('sync:apply-import', payload, mode, source),
  getConflicts: () => ipcRenderer.invoke('sync:get-conflicts'),
  clearConflicts: () => ipcRenderer.invoke('sync:clear-conflicts'),
  pruneResolvedConflicts: () => ipcRenderer.invoke('sync:prune-resolved'),
  commitConflicts: () => ipcRenderer.invoke('sync:commit-conflicts'),

  // WebDAV 云端备份
  webdavTest: () => ipcRenderer.invoke('webdav:test'),
  webdavUpload: () => ipcRenderer.invoke('webdav:upload'),
  webdavListDevices: () => ipcRenderer.invoke('webdav:list-devices'),
  webdavPull: (deviceId, fileName) => ipcRenderer.invoke('webdav:pull', deviceId, fileName),

  // 局域网服务端
  lanStartServer: (port) => ipcRenderer.invoke('lan:start-server', port),
  lanGetConfig: () => ipcRenderer.invoke('lan:get-config'),
  lanSetConfig: (cfg) => ipcRenderer.invoke('lan:set-config', cfg),
  lanStopServer: () => ipcRenderer.invoke('lan:stop-server'),
  lanGetStatus: () => ipcRenderer.invoke('lan:get-status'),
  onLanDataImported: (callback) => {
    if (typeof callback !== 'function') return () => {};
    const listener = (_event, result) => callback(result);
    ipcRenderer.on('lan:data-imported', listener);
    return () => ipcRenderer.removeListener('lan:data-imported', listener);
  },

  // 局域网客户端
  lanPing: (host, port) => ipcRenderer.invoke('lan:ping', host, port),
  lanConnect: (host, port, token) => ipcRenderer.invoke('lan:connect', host, port, token),
  lanPullData: (deviceId) => ipcRenderer.invoke('lan:pull-data', deviceId),
  lanPushData: (deviceId) => ipcRenderer.invoke('lan:push-data', deviceId),
  lanGetTabs: (deviceId) => ipcRenderer.invoke('lan:get-tabs', deviceId),
  lanCloseTab: (deviceId, tabId) => ipcRenderer.invoke('lan:close-tab', deviceId, tabId),
  lanListDevices: () => ipcRenderer.invoke('lan:list-devices'),
  lanRemoveDevice: (deviceId) => ipcRenderer.invoke('lan:remove-device', deviceId),
  lanUpdateDeviceAutoSync: (deviceId, autoSync) => ipcRenderer.invoke('lan:update-device-autosync', deviceId, autoSync),
  lanUpdateDevice: (deviceId, patch) => ipcRenderer.invoke('lan:update-device', deviceId, patch),
  lanPushConflictList: (deviceId) => ipcRenderer.invoke('lan:push-conflict-list', deviceId),
  getLogs: () => ipcRenderer.invoke('logs:get'),
  clearLogs: () => ipcRenderer.invoke('logs:clear'),
  onConflictsChanged: (callback) => {
    if (typeof callback !== 'function') return () => {};
    const listener = (_event, entry) => callback(entry);
    ipcRenderer.on('sync:conflicts-changed', listener);
    return () => ipcRenderer.removeListener('sync:conflicts-changed', listener);
  },
  resolveConflictItem: (conflictId, itemId, choice) => ipcRenderer.invoke('sync:resolve-conflict-item', conflictId, itemId, choice),

  // 开发者工具
  openDevTools: () => ipcRenderer.invoke('devtools:open'),

  // 网页右键菜单
  onWebContextMenu: (callback) => {
    if (typeof callback !== 'function') return () => {};
    const listener = (_event, info) => callback(info);
    ipcRenderer.on('web-context-menu', listener);
    return () => ipcRenderer.removeListener('web-context-menu', listener);
  },
  contextOpenNewTab: (url) => ipcRenderer.invoke('web:context-open-new-tab', url),

  // ── 导航控制 ──
  goBack: () => ipcRenderer.invoke('tab:go-back'),
  goForward: () => ipcRenderer.invoke('tab:go-forward'),
  reload: () => ipcRenderer.invoke('tab:reload'),

  // ── 收藏 ──
  getBookmarks: () => ipcRenderer.invoke('app:get-bookmarks'),
  addBookmark: (bm) => ipcRenderer.invoke('app:add-bookmark', bm),
  removeBookmark: (idx) => ipcRenderer.invoke('app:remove-bookmark', idx),

  // 书签树接口
  getBookmarksTree: () => ipcRenderer.invoke('bookmarks:get-all'),
  addBookmarkWithParent: (bm) => ipcRenderer.invoke('bookmarks:add', bm),
  updateBookmark: (id, patch) => ipcRenderer.invoke('bookmarks:update', id, patch),
  removeBookmarkById: (id) => ipcRenderer.invoke('bookmarks:remove', id),
  moveBookmark: (id, newParentId, beforeId) => ipcRenderer.invoke('bookmarks:move', id, newParentId, beforeId),
  getBookmarkTags: () => ipcRenderer.invoke('bookmarks:get-tags'),
  findBookmarkByUrl: (url) => ipcRenderer.invoke('bookmarks:find-by-url', url),
  createFolder: (name, parentId) => ipcRenderer.invoke('folders:create', name, parentId),
  renameFolder: (id, name) => ipcRenderer.invoke('folders:rename', id, name),
  deleteFolder: (id) => ipcRenderer.invoke('folders:delete', id),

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

  onProgress: (callback) => {
    if (typeof callback !== 'function') return () => {};
    const listener = (_event, info) => callback(info);
    ipcRenderer.on('tab:progress', listener);
    return () => ipcRenderer.removeListener('tab:progress', listener);
  },

  onShortcutFocusAddress: (callback) => {
    if (typeof callback !== 'function') return () => {};
    const listener = () => callback();
    ipcRenderer.on('shortcut:focus-address', listener);
    return () => ipcRenderer.removeListener('shortcut:focus-address', listener);
  },

  onShortcutCloseTabConfirm: (callback) => {
    if (typeof callback !== 'function') return () => {};
    const listener = (_event, info) => callback(info);
    ipcRenderer.on('shortcut:close-tab-confirm', listener);
    return () => ipcRenderer.removeListener('shortcut:close-tab-confirm', listener);
  },

  onDownloadDone: (callback) => {
    if (typeof callback !== 'function') return () => {};
    const listener = (_event, info) => callback(info);
    ipcRenderer.on('download:done', listener);
    return () => ipcRenderer.removeListener('download:done', listener);
  },

  onDownloadBlocked: (callback) => {
    if (typeof callback !== 'function') return () => {};
    const listener = (_event, info) => callback(info);
    ipcRenderer.on('download:blocked', listener);
    return () => ipcRenderer.removeListener('download:blocked', listener);
  },
  openDownloadFolder: () => ipcRenderer.invoke('download:open-folder'),

  // ── TTS 朗读控制 ──
  ttsStart: () => ipcRenderer.invoke('tts:start'),
  ttsPause: () => ipcRenderer.invoke('tts:pause'),
  ttsStop: () => ipcRenderer.invoke('tts:stop'),
  ttsSetOptions: (opts) => ipcRenderer.invoke('tts:set-options', opts),
  ttsGetOptions: () => ipcRenderer.invoke('tts:get-options'),
  ttsScrollToCurrent: () => ipcRenderer.invoke('tts:scroll-to-current'),

  onTtsState: (callback) => {
    if (typeof callback !== 'function') return () => {};
    const listener = (_event, data) => callback(data);
    ipcRenderer.on('tts:state', listener);
    return () => ipcRenderer.removeListener('tts:state', listener);
  },
  onTtsBlockState: (callback) => {
    if (typeof callback !== 'function') return () => {};
    const listener = (_event, data) => callback(data);
    ipcRenderer.on('tts:block-state', listener);
    return () => ipcRenderer.removeListener('tts:block-state', listener);
  },
  onTtsVoices: (callback) => {
    if (typeof callback !== 'function') return () => {};
    const listener = (_event, voices) => callback(voices);
    ipcRenderer.on('tts:voices', listener);
    return () => ipcRenderer.removeListener('tts:voices', listener);
  }
});
