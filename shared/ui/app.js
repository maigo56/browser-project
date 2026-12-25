(function () {
  const noop = () => Promise.resolve();
  const noopUnsub = () => () => {};
  const noopShell = {
    platform: 'unknown',
    minimize: noop, toggleMaximize: noop, close: noop,
    createTab: () => Promise.resolve(0), switchTab: noop, closeTab: () => Promise.resolve({ ok: true }),
    closeTabWithRemote: () => Promise.resolve({ ok: true, remoteClosed: false }),
    createTabWithLink: () => Promise.resolve(0),
    onShortcutCloseTabConfirm: () => () => {},
    navigate: noop, getTabList: () => Promise.resolve([]),
    goBack: noop, goForward: noop, reload: noop,
    getBookmarks: () => Promise.resolve([]), addBookmark: () => Promise.resolve([]), removeBookmark: () => Promise.resolve([]),
    getBookmarksTree: () => Promise.resolve([]),
    addBookmarkWithParent: () => Promise.resolve([]),
    updateBookmark: () => Promise.resolve([]),
    removeBookmarkById: () => Promise.resolve([]),
    moveBookmark: () => Promise.resolve([]),
    getBookmarkTags: () => Promise.resolve([]),
    findBookmarkByUrl: () => Promise.resolve(null),
    createFolder: () => Promise.resolve([]),
    renameFolder: () => Promise.resolve([]),
    deleteFolder: () => Promise.resolve([]),
    setUiHeight: () => Promise.resolve(0), getUiHeight: () => Promise.resolve(0),
    onTabsUpdated: noopUnsub, onNavState: noopUnsub, onProgress: noopUnsub,
    onDownloadDone: noopUnsub, onDownloadBlocked: noopUnsub,
    ttsStart: noop, ttsPause: noop, ttsStop: noop,
    ttsSetOptions: noop, ttsGetOptions: () => Promise.resolve({ voiceName: '', rate: 1, blockSize: 80, scrollRatio: 0.35, voices: [] }),
    ttsScrollToCurrent: noop,
    onTtsState: noopUnsub, onTtsBlockState: noopUnsub, onTtsVoices: noopUnsub,
    openDownloadFolder: noop,
    reopenClosedTab: () => Promise.resolve(false),
    getClosedTabs: () => Promise.resolve([]),
    getHistory: () => Promise.resolve([]),
    deleteHistoryEntry: () => Promise.resolve([]),
    deleteHistoryBefore: () => Promise.resolve([]),
    getHistorySize: () => Promise.resolve(0),
    getDevice: () => Promise.resolve({ deviceId: '', deviceName: '' }),
    setDeviceName: (name) => Promise.resolve({ deviceId: '', deviceName: name || '' }),
    getDevices: () => Promise.resolve([]),
    getWebdav: () => Promise.resolve({ url: '', username: '', password: '', remoteDir: 'portablebrowser/', autoSync: false }),
    setWebdav: (cfg) => Promise.resolve(cfg || {}),
    exportSyncFile: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    exportSyncClip: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    importSyncFile: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    importSyncClip: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    applySyncImport: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    getConflicts: () => Promise.resolve([]),
    clearConflicts: () => Promise.resolve([]),
    resolveConflictItem: () => Promise.resolve([]),
    pruneResolvedConflicts: () => Promise.resolve([]),
    openDevTools: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    webdavTest: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    webdavUpload: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    webdavListDevices: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    webdavPull: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    lanStartServer: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    lanStopServer: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    lanGetStatus: () => Promise.resolve({ running: false, port: 0, token: '', ips: [] }),
    lanGetConfig: () => Promise.resolve({ autoPush: false, serverPort: 18080 }),
    lanSetConfig: (cfg) => Promise.resolve(cfg || { autoPush: false, serverPort: 18080 }),
    lanListDevices: () => Promise.resolve([]),
    lanPing: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    lanConnect: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    lanPullData: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    lanPushData: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    lanGetTabs: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    lanCloseTab: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    lanRemoveDevice: () => Promise.resolve([]),
    lanUpdateDeviceAutoSync: () => Promise.resolve([]),
    lanUpdateDevice: () => Promise.resolve([]),
    lanPushConflictList: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    onConflictsChanged: () => () => {},
    onConflictRollback: () => () => {},
    commitConflicts: () => Promise.resolve({ ok: false, error: '当前平台不支持' }),
    getLogs: () => Promise.resolve(''),
    clearLogs: () => Promise.resolve(),
    onLanDataImported: () => () => {},
    onLanDevicesChanged: () => () => {}
  };
  function buildAndroidShell(bridge) {
    const listeners = { navState: [], progress: [], downloadDone: [], downloadBlocked: [], ttsState: [], ttsBlockState: [], ttsVoices: [], tabsUpdated: [], lanDataImported: [] };
    function emit(name, data) {
      (listeners[name] || []).forEach(fn => { try { fn(data); } catch (e) {} });
    }
    function sub(name) { return (fn) => { if (typeof fn === 'function') { if (!listeners[name]) listeners[name] = []; listeners[name].push(fn); } return () => {}; }; }
    listeners.floatState = listeners.floatState || [];
    listeners.floatError = listeners.floatError || [];
    function parseTabs(json) { try { return JSON.parse(json) || []; } catch (e) { return []; } }

    window.__androidTabsUpdated = function (json) {
      try { emit('tabsUpdated', parseTabs(json)); } catch (e) {}
    };

    window.__androidWebdavResult = function (json) {
      try {
        const r = JSON.parse(json);
        if (window.__androidWebdavPending) {
          const fn = window.__androidWebdavPending;
          window.__androidWebdavPending = null;
          fn(r);
        }
      } catch (e) {}
    };

    window.__androidLanResult = function (json) {
      try {
        const r = JSON.parse(json);
        if (window.__androidLanPending) {
          const fn = window.__androidLanPending;
          window.__androidLanPending = null;
          fn(r);
        }
      } catch (e) {}
    };

    window.__androidLanDataImported = function (json) {
      try {
        const r = JSON.parse(json);
        emit('lanDataImported', r);
      } catch (e) {}
    };

    window.__androidConflictCommitResult = function (json) {
      try {
        const r = JSON.parse(json);
        if (window.__androidConflictCommitPending) {
          const fn = window.__androidConflictCommitPending;
          window.__androidConflictCommitPending = null;
          fn(r);
        }
      } catch (e) {}
    };

    window.__androidCloseTabResult = function (json) {
      try {
        const r = JSON.parse(json);
        if (window.__androidCloseTabPending) {
          const fn = window.__androidCloseTabPending;
          window.__androidCloseTabPending = null;
          fn(r);
        }
      } catch (e) {}
    };

    window.__androidLanDevicesChanged = function () {
      emit('lanDevicesChanged', null);
    };

    window.__androidSyncImportResult = function (json) {
      try {
        const r = JSON.parse(json);
        if (window.__androidSyncImportPending) {
          const fn = window.__androidSyncImportPending;
          window.__androidSyncImportPending = null;
          fn(r);
        }
      } catch (e) {}
    };

    window.__androidNavState = function (canBack, canFwd) {
      const b = !!canBack, f = !!canFwd;
      const nb = document.getElementById('nav-back');
      const nf = document.getElementById('nav-forward');
      const db = document.getElementById('dock-back');
      const df = document.getElementById('dock-forward');
      if (nb) nb.disabled = !b;
      if (nf) nf.disabled = !f;
      if (db) db.disabled = !b;
      if (df) df.disabled = !f;
      emit('navState', { canGoBack: b, canGoForward: f, loading: false });
    };
    let currentUrl = '';
    let currentTitle = '';

    window.__androidUrlChanged = function (url) {
      currentUrl = url || '';
      const inp = document.getElementById('addr-input');
      if (inp && document.activeElement !== inp) inp.value = currentUrl && currentUrl !== 'about:blank' ? currentUrl : '';
    };
    window.__androidTitleChanged = function (title) {
      currentTitle = title || '';
    };

    let ttsRate = 1.0;
    let ttsBlockSize = 80;
    let ttsScrollRatio = 0.35;
    let ttsVoiceName = '';

    window.__androidTtsState = function (state, index, total) {
      emit('ttsState', { state: state, index: index, total: total });
    };

    window.__androidFloatState = function (active) {
      emit('floatState', { active: !!active });
    };

    window.__androidFloatError = function (msg) {
      emit('floatError', { message: msg || '浮窗操作失败' });
    };

    window.__androidDownloadDone = function (name) {
      emit('downloadDone', { state: 'completed', filename: name, path: name });
    };

    window.__androidDownloadBlocked = function (kind) {
      emit('downloadBlocked', { kind: kind || 'blob' });
    };

    window.__androidTtsEngines = function (json) {
      try {
        const arr = JSON.parse(json) || [];
        const voices = arr.map(function (e) {
          return { name: e.name, lang: e.label || e.name, local: e.isDefault === true };
        });
        emit('ttsVoices', voices);
      } catch (e) {}
    };

    function parseEngines(json) {
      try {
        const arr = JSON.parse(json) || [];
        return arr.map(function (e) {
          return { name: e.name, lang: e.label || e.name, local: e.isDefault === true };
        });
      } catch (e) { return []; }
    }

    return {
      platform: 'android',
      minimize: () => bridge.moveToBack(),
      toggleMaximize: () => {},
      close: () => bridge.finishApp(),
      createTab: (url) => { try { return Promise.resolve(bridge.jsCreateTab(url || '')); } catch (e) { return Promise.resolve(0); } },
      switchTab: (id) => { try { bridge.jsSwitchTab(id); } catch (e) {} return Promise.resolve(); },
      closeTab: (id) => {
        try {
          const s = bridge.jsCloseTab(id);
          if (s) return Promise.resolve(JSON.parse(s));
        } catch (e) {}
        return Promise.resolve({ ok: true });
      },
      closeTabWithRemote: (id, closeRemote) => {
        try {
          const s = bridge.jsCloseTabWithRemote(id, !!closeRemote);
          const r = JSON.parse(s);
          if (r.ok && r.pending) { return new Promise((resolve) => { window.__androidCloseTabPending = resolve; }); }
          return Promise.resolve(r || { ok: true, remoteClosed: false });
        } catch (e) { return Promise.resolve({ ok: true, remoteClosed: false }); }
      },
      createTabWithLink: (url, linkTo) => {
        try { return Promise.resolve(bridge.jsCreateTabWithLink(url || '', linkTo ? JSON.stringify(linkTo) : '')); } catch (e) { return Promise.resolve(0); }
      },
      navigate: (url) => { console.log('[app.js] shell.navigate ' + url); bridge.navigate(url); return Promise.resolve(); },
      getTabList: () => { try { return Promise.resolve(parseTabs(bridge.getTabList())); } catch (e) { return Promise.resolve([]); } },
      reopenClosedTab: () => { try { return Promise.resolve(!!bridge.reopenClosedTab()); } catch (e) { return Promise.resolve(false); } },
      getClosedTabs: () => { try { return Promise.resolve(parseTabs(bridge.getClosedTabs())); } catch (e) { return Promise.resolve([]); } },
      getHistory: () => { try { return Promise.resolve(parseTabs(bridge.getHistory())); } catch (e) { return Promise.resolve([]); } },
      deleteHistoryEntry: (id) => { try { return Promise.resolve(parseTabs(bridge.deleteHistoryEntry(id))); } catch (e) { return Promise.resolve([]); } },
      deleteHistoryBefore: (ts) => { try { return Promise.resolve(parseTabs(bridge.deleteHistoryBefore(ts))); } catch (e) { return Promise.resolve([]); } },
      getHistorySize: () => { try { return Promise.resolve(Number(bridge.getHistorySize()) || 0); } catch (e) { return Promise.resolve(0); } },
      getDevice: () => { try { return Promise.resolve(JSON.parse(bridge.syncGetDevice()) || {}); } catch (e) { return Promise.resolve({ deviceId: '', deviceName: '' }); } },
      setDeviceName: (name) => { try { return Promise.resolve(JSON.parse(bridge.syncSetDeviceName(name || '')) || {}); } catch (e) { return Promise.resolve({ deviceId: '', deviceName: name || '' }); } },
      getDevices: () => { try { return Promise.resolve(parseTabs(bridge.syncGetDevices())); } catch (e) { return Promise.resolve([]); } },
      getWebdav: () => { try { return Promise.resolve(JSON.parse(bridge.syncGetWebdav()) || { url: '', username: '', password: '', remoteDir: 'portablebrowser/', autoSync: false }); } catch (e) { return Promise.resolve({ url: '', username: '', password: '', remoteDir: 'portablebrowser/', autoSync: false }); } },
      setWebdav: (cfg) => { try { return Promise.resolve(JSON.parse(bridge.syncSetWebdav(JSON.stringify(cfg || {}))) || {}); } catch (e) { return Promise.resolve(cfg || {}); } },
      exportSyncFile: () => {
        try {
          const s = bridge.syncExportFile();
          return Promise.resolve(JSON.parse(s) || { ok: false, error: '解析失败' });
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '导出失败' }); }
      },
      exportSyncClip: () => {
        try {
          const s = bridge.syncExportClip();
          return Promise.resolve(JSON.parse(s) || { ok: false, error: '解析失败' });
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '复制失败' }); }
      },
      importSyncFile: () => {
        try {
          const s = bridge.syncImportFile();
          const r = JSON.parse(s);
          if (r.ok && r.pending) {
            return new Promise((resolve) => {
              window.__androidSyncImportPending = resolve;
            });
          }
          return Promise.resolve(r || { ok: false, error: '解析失败' });
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '导入失败' }); }
      },
      importSyncClip: () => {
        try {
          return Promise.resolve(JSON.parse(bridge.syncImportClip()));
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '读取失败' }); }
      },
      applySyncImport: (payload, mode, source) => {
        try {
          return Promise.resolve(JSON.parse(bridge.syncApplyImport(JSON.stringify(payload || {}), mode || 'merge', source || 'manual')));
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '应用失败' }); }
      },
      getConflicts: () => {
        try { return Promise.resolve(parseTabs(bridge.syncGetConflicts())); } catch (e) { return Promise.resolve([]); }
      },
      clearConflicts: () => {
        try { return Promise.resolve(parseTabs(bridge.syncClearConflicts())); } catch (e) { return Promise.resolve([]); }
      },
      resolveConflictItem: (conflictId, itemId, choice) => {
        try { return Promise.resolve(parseTabs(bridge.syncResolveConflictItem(String(conflictId), itemId, choice))); } catch (e) { return Promise.resolve([]); }
      },
      pruneResolvedConflicts: () => {
        try { return Promise.resolve(parseTabs(bridge.syncPruneResolvedConflicts())); } catch (e) { return Promise.resolve([]); }
      },
      goBack: () => { bridge.goBack(); return Promise.resolve(); },
      goForward: () => { bridge.goForward(); return Promise.resolve(); },
      reload: () => { bridge.reload(); return Promise.resolve(); },
      startFloatService: () => { try { bridge.startFloatService(); } catch (e) {} return Promise.resolve(); },
      stopFloatService: () => { try { bridge.stopFloatService(); } catch (e) {} return Promise.resolve(); },
      isFloatActive: () => { try { return !!bridge.isFloatActive(); } catch (e) { return false; } },
      onFloatState: sub('floatState'),
      onFloatError: sub('floatError'),
      onWebContextMenu: (cb) => {
        window.__androidWebContextMenu = function (url, x, y) {
          if (typeof cb === 'function') { try { cb({ linkURL: url, x: x, y: y }); } catch (e) {} }
        };
        return () => { window.__androidWebContextMenu = null; };
      },
      contextOpenNewTab: (url) => { try { return Promise.resolve({ ok: true, id: bridge.contextOpenNewTab(url || '') }); } catch (e) { return Promise.resolve({ ok: false }); } },
      getBookmarks: () => { try { return Promise.resolve(parseTabs(bridge.getBookmarks())); } catch (e) { return Promise.resolve([]); } },
      addBookmark: (bm) => { try { return Promise.resolve(parseTabs(bridge.addBookmark(bm.title || '', bm.url || ''))); } catch (e) { return Promise.resolve([]); } },
      removeBookmark: (idx) => { try { return Promise.resolve(parseTabs(bridge.removeBookmark(idx))); } catch (e) { return Promise.resolve([]); } },
      getBookmarksTree: () => { try { return Promise.resolve(parseTabs(bridge.getBookmarksTree())); } catch (e) { return Promise.resolve([]); } },
      addBookmarkWithParent: (bm) => {
        try {
          const tagsJson = Array.isArray(bm && bm.tags) ? JSON.stringify(bm.tags) : '[]';
          return Promise.resolve(parseTabs(bridge.addBookmarkWithParent((bm && bm.title) || '', (bm && bm.url) || '', (bm && bm.parentId) || '', tagsJson)));
        } catch (e) { return Promise.resolve([]); }
      },
      updateBookmark: (id, patch) => {
        try { return Promise.resolve(parseTabs(bridge.updateBookmark(id, JSON.stringify(patch || {})))); } catch (e) { return Promise.resolve([]); }
      },
      removeBookmarkById: (id) => { try { return Promise.resolve(parseTabs(bridge.removeBookmarkById(id))); } catch (e) { return Promise.resolve([]); } },
      moveBookmark: (id, newParentId, beforeId) => {
        try { return Promise.resolve(parseTabs(bridge.moveBookmark(id, newParentId || '', beforeId || ''))); } catch (e) { return Promise.resolve([]); }
      },
      getBookmarkTags: () => { try { return Promise.resolve(parseTabs(bridge.getBookmarkTags())); } catch (e) { return Promise.resolve([]); } },
      findBookmarkByUrl: (url) => {
        try {
          const s = bridge.findBookmarkByUrl(url || '');
          if (!s || s === '' || s === 'null') return Promise.resolve(null);
          return Promise.resolve(JSON.parse(s));
        } catch (e) { return Promise.resolve(null); }
      },
      createFolder: (name, parentId) => { try { return Promise.resolve(parseTabs(bridge.createFolder(name || '', parentId || ''))); } catch (e) { return Promise.resolve([]); } },
      renameFolder: (id, name) => { try { return Promise.resolve(parseTabs(bridge.renameFolder(id, name || ''))); } catch (e) { return Promise.resolve([]); } },
      deleteFolder: (id) => { try { return Promise.resolve(parseTabs(bridge.deleteFolder(id))); } catch (e) { return Promise.resolve([]); } },
      setUiHeight: () => Promise.resolve(0),
      getUiHeight: () => Promise.resolve(0),
      onTabsUpdated: sub('tabsUpdated'),
      onNavState: sub('navState'),
      onProgress: sub('progress'),
      onDownloadDone: sub('downloadDone'),
      onDownloadBlocked: sub('downloadBlocked'),
      ttsStart: () => { try { bridge.ttsStart(); } catch (e) {} return Promise.resolve(); },
      ttsPause: () => { try { bridge.ttsPause(); } catch (e) {} return Promise.resolve(); },
      ttsStop: () => { try { bridge.ttsStop(); } catch (e) {} return Promise.resolve(); },
      ttsScrollToCurrent: () => { try { bridge.ttsScrollToCurrent(); } catch (e) {} return Promise.resolve(); },
      ttsSetOptions: (opts) => {
        if (!opts) return Promise.resolve();
        if (opts.rate !== undefined) ttsRate = Math.max(0.5, Math.min(2, parseFloat(opts.rate) || 1));
        if (opts.blockSize !== undefined) ttsBlockSize = Math.max(20, Math.min(500, parseInt(opts.blockSize) || 80));
        if (opts.scrollRatio !== undefined) ttsScrollRatio = Math.max(0, Math.min(1, parseFloat(opts.scrollRatio) || 0.35));
        if (typeof opts.voiceName === 'string') {
          ttsVoiceName = opts.voiceName;
          try { bridge.ttsSetEngine(opts.voiceName); } catch (e) {}
        }
        try { bridge.ttsSetOptions(ttsRate, ttsBlockSize, ttsScrollRatio); } catch (e) {}
        if (typeof bridge.setSettings === 'function') {
          try {
            bridge.setSettings(JSON.stringify({
              voiceName: ttsVoiceName,
              rate: ttsRate,
              blockSize: ttsBlockSize,
              scrollRatio: ttsScrollRatio
            }));
          } catch (e) {}
        }
        return Promise.resolve();
      },
      ttsGetOptions: () => {
        let engines = [];
        try { engines = parseEngines(bridge.ttsGetEngines()); } catch (e) {}
        if (typeof bridge.getSettings === 'function') {
          try {
            const saved = JSON.parse(bridge.getSettings()) || {};
            if (typeof saved.voiceName === 'string' && saved.voiceName) ttsVoiceName = saved.voiceName;
            if (saved.rate !== undefined) ttsRate = Math.max(0.5, Math.min(2, parseFloat(saved.rate) || 1));
            if (saved.blockSize !== undefined) ttsBlockSize = Math.max(20, Math.min(500, parseInt(saved.blockSize) || 80));
            if (saved.scrollRatio !== undefined) ttsScrollRatio = Math.max(0, Math.min(1, parseFloat(saved.scrollRatio) || 0.35));
          } catch (e) {}
        }
        try { bridge.ttsSetOptions(ttsRate, ttsBlockSize, ttsScrollRatio); } catch (e) {}
        return Promise.resolve({
          voiceName: ttsVoiceName,
          rate: ttsRate,
          blockSize: ttsBlockSize,
          scrollRatio: ttsScrollRatio,
          voices: engines
        });
      },
      onTtsState: sub('ttsState'),
      onTtsBlockState: sub('ttsState'),
      onTtsVoices: sub('ttsVoices'),
      openDownloadFolder: () => Promise.resolve(),
      webdavTest: () => {
        try {
          const s = bridge.webdavTest();
          const r = JSON.parse(s);
          if (r.ok && r.pending) { return new Promise((resolve) => { window.__androidWebdavPending = resolve; }); }
          return Promise.resolve(r || { ok: false, error: '解析失败' });
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '测试失败' }); }
      },
      webdavUpload: () => {
        try {
          const s = bridge.webdavUpload();
          const r = JSON.parse(s);
          if (r.ok && r.pending) { return new Promise((resolve) => { window.__androidWebdavPending = resolve; }); }
          return Promise.resolve(r || { ok: false, error: '解析失败' });
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '上传失败' }); }
      },
      webdavListDevices: () => {
        try {
          const s = bridge.webdavListDevices();
          const r = JSON.parse(s);
          if (r.ok && r.pending) { return new Promise((resolve) => { window.__androidWebdavPending = resolve; }); }
          return Promise.resolve(r || { ok: false, error: '解析失败' });
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '列目录失败' }); }
      },
      webdavPull: (deviceId, fileName) => {
        try {
          const s = bridge.webdavPull(deviceId || '', fileName || '');
          const r = JSON.parse(s);
          if (r.ok && r.pending) { return new Promise((resolve) => { window.__androidWebdavPending = resolve; }); }
          return Promise.resolve(r || { ok: false, error: '解析失败' });
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '拉取失败' }); }
      },
      lanStartServer: (port) => { try { return Promise.resolve(JSON.parse(bridge.lanStartServer(port || 18080))); } catch (e) { return Promise.resolve({ ok: false, error: e.message || '启动失败' }); } },
      lanStopServer: () => { try { return Promise.resolve(JSON.parse(bridge.lanStopServer())); } catch (e) { return Promise.resolve({ ok: false, error: e.message || '停止失败' }); } },
      lanGetStatus: () => { try { return Promise.resolve(JSON.parse(bridge.lanGetStatus())); } catch (e) { return Promise.resolve({ running: false, port: 0, token: '', ips: [] }); } },
      lanGetConfig: () => { try { return Promise.resolve(JSON.parse(bridge.lanGetConfig())); } catch (e) { return Promise.resolve({ autoPush: false, serverPort: 18080 }); } },
      lanSetConfig: (cfg) => { try { return Promise.resolve(JSON.parse(bridge.lanSetConfig(JSON.stringify(cfg || {})))); } catch (e) { return Promise.resolve(cfg || {}); } },
      lanListDevices: () => { try { return Promise.resolve(parseTabs(bridge.lanListDevices())); } catch (e) { return Promise.resolve([]); } },
      lanRemoveDevice: (deviceId) => { try { return Promise.resolve(parseTabs(bridge.lanRemoveDevice(deviceId || ''))); } catch (e) { return Promise.resolve([]); } },
      lanUpdateDeviceAutoSync: (deviceId, autoSync) => { try { return Promise.resolve(parseTabs(bridge.lanUpdateDeviceAutoSync(deviceId || '', !!autoSync))); } catch (e) { return Promise.resolve([]); } },
      lanUpdateDevice: (deviceId, patch) => { try { return Promise.resolve(parseTabs(bridge.lanUpdateDevice(deviceId || '', JSON.stringify(patch || {})))); } catch (e) { return Promise.resolve([]); } },
      lanPushConflictList: (deviceId) => {
        try {
          const s = bridge.lanPushConflictList(deviceId || '');
          const r = JSON.parse(s);
          if (r.ok && r.pending) { return new Promise((resolve) => { window.__androidLanPending = resolve; }); }
          return Promise.resolve(r || { ok: false, error: '解析失败' });
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '推送失败' }); }
      },
      onConflictRollback: (cb) => {
        window.__androidConflictRollback = function (itemId) {
          if (typeof cb === 'function') { try { cb(itemId); } catch (e) {} }
        };
        return () => { window.__androidConflictRollback = null; };
      },
      commitConflicts: () => {
        try {
          const s = bridge.syncCommitConflicts();
          const r = JSON.parse(s);
          if (r.ok && r.pending) { return new Promise((resolve) => { window.__androidConflictCommitPending = resolve; }); }
          return Promise.resolve(r || { ok: false, error: '解析失败' });
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '提交失败' }); }
      },
      getLogs: () => { try { return Promise.resolve(bridge.getLogs() || ''); } catch (e) { return Promise.resolve(''); } },
      clearLogs: () => { try { bridge.clearLogs(); } catch (e) {} return Promise.resolve(); },
      onConflictsChanged: (cb) => {
        window.__androidConflictsChanged = function () {
          if (typeof cb === 'function') { try { cb(); } catch (e) {} }
        };
        return () => { window.__androidConflictsChanged = null; };
      },
      lanPing: (host, port) => {
        try {
          const s = bridge.lanPing(host || '', port || 0);
          const r = JSON.parse(s);
          if (r.ok && r.pending) { return new Promise((resolve) => { window.__androidLanPending = resolve; }); }
          return Promise.resolve(r || { ok: false, error: '解析失败' });
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '连接失败' }); }
      },
      lanConnect: (host, port, token) => {
        try {
          const s = bridge.lanConnect(host || '', port || 0, token || '');
          const r = JSON.parse(s);
          if (r.ok && r.pending) { return new Promise((resolve) => { window.__androidLanPending = resolve; }); }
          return Promise.resolve(r || { ok: false, error: '解析失败' });
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '连接失败' }); }
      },
      lanPullData: (deviceId) => {
        try {
          const s = bridge.lanPullData(deviceId || '');
          const r = JSON.parse(s);
          if (r.ok && r.pending) { return new Promise((resolve) => { window.__androidLanPending = resolve; }); }
          return Promise.resolve(r || { ok: false, error: '解析失败' });
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '拉取失败' }); }
      },
      lanPushData: (deviceId) => {
        try {
          const s = bridge.lanPushData(deviceId || '');
          const r = JSON.parse(s);
          if (r.ok && r.pending) { return new Promise((resolve) => { window.__androidLanPending = resolve; }); }
          return Promise.resolve(r || { ok: false, error: '解析失败' });
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '推送失败' }); }
      },
      lanGetTabs: (deviceId) => {
        try {
          const s = bridge.lanGetTabs(deviceId || '');
          const r = JSON.parse(s);
          if (r.ok && r.pending) { return new Promise((resolve) => { window.__androidLanPending = resolve; }); }
          return Promise.resolve(r || { ok: false, error: '解析失败' });
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '获取标签失败' }); }
      },
      lanCloseTab: (deviceId, tabId) => {
        try {
          const s = bridge.lanCloseTab(deviceId || '', tabId || 0);
          const r = JSON.parse(s);
          if (r.ok && r.pending) { return new Promise((resolve) => { window.__androidLanPending = resolve; }); }
          return Promise.resolve(r || { ok: false, error: '解析失败' });
        } catch (e) { return Promise.resolve({ ok: false, error: e.message || '关闭失败' }); }
      },
      onLanDataImported: sub('lanDataImported'),
      onLanDevicesChanged: sub('lanDevicesChanged')
    };
  }

  let shell;
  if (window.browserShell) {
    shell = window.browserShell;
  } else if (window.AndroidBridge) {
    shell = buildAndroidShell(window.AndroidBridge);
  } else {
    shell = noopShell;
  }

  const $ = (id) => document.getElementById(id);

  const tabsEl = $('tabs');
  const newTabBtn = $('new-tab-btn');
  const addrInput = $('addr-input');
  const navBack = $('nav-back');
  const navForward = $('nav-forward');
  const navReload = $('nav-reload');
  const btnTts = $('btn-tts');
  const btnBookmark = $('btn-bookmark');
  const btnDownload = $('btn-download');
  const btnTabs = $('btn-tabs');
  const btnMenu = $('btn-menu');
  const tabCountEl = document.querySelector('#btn-tabs .tab-count');
  const winMin = $('win-min');
  const winMax = $('win-max');
  const winClose = $('win-close');
  const progressBar = $('progress-bar');
  const panelLayer = $('panel-layer');
  const bookmarkPanel = $('bookmark-panel');
  const bookmarkList = $('bookmark-list');
  const settingsPanel = $('settings-panel');
  const tabPanel = $('tab-panel');
  const tabList = $('tab-list');
  const menuPanel = $('menu-panel');
  const historySubmenuPanel = $('history-submenu-panel');
  const closedTabsPanel = $('closed-tabs-panel');
  const closedTabsList = $('closed-tabs-list');
  const historyPanel = $('history-panel');
  const historyList = $('history-list');
  const historySizeText = $('history-size-text');
  const historyDelToday = $('history-del-today');
  const historyDelWeek = $('history-del-week');
  const historyDelAll = $('history-del-all');
  const promptPanel = $('prompt-panel');
  const promptTitle = $('prompt-title');
  const promptInput = $('prompt-input');
  const promptBtnOk = $('prompt-btn-ok');
  const promptBtnCancel = $('prompt-btn-cancel');
  const promptCancelX = $('prompt-cancel-x');
  let promptCallback = null;
  const folderEditPanel = $('folder-edit-panel');
  const folderEditTitle = $('folder-edit-title');
  const folderEditName = $('folder-edit-name');
  const folderParentTrigger = $('folder-parent-trigger');
  const folderParentDropdown = $('folder-parent-dropdown');
  const folderParentLabel = folderParentTrigger ? folderParentTrigger.querySelector('.bm-parent-label') : null;
  const folderBtnDelete = $('folder-btn-delete');
  const folderBtnCancel = $('folder-btn-cancel');
  const folderBtnSave = $('folder-btn-save');
  let folderEditState = { mode: 'edit', folder: null, defaultParent: '', returnTo: 'bookmark' };
  let folderParentOptions = [];
  let folderParentValue = '';
  const syncPanel = $('sync-panel');
  const syncDeviceNameInput = $('sync-device-name');
  const syncDeviceIdEl = $('sync-device-id');
  const syncDeviceSaveBtn = $('sync-device-save');
  const syncWebdavUrl = $('sync-webdav-url');
  const syncWebdavUser = $('sync-webdav-user');
  const syncWebdavPass = $('sync-webdav-pass');
  const syncWebdavDir = $('sync-webdav-dir');
  const syncWebdavAuto = $('sync-webdav-auto');
  const syncWebdavStatus = $('sync-webdav-status');
  const syncWebdavSaveBtn = $('sync-webdav-save');
  const syncWebdavTestBtn = $('sync-webdav-test');
  const syncWebdavUploadBtn = $('sync-webdav-upload');
  const syncWebdavPullBtn = $('sync-webdav-pull');
  const syncRemoteList = $('sync-remote-list');
  const syncExportFileBtn = $('sync-export-file');
  const syncExportClipBtn = $('sync-export-clip');
  const syncImportFileBtn = $('sync-import-file');
  const syncImportClipBtn = $('sync-import-clip');
  const syncImportFileInput = $('sync-import-file-input');
  const importModePanel = $('import-mode-panel');
  const importModeMergeBtn = $('import-mode-merge');
  const importModeOverwriteBtn = $('import-mode-overwrite');
  const conflictsPanel = $('conflicts-panel');
  const conflictsList = $('conflicts-list');
  const conflictsSummary = $('conflicts-summary');
  const conflictsClear = $('conflicts-clear');
  const conflictsBatchLocal = $('conflicts-batch-local');
  const conflictsBatchRemote = $('conflicts-batch-remote');
  const syncOpenConflicts = $('sync-open-conflicts');
  const syncConflictsCount = $('sync-conflicts-count');
  const lanStatusLine = $('lan-status-line');
  const lanPortInput = $('lan-port-input');
  const lanEnableSwitch = $('lan-enable-switch');
  const lanCopyTokenBtn = $('lan-copy-token');
  const lanConnectHost = $('lan-connect-host');
  const lanConnectPort = $('lan-connect-port');
  const lanConnectToken = $('lan-connect-token');
  const lanConnectBtn = $('lan-connect-btn');
  const lanDevicesList = $('lan-devices-list');
  const lanTabsPanel = $('lan-tabs-panel');
  const lanTabsDeviceSelect = $('lan-tabs-device-select');
  const lanTabsRefresh = $('lan-tabs-refresh');
  const lanTabsList = $('lan-tabs-list');
  const confirmPanel = $('confirm-panel');
  const confirmTitle = $('confirm-title');
  const confirmMessage = $('confirm-message');
  const confirmBtnOk = $('confirm-btn-ok');
  const confirmBtnCancel = $('confirm-btn-cancel');
  const lanDeviceEditPanel = $('lan-device-edit-panel');
  const lanEditName = $('lan-edit-name');
  const lanEditHost = $('lan-edit-host');
  const lanEditPort = $('lan-edit-port');
  const lanEditToken = $('lan-edit-token');
  const lanEditAlts = $('lan-edit-alts');
  const lanEditAddAlt = $('lan-edit-add-alt');
  const lanEditCancel = $('lan-edit-cancel');
  const lanEditSave = $('lan-edit-save');
  let lanEditDeviceId = null;
  const logsPanel = $('logs-panel');
  const logsContent = $('logs-content');
  const logsRefreshBtn = $('logs-refresh');
  const logsCopyBtn = $('logs-copy');
  const logsClearBtn = $('logs-clear');
  const bookmarkEditPanel = $('bookmark-edit-panel');
  const bmEditTitle = $('bm-edit-title');
  const bmEditName = $('bm-edit-name');
  const bmParentTrigger = $('bm-parent-trigger');
  const bmParentDropdown = $('bm-parent-dropdown');
  const bmParentLabel = bmParentTrigger ? bmParentTrigger.querySelector('.bm-parent-label') : null;
  let bmParentOptions = [];
  let bmParentValue = '';
  const bmEditParent = $('bm-edit-parent');
  const bmBtnSecondary = $('bm-btn-secondary');
  const bmBtnPrimary = $('bm-btn-primary');
  const bmTagInput = $('bm-tag-input');
  const bmTagsWrap = $('bm-tags-wrap');
  const bmTagDropdown = $('bm-tag-dropdown');
  const setTtsEngine = $('set-tts-engine');
  const setTtsRate = $('set-tts-rate');
  const setTtsRateVal = $('set-tts-rate-val');
  const setTtsBlockSize = $('set-tts-block-size');
  const setTtsScrollRatio = $('set-tts-scroll-ratio');
  const setTtsScrollRatioVal = $('set-tts-scroll-ratio-val');

  const BASE_UI_HEIGHT = 80;

  let lastTabs = [];
  let panelOpen = null;
  let panelReturnTo = null;
  let panelReturnToStack = [];
  let folderEditSnapshot = null;
  let pendingParentOverride = null;
  let ttsState = 'idle';
  let ttsIndex = 0;
  let ttsTotal = 0;

  function syncUiHeight() {
    const h = panelOpen !== null ? 2000 : BASE_UI_HEIGHT;
    shell.setUiHeight(h).catch(() => {});
    const isAndroid = document.body.classList.contains('android');
    panelLayer.style.top = isAndroid ? '50px' : BASE_UI_HEIGHT + 'px';
    const androidBar = document.getElementById('android-tts-bar');
    if (androidBar) {
      androidBar.style.visibility = (panelOpen !== null) ? 'hidden' : '';
    }
    if (window.AndroidBridge && typeof window.AndroidBridge.setOverlayActive === 'function') {
      try { window.AndroidBridge.setOverlayActive(panelOpen !== null); } catch (e) {}
    }
  }

  // ── 窗口控制 ──
  winMin.addEventListener('click', () => shell.minimize());
  winMax.addEventListener('click', () => shell.toggleMaximize());
  winClose.addEventListener('click', () => shell.close());

  // ── 标签渲染 ──
  function renderTabs(list) {
    const prevActive = lastTabs.find(t => t.active);
    lastTabs = list || [];
    const nextActive = lastTabs.find(t => t.active);

    if (prevActive && nextActive && prevActive.id !== nextActive.id) {
      if (ttsState !== 'idle') {
        ttsState = 'idle';
        updateTtsButton();
      }
    }

    if (tabCountEl) {
      const n = lastTabs.length;
      tabCountEl.textContent = n > 99 ? '99+' : String(n);
    }
    if (panelOpen === 'tab') renderTabPanel();
    tabsEl.innerHTML = '';
    if (!lastTabs.length) {
      addrInput.value = '';
      if (lastActiveUrlForBm !== '') {
        lastActiveUrlForBm = '';
        updateBookmarkButtonState();
      }
      return;
    }
    if (nextActive && document.activeElement !== addrInput) {
      addrInput.value = nextActive.url && nextActive.url !== 'about:blank' ? nextActive.url : '';
    }
    lastTabs.forEach(t => {
      const el = document.createElement('div');
      el.className = 'tab' + (t.active ? ' active' : '');
      el.title = (t.title || '') + (t.url ? '\n' + t.url : '');
      const title = document.createElement('span');
      title.className = 'tab-title';
      title.textContent = t.title || '新标签页';
      const closeBtn = document.createElement('span');
      closeBtn.className = 'tab-close';
      closeBtn.textContent = '✕';
      closeBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        console.log('[closeTab] click id=' + t.id);
        try {
          const p = shell.closeTab(t.id);
          Promise.resolve(p).then((r) => {
            console.log('[closeTab] result=' + JSON.stringify(r));
            if (r && r.needConfirm) handleCloseTabConfirm(t.id, r.link);
          }).catch((err) => { console.error('[closeTab] error: ' + (err && err.message ? err.message : err)); });
        } catch (err) {
          console.error('[closeTab] sync error: ' + (err && err.message ? err.message : err));
        }
      });
      el.appendChild(title);
      el.appendChild(closeBtn);
      el.addEventListener('click', () => shell.switchTab(t.id));
      tabsEl.appendChild(el);
    });
    const activeUrl = nextActive ? (nextActive.url || '') : '';
    if (activeUrl !== lastActiveUrlForBm) {
      lastActiveUrlForBm = activeUrl;
      updateBookmarkButtonState();
    }
  }

  shell.onTabsUpdated(renderTabs);
  shell.getTabList().then(renderTabs).catch(() => {});

  newTabBtn.addEventListener('click', () => {
    shell.createTab('').catch(() => {});
  });

  // ── 地址栏导航 ──
  function normalizeUrl(input) {
    const s = (input || '').trim();
    if (!s) return '';
    if (/^[a-zA-Z][a-zA-Z0-9+.-]*:\/\//.test(s)) return s;
    if (/^[^\s]+\.[^\s]+$/.test(s) && s.indexOf(' ') === -1) {
      return 'https://' + s;
    }
    return 'https://www.baidu.com/s?wd=' + encodeURIComponent(s);
  }

  function doNavigate() {
    const url = normalizeUrl(addrInput.value);
    console.log('[app.js] doNavigate url=' + url);
    if (!url) return;
    if (!window.browserShell && !window.AndroidBridge) {
      if (typeof toast === 'function') toast('原生桥接未加载，网页无法加载', 3000);
      addrInput.blur();
      return;
    }
    try {
      shell.navigate(url).catch(() => {});
    } catch (e) {
      if (typeof toast === 'function') toast('navigate 异常：' + (e && e.message ? e.message : e), 3000);
    }
    addrInput.blur();
  }

  addrInput.addEventListener('keydown', (e) => {
    if (e.key === 'Enter') doNavigate();
    else if (e.key === 'Escape') addrInput.blur();
  });

  navBack.addEventListener('click', () => shell.goBack().catch(() => {}));
  navForward.addEventListener('click', () => shell.goForward().catch(() => {}));
  navReload.addEventListener('click', () => shell.reload().catch(() => {}));

  if (typeof shell.onShortcutFocusAddress === 'function') {
    shell.onShortcutFocusAddress(() => {
      addrInput.focus();
      addrInput.select();
    });
  }

  navBack.disabled = true;
  navForward.disabled = true;

  shell.onNavState((state) => {
    navBack.disabled = !state.canGoBack;
    navForward.disabled = !state.canGoForward;
  });

  // ── 进度条 ──
  shell.onProgress((info) => {
    if (info.state === 'loading') {
      progressBar.classList.remove('done');
      progressBar.classList.add('loading');
    } else if (info.state === 'done') {
      progressBar.classList.remove('loading');
      progressBar.classList.add('done');
      setTimeout(() => { progressBar.classList.remove('done'); }, 400);
    }
  });

  // ── Toast ──
  let toastEl = null;
  let toastTimer = null;
  function toast(msg, ms) {
    if (!toastEl) {
      toastEl = document.createElement('div');
      toastEl.style.cssText = 'position:fixed;left:50%;top:6px;transform:translateX(-50%);background:rgba(0,0,0,0.85);color:#fff;padding:6px 16px;border-radius:14px;font-size:12px;z-index:9999;pointer-events:none;max-width:60%;text-align:center;line-height:1.2;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;';
      document.body.appendChild(toastEl);
    }
    toastEl.textContent = msg;
    toastEl.style.display = 'block';
    if (toastTimer) clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { toastEl.style.display = 'none'; }, ms || 2500);
  }

  shell.onDownloadDone((info) => {
    if (info.state === 'completed') {
      toast('已下载：' + info.filename + '（保存到程序目录 Downloads）', 3500);
    } else if (info.state === 'cancelled') {
      toast('下载已取消', 2000);
    } else {
      toast('下载失败：' + info.filename, 3000);
    }
  });

  shell.onDownloadBlocked((info) => {
    const kind = info.kind === 'blob' ? 'blob' : 'data';
    toast('该网页使用了 ' + kind + ' 下载方式，暂不支持；普通下载会存到程序目录 Downloads。', 4500);
  });

  btnDownload.addEventListener('click', () => {
    toast('点击网页中的下载链接即可；文件会保存到程序目录的 Downloads 文件夹。', 3000);
  });

  // ── 面板控制 ──
  async function openPanel(name, returnTo) {
    if (panelOpen === name && !returnTo) {
      await closePanel();
      return;
    }
    if (panelOpen !== null) {
      panelReturnToStack.push({ name: panelOpen, returnTo: panelReturnTo });
    }
    panelOpen = name;
    panelReturnTo = returnTo || null;
    panelLayer.classList.remove('hidden');
    bookmarkPanel.classList.toggle('hidden', name !== 'bookmark');
    settingsPanel.classList.toggle('hidden', name !== 'settings');
    tabPanel.classList.toggle('hidden', name !== 'tab');
    menuPanel.classList.toggle('hidden', name !== 'menu');
    historySubmenuPanel.classList.toggle('hidden', name !== 'history-submenu');
    closedTabsPanel.classList.toggle('hidden', name !== 'closed-tabs');
    historyPanel.classList.toggle('hidden', name !== 'history');
    bookmarkEditPanel.classList.toggle('hidden', name !== 'bookmark-edit');
    folderEditPanel.classList.toggle('hidden', name !== 'folder-edit');
    promptPanel.classList.toggle('hidden', name !== 'prompt');
    if (syncPanel) syncPanel.classList.toggle('hidden', name !== 'sync');
    if (importModePanel) importModePanel.classList.toggle('hidden', name !== 'import-mode');
    if (conflictsPanel) conflictsPanel.classList.toggle('hidden', name !== 'conflicts');
    if (lanTabsPanel) lanTabsPanel.classList.toggle('hidden', name !== 'lan-tabs');
    if (logsPanel) logsPanel.classList.toggle('hidden', name !== 'logs');
    if (lanDeviceEditPanel) lanDeviceEditPanel.classList.toggle('hidden', name !== 'lan-device-edit');
    if (confirmPanel) confirmPanel.classList.toggle('hidden', name !== 'confirm');
    syncUiHeight();
    if (name === 'bookmark') {
      if (bmManageMode) toggleBmManageMode(false);
      renderBookmarks();
    }
    if (name === 'tab') renderTabPanel();
    if (name === 'closed-tabs') renderClosedTabs();
    if (name === 'history') renderHistory();
    if (name === 'bookmark-edit') renderBookmarkEdit();
    if (name === 'folder-edit') renderFolderEdit();
    if (name === 'sync') renderSyncPanel();
    if (name === 'conflicts') renderConflicts();
    if (name === 'lan-tabs') startLanTabsPanel();
    if (name === 'logs') renderLogs();
    if (name === 'lan-device-edit') renderLanDeviceEdit();
  }

  function commitConflictsOnClose() {
    if (typeof shell.commitConflicts !== 'function') return;
    shell.commitConflicts().then((r) => {
      if (r && r.ok) {
        if (r.pruned) toast('冲突已同步', 2000);
      } else {
        toast('推送失败，已回滚（对方设备可能未连接）', 3500);
      }
      if (typeof updateSyncConflictsCount === 'function') updateSyncConflictsCount();
      if (panelOpen === 'conflicts') renderConflicts();
    }).catch(() => {});
  }

  async function closePanel() {
    if (panelOpen === null) return;
    const closingName = panelOpen;
    if (closingName === 'conflicts') {
      commitConflictsOnClose();
    }
    if (panelReturnTo) {
      if (panelReturnToStack.length > 0) {
        const top = panelReturnToStack.pop();
        panelOpen = top.name;
        panelReturnTo = top.returnTo;
      } else {
        panelOpen = panelReturnTo;
        panelReturnTo = null;
      }
      const prev = panelOpen;
      if (bookmarkEditPanel) bookmarkEditPanel.classList.add('hidden');
      if (folderEditPanel) folderEditPanel.classList.add('hidden');
      if (promptPanel) promptPanel.classList.add('hidden');
      if (folderParentDropdown) folderParentDropdown.classList.add('hidden');
      if (folderParentTrigger) folderParentTrigger.classList.remove('open');
      promptCallback = null;
      if (bookmarkPanel) bookmarkPanel.classList.toggle('hidden', prev !== 'bookmark');
      if (settingsPanel) settingsPanel.classList.toggle('hidden', prev !== 'settings');
      if (tabPanel) tabPanel.classList.toggle('hidden', prev !== 'tab');
      if (historyPanel) historyPanel.classList.toggle('hidden', prev !== 'history');
      if (closedTabsPanel) closedTabsPanel.classList.toggle('hidden', prev !== 'closed-tabs');
      if (bookmarkEditPanel) bookmarkEditPanel.classList.toggle('hidden', prev !== 'bookmark-edit');
      if (folderEditPanel) folderEditPanel.classList.toggle('hidden', prev !== 'folder-edit');
      if (syncPanel) syncPanel.classList.toggle('hidden', prev !== 'sync');
      if (importModePanel) importModePanel.classList.toggle('hidden', prev !== 'import-mode');
      if (conflictsPanel) conflictsPanel.classList.toggle('hidden', prev !== 'conflicts');
      if (lanTabsPanel) lanTabsPanel.classList.toggle('hidden', prev !== 'lan-tabs');
      if (logsPanel) logsPanel.classList.toggle('hidden', prev !== 'logs');
      if (lanDeviceEditPanel) lanDeviceEditPanel.classList.toggle('hidden', prev !== 'lan-device-edit');
      if (confirmPanel) confirmPanel.classList.toggle('hidden', prev !== 'confirm');
      if (closingName === 'lan-tabs') stopLanTabsPanel();
      if (prev === 'bookmark') renderBookmarks();
      const _ov = pendingParentOverride;
      pendingParentOverride = null;
      if (prev === 'folder-edit') {
        if (folderEditSnapshot) {
          folderEditState = folderEditSnapshot;
          folderEditSnapshot = null;
        }
        renderFolderEdit(_ov);
      }
      if (prev === 'bookmark-edit') renderBookmarkEdit(_ov);
      syncUiHeight();
      return;
    }
    panelOpen = null;
    panelReturnToStack = [];
    folderEditSnapshot = null;
    panelLayer.classList.add('hidden');
    bookmarkPanel.classList.add('hidden');
    settingsPanel.classList.add('hidden');
    tabPanel.classList.add('hidden');
    menuPanel.classList.add('hidden');
    historySubmenuPanel.classList.add('hidden');
    closedTabsPanel.classList.add('hidden');
    historyPanel.classList.add('hidden');
    bookmarkEditPanel.classList.add('hidden');
    folderEditPanel.classList.add('hidden');
    if (folderParentDropdown) folderParentDropdown.classList.add('hidden');
    if (folderParentTrigger) folderParentTrigger.classList.remove('open');
    promptPanel.classList.add('hidden');
    if (syncPanel) syncPanel.classList.add('hidden');
    if (importModePanel) importModePanel.classList.add('hidden');
    if (conflictsPanel) conflictsPanel.classList.add('hidden');
    if (lanTabsPanel) lanTabsPanel.classList.add('hidden');
    if (logsPanel) logsPanel.classList.add('hidden');
    if (lanDeviceEditPanel) lanDeviceEditPanel.classList.add('hidden');
    if (confirmPanel) confirmPanel.classList.add('hidden');
    if (closingName === 'lan-tabs') stopLanTabsPanel();
    promptCallback = null;
    syncUiHeight();
  }

  // ── 文件夹编辑弹窗 ──
  function buildFolderOptionsExcluding(list, excludeId) {
    const excluded = new Set();
    if (excludeId) {
      excluded.add(excludeId);
      const queue = [excludeId];
      while (queue.length > 0) {
        const cur = queue.shift();
        for (const x of list) {
          if (x.parentId === cur) {
            excluded.add(x.id);
            if (x.type === 'folder') queue.push(x.id);
          }
        }
      }
    }
    const opts = [{ id: '', label: '根目录' }];
    const byParent = new Map();
    for (const x of (list || [])) {
      if (x.type !== 'folder') continue;
      if (excluded.has(x.id)) continue;
      const p = x.parentId || '';
      if (!byParent.has(p)) byParent.set(p, []);
      byParent.get(p).push(x);
    }
    function walk(parentId, depth) {
      const children = byParent.get(parentId) || [];
      for (const f of children) {
        const indent = '　'.repeat(depth);
        opts.push({ id: f.id, label: indent + (f.name || '文件夹') });
        walk(f.id, depth + 1);
      }
    }
    walk('', 0);
    return opts;
  }

  function setFolderParentValue(id) {
    folderParentValue = id || '';
    const opt = folderParentOptions.find(o => o.id === folderParentValue) || folderParentOptions[0];
    if (folderParentLabel) folderParentLabel.textContent = opt ? opt.label : '根目录';
    renderFolderParentDropdown();
  }

  function positionFolderParentDropdown() {
    if (!folderParentDropdown || !folderParentTrigger) return;
    if (folderParentDropdown.classList.contains('hidden')) return;
    const rect = folderParentTrigger.getBoundingClientRect();
    const winW = window.innerWidth;
    const winH = window.innerHeight;
    let left = rect.left;
    const width = rect.width;
    if (left + width > winW - 8) left = winW - width - 8;
    if (left < 8) left = 8;
    folderParentDropdown.style.left = left + 'px';
    folderParentDropdown.style.width = width + 'px';
    folderParentDropdown.style.top = rect.bottom + 2 + 'px';
    const dropH = folderParentDropdown.offsetHeight || 0;
    if (rect.bottom + 2 + dropH > winH - 8) {
      if (rect.top - dropH - 2 > 8) {
        folderParentDropdown.style.top = (rect.top - dropH - 2) + 'px';
      } else {
        const maxH = Math.max(80, winH - rect.top - 16);
        folderParentDropdown.style.maxHeight = maxH + 'px';
      }
    } else {
      folderParentDropdown.style.maxHeight = '220px';
    }
  }

  function renderFolderParentDropdown() {
    if (!folderParentDropdown) return;
    folderParentDropdown.innerHTML = '';
    folderParentOptions.forEach(o => {
      const el = document.createElement('div');
      el.className = 'bm-parent-option' + (o.id === folderParentValue ? ' selected' : '');
      el.textContent = o.label;
      el.addEventListener('mousedown', (ev) => {
        ev.preventDefault();
        setFolderParentValue(o.id);
        folderParentDropdown.classList.add('hidden');
        if (folderParentTrigger) folderParentTrigger.classList.remove('open');
      });
      folderParentDropdown.appendChild(el);
    });
    folderParentDropdown.style.maxHeight = '220px';
    if (!folderParentDropdown.classList.contains('hidden')) positionFolderParentDropdown();
  }

  function toggleFolderParentDropdown() {
    if (!folderParentDropdown || !folderParentTrigger) return;
    const isHidden = folderParentDropdown.classList.contains('hidden');
    if (isHidden) {
      renderFolderParentDropdown();
      folderParentDropdown.classList.remove('hidden');
      folderParentTrigger.classList.add('open');
      positionFolderParentDropdown();
    } else {
      folderParentDropdown.classList.add('hidden');
      folderParentTrigger.classList.remove('open');
    }
  }

  function openFolderEdit(folder, mode, defaultParent, returnTo) {
    if (mode === 'create' && panelOpen === 'folder-edit' && !folderEditSnapshot) {
      folderEditSnapshot = {
        mode: folderEditState.mode,
        folder: folderEditState.folder,
        defaultParent: folderEditState.defaultParent,
        returnTo: folderEditState.returnTo
      };
    }
    folderEditState.mode = mode || 'edit';
    folderEditState.folder = folder || null;
    folderEditState.defaultParent = defaultParent || '';
    folderEditState.returnTo = returnTo || 'bookmark';
    openPanel('folder-edit', folderEditState.returnTo);
  }

  function renderFolderEdit(overrideParent) {
    const isCreate = folderEditState.mode === 'create';
    const f = folderEditState.folder;
    if (!isCreate && !f) return;
    if (folderEditTitle) folderEditTitle.textContent = isCreate ? '新建文件夹' : '编辑文件夹';
    if (folderEditName) folderEditName.value = isCreate ? '新建文件夹' : (f.name || '');
    shell.getBookmarksTree().then((list) => {
      if (isCreate) {
        folderParentOptions = buildFolderOptions(list);
        setFolderParentValue(folderEditState.defaultParent);
      } else {
        folderParentOptions = buildFolderOptionsExcluding(list, f.id);
        const curParent = (overrideParent !== undefined && overrideParent !== null) ? overrideParent : (f.parentId || '');
        setFolderParentValue(curParent);
      }
    }).catch(() => {});
    if (folderBtnDelete) folderBtnDelete.style.display = isCreate ? 'none' : '';
  }

  if (folderParentTrigger) {
    folderParentTrigger.addEventListener('click', (e) => {
      e.stopPropagation();
      toggleFolderParentDropdown();
    });
    folderParentTrigger.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); toggleFolderParentDropdown(); }
      else if (e.key === 'Escape') { folderParentDropdown.classList.add('hidden'); folderParentTrigger.classList.remove('open'); }
    });
  }

  document.addEventListener('mousedown', (e) => {
    if (!folderParentDropdown || folderParentDropdown.classList.contains('hidden')) return;
    if (folderParentDropdown.contains(e.target)) return;
    if (folderParentTrigger && folderParentTrigger.contains(e.target)) return;
    folderParentDropdown.classList.add('hidden');
    if (folderParentTrigger) folderParentTrigger.classList.remove('open');
  });

  window.addEventListener('resize', positionFolderParentDropdown);

  if (folderBtnCancel) folderBtnCancel.addEventListener('click', () => closePanel());

  if (folderBtnSave) {
    folderBtnSave.addEventListener('click', async () => {
      const isCreate = folderEditState.mode === 'create';
      const newName = (folderEditName && folderEditName.value.trim()) || '新建文件夹';
      const newParent = folderParentValue || '';
      if (isCreate) {
        const newList = await shell.createFolder(newName, newParent).catch(() => []);
        const newFolder = (newList || []).find(x => x.type === 'folder' && x.name === newName && (x.parentId || '') === newParent);
        pendingParentOverride = newFolder ? newFolder.id : newParent;
        closePanel();
        return;
      }
      const f = folderEditState.folder;
      if (!f || typeof f.id !== 'string' || !f.id.trim()) { closePanel(); return; }
      try {
        if (newName !== (f.name || '')) {
          await shell.renameFolder(f.id, newName).catch(() => {});
        }
        if ((f.parentId || '') !== newParent) {
          await shell.moveBookmark(f.id, newParent, null).catch(() => {});
        }
        closePanel();
        renderBookmarks();
      } catch (err) {}
    });
  }

  const bmNewFolderInline = document.getElementById('bm-new-folder-inline');
  if (bmNewFolderInline) {
    bmNewFolderInline.addEventListener('click', () => {
      if (bmParentDropdown) bmParentDropdown.classList.add('hidden');
      if (bmParentTrigger) bmParentTrigger.classList.remove('open');
      openFolderEdit(null, 'create', bmParentValue || '', 'bookmark-edit');
    });
  }

  const folderNewFolderInline = document.getElementById('folder-new-folder-inline');
  if (folderNewFolderInline) {
    folderNewFolderInline.addEventListener('click', () => {
      if (folderParentDropdown) folderParentDropdown.classList.add('hidden');
      if (folderParentTrigger) folderParentTrigger.classList.remove('open');
      openFolderEdit(null, 'create', folderParentValue || '', 'folder-edit');
    });
  }

  if (folderBtnDelete) {
    folderBtnDelete.addEventListener('click', async () => {
      const f = folderEditState.folder;
      if (!f || typeof f.id !== 'string' || !f.id.trim()) return;
      if (!(await showConfirm('删除文件夹', '删除文件夹「' + (f.name || '') + '」及其全部内容？'))) return;
      await shell.deleteFolder(f.id).catch(() => {});
      closePanel();
      renderBookmarks();
      updateBookmarkButtonState();
    });
  }

  // ── 数据同步/备份面板 ──
  async function renderSyncPanel() {
    try {
      const device = await shell.getDevice().catch(() => ({}));
      if (syncDeviceNameInput) syncDeviceNameInput.value = device.deviceName || '';
      if (syncDeviceIdEl) syncDeviceIdEl.textContent = device.deviceId || '';
      const webdav = await shell.getWebdav().catch(() => ({}));
      if (syncWebdavUrl) syncWebdavUrl.value = webdav.url || '';
      if (syncWebdavUser) syncWebdavUser.value = webdav.username || '';
      if (syncWebdavPass) syncWebdavPass.value = webdav.password || '';
      if (syncWebdavDir) syncWebdavDir.value = webdav.remoteDir || 'portablebrowser/';
      if (syncWebdavAuto) syncWebdavAuto.checked = !!webdav.autoSync;
      if (syncWebdavStatus) syncWebdavStatus.textContent = '';
      if (syncRemoteList) { syncRemoteList.classList.add('hidden'); syncRemoteList.innerHTML = ''; }
      if (typeof updateSyncConflictsCount === 'function') updateSyncConflictsCount();
      if (typeof refreshLanStatus === 'function') refreshLanStatus();
      if (typeof refreshLanDevices === 'function') refreshLanDevices();
    } catch (e) {}
  }

  if (syncDeviceSaveBtn) {
    syncDeviceSaveBtn.addEventListener('click', async () => {
      const name = (syncDeviceNameInput && syncDeviceNameInput.value.trim()) || '';
      if (!name) { toast('设备名不能为空', 2000); return; }
      const d = await shell.setDeviceName(name).catch(() => null);
      if (d && syncDeviceNameInput) syncDeviceNameInput.value = d.deviceName || name;
      toast('设备名已保存', 1500);
    });
  }

  if (syncWebdavSaveBtn) {
    syncWebdavSaveBtn.addEventListener('click', async () => {
      const cfg = {
        url: (syncWebdavUrl && syncWebdavUrl.value.trim()) || '',
        username: (syncWebdavUser && syncWebdavUser.value.trim()) || '',
        password: (syncWebdavPass && syncWebdavPass.value) || '',
        remoteDir: (syncWebdavDir && syncWebdavDir.value.trim()) || 'portablebrowser/',
        autoSync: !!(syncWebdavAuto && syncWebdavAuto.checked)
      };
      await shell.setWebdav(cfg).catch(() => {});
      toast('配置已保存', 1500);
    });
  }

  function renderWebdavDevices(devices) {
    if (!syncRemoteList) return;
    syncRemoteList.innerHTML = '';
    if (!devices || !devices.length) {
      const empty = document.createElement('div');
      empty.style.cssText = 'padding:12px;text-align:center;color:#999;font-size:12px;';
      empty.textContent = '云端没有其它设备的数据';
      syncRemoteList.appendChild(empty);
      syncRemoteList.classList.remove('hidden');
      return;
    }
    devices.forEach(dev => {
      const item = document.createElement('div');
      item.className = 'sync-remote-item';
      const idLabel = document.createElement('span');
      const shortId = (dev.deviceId || '').substring(0, 8);
      const nameLabel = dev.deviceName ? (dev.deviceName + (dev.isSelf ? '（当前设备）' : '') + ' · ' + shortId + '…') : ('设备 ' + shortId + '…' + (dev.isSelf ? '（当前设备）' : ''));
      idLabel.textContent = nameLabel;
      const meta = document.createElement('span');
      meta.className = 'sync-remote-meta';
      meta.textContent = dev.isSelf ? '点击恢复自身备份' : '点击拉取';
      item.appendChild(idLabel);
      item.appendChild(meta);
      item.addEventListener('click', async () => {
        if (typeof shell.webdavPull !== 'function') return;
        toast('正在拉取设备 ' + shortId + ' 的数据...', 2000);
        const pr = await shell.webdavPull(dev.deviceId, dev.fileName).catch(() => ({ ok: false, error: '未知错误' }));
        if (!pr || !pr.ok) {
          toast('拉取失败：' + ((pr && pr.error) || '未知错误'), 3500);
          return;
        }
        if (!pr.payload || typeof pr.payload !== 'object' || !pr.payload.data) {
          toast('数据格式无效', 2500);
          return;
        }
        pendingImportPayload = pr.payload;
        pendingImportSource = 'webdav';
        openPanel('import-mode', 'sync');
      });
      syncRemoteList.appendChild(item);
    });
    syncRemoteList.classList.remove('hidden');
  }

  if (syncWebdavTestBtn) {
    syncWebdavTestBtn.addEventListener('click', async () => {
      if (typeof shell.webdavTest !== 'function') { toast('当前平台不支持', 2000); return; }
      toast('正在测试连接...', 1500);
      const r = await shell.webdavTest().catch(() => ({ ok: false, error: '未知错误' }));
      if (r && r.ok) toast('WebDAV 连接正常', 2500);
      else toast('连接失败：' + ((r && r.error) || '未知错误'), 3500);
    });
  }
  if (syncWebdavUploadBtn) {
    syncWebdavUploadBtn.addEventListener('click', async () => {
      if (typeof shell.webdavUpload !== 'function') { toast('当前平台不支持', 2000); return; }
      toast('正在上传...', 1500);
      const r = await shell.webdavUpload().catch(() => ({ ok: false, error: '未知错误' }));
      if (r && r.ok) toast('已上传到云端', 2500);
      else toast('上传失败：' + ((r && r.error) || '未知错误'), 3500);
    });
  }
  if (syncWebdavPullBtn) {
    syncWebdavPullBtn.addEventListener('click', async () => {
      if (typeof shell.webdavListDevices !== 'function') { toast('当前平台不支持', 2000); return; }
      toast('正在拉取云端设备列表...', 1500);
      const r = await shell.webdavListDevices().catch(() => ({ ok: false, error: '未知错误' }));
      if (!r || !r.ok) {
        toast('拉取失败：' + ((r && r.error) || '未知错误'), 3500);
        return;
      }
      renderWebdavDevices(r.devices || []);
    });
  }
  if (syncExportFileBtn) {
    syncExportFileBtn.addEventListener('click', async () => {
      if (typeof shell.exportSyncFile !== 'function') { toast('当前平台不支持', 2000); return; }
      const r = await shell.exportSyncFile().catch(() => ({ ok: false }));
      if (r && r.ok) toast('已导出到：' + (r.path || '文件'), 3000);
      else if (r && r.canceled) toast('已取消', 1500);
      else toast('导出失败：' + ((r && r.error) || '未知错误'), 3000);
    });
  }
  if (syncExportClipBtn) {
    syncExportClipBtn.addEventListener('click', async () => {
      if (typeof shell.exportSyncClip !== 'function') { toast('当前平台不支持', 2000); return; }
      const r = await shell.exportSyncClip().catch(() => ({ ok: false }));
      if (r && r.ok) toast('已复制到剪贴板', 2000);
      else toast('复制失败：' + ((r && r.error) || '未知错误'), 3000);
    });
  }
  let pendingImportPayload = null;
  let pendingImportSource = '';

  async function doImportStart(source) {
    if (typeof shell.importSyncFile !== 'function' && source === 'file') { toast('当前平台不支持从文件导入', 2000); return; }
    if (typeof shell.importSyncClip !== 'function' && source === 'clip') { toast('当前平台不支持从剪贴板导入', 2000); return; }
    let r;
    try {
      r = (source === 'file') ? await shell.importSyncFile() : await shell.importSyncClip();
    } catch (e) {
      toast('读取失败：' + (e && e.message ? e.message : e), 3000);
      return;
    }
    if (!r || !r.ok) {
      if (r && r.canceled) toast('已取消', 1500);
      else toast('读取失败：' + ((r && r.error) || '未知错误'), 3000);
      return;
    }
    if (!r.payload || typeof r.payload !== 'object') {
      toast('导入数据格式无效', 2500);
      return;
    }
    pendingImportPayload = r.payload;
    pendingImportSource = source;
    openPanel('import-mode', 'sync');
  }

  async function doImportApply(mode) {
    if (!pendingImportPayload) { closePanel(); return; }
    if (typeof shell.applySyncImport !== 'function') { toast('当前平台不支持导入', 2000); return; }
    const payload = pendingImportPayload;
    const source = pendingImportSource;
    pendingImportPayload = null;
    pendingImportSource = '';
    let r;
    try {
      r = await shell.applySyncImport(payload, mode, source);
    } catch (e) {
      toast('应用失败：' + (e && e.message ? e.message : e), 3000);
      closePanel();
      return;
    }
    if (r && r.ok) {
      const stats = r.stats || {};
      const conflicts = Array.isArray(r.conflicts) ? r.conflicts.length : 0;
      let msg = '导入完成';
      if (mode === 'overwrite') msg += '（覆盖）';
      msg += ' · 书签 ' + (stats.bookmarks || 0) + ' · 历史 ' + (stats.history || 0);
      if (conflicts > 0) msg += ' · ' + conflicts + ' 项冲突';
      toast(msg, 4500);
      renderBookmarks();
      updateBookmarkButtonState();
      if (typeof updateSyncConflictsCount === 'function') updateSyncConflictsCount();
      await closePanel();
      if (conflicts > 0) {
        await openPanel('conflicts', 'sync');
      }
    } else {
      toast('导入失败：' + ((r && r.error) || '未知错误'), 3000);
      await closePanel();
    }
  }

  if (syncImportFileBtn) syncImportFileBtn.addEventListener('click', () => doImportStart('file'));
  if (syncImportClipBtn) syncImportClipBtn.addEventListener('click', () => doImportStart('clip'));

  // ── 局域网同步 ──
  let lanTabsPollTimer = null;
  const lanDeviceStatus = {};

  let confirmResolve = null;
  function showConfirm(title, message) {
    return new Promise((resolve) => {
      confirmResolve = resolve;
      if (confirmTitle) confirmTitle.textContent = title || '确认';
      if (confirmMessage) confirmMessage.textContent = message || '';
      openPanel('confirm', panelOpen);
    });
  }
  function resolveConfirm(ok) {
    const r = confirmResolve;
    confirmResolve = null;
    if (r) { try { r(!!ok); } catch (e) {} }
    closePanel();
  }
  if (confirmBtnOk) confirmBtnOk.addEventListener('click', () => resolveConfirm(true));
  if (confirmBtnCancel) confirmBtnCancel.addEventListener('click', () => resolveConfirm(false));

  function handleCloseTabConfirm(tabId, link) {
    if (!link) return;
    const dev = (lastLanDevices || []).find(d => d.id === link.remoteDeviceId);
    const devName = dev ? (dev.name || ('设备-' + (dev.id || '').substring(0, 6))) : ((link.remoteDeviceId || '').substring(0, 8));
    const msg = '是否同时关闭远程设备「' + devName + '」上的对应标签页？\n\n' + (link.remoteUrl || '');
    console.log('[confirm] closeTabWithRemote=' + typeof shell.closeTabWithRemote);
    showConfirm('关闭标签页', msg).then((ok) => {
      if (ok) {
        if (typeof shell.closeTabWithRemote !== 'function') { toast('当前平台不支持远程关闭', 2500); return; }
        shell.closeTabWithRemote(tabId, true).then((r) => {
          if (r && r.ok) {
            if (r.remoteClosed) toast('已关闭本地和远程标签页', 2000);
            else if (r.error) toast('本地已关闭，无法关闭远程：' + r.error, 3500);
            else toast('已关闭本地标签页（未关远程）', 2000);
          }
        }).catch(() => {});
      } else {
        if (typeof shell.closeTabWithRemote !== 'function') { toast('当前平台不支持远程关闭', 2500); return; }
        shell.closeTabWithRemote(tabId, false).catch(() => {});
      }
    });
  }
  let lastLanDevices = [];

  function setLanDeviceStatus(deviceId, state, message) {
    lanDeviceStatus[deviceId] = { state: state || 'idle', message: message || '', at: Date.now() };
    if (lastLanDevices.length > 0) renderLanDevices(lastLanDevices);
  }

  function setLanControlsEnabled(enabled) {
    const els = [lanPortInput, lanCopyTokenBtn, lanConnectHost, lanConnectPort, lanConnectToken, lanConnectBtn];
    els.forEach(el => { if (el) el.disabled = !enabled; });
    if (lanDevicesList) {
      lanDevicesList.querySelectorAll('button').forEach(b => { b.disabled = !enabled; });
    }
  }

  function renderLanStatus(status) {
    if (!lanStatusLine) return;
    const running = !!(status && status.running);
    if (lanEnableSwitch) lanEnableSwitch.checked = running;
    if (running) {
      const ipList = Array.isArray(status.ips) && status.ips.length ? status.ips.map(i => i.address + ':' + status.port).join(' / ') : ('端口 ' + status.port);
      lanStatusLine.innerHTML = '本机服务：<strong>运行中</strong><br>地址：' + ipList + '<br>配对码：' + (status.token || '');
    } else {
      lanStatusLine.innerHTML = '本机服务：<strong>未启用</strong>';
    }
    setLanControlsEnabled(running);
  }

  async function refreshLanStatus() {
    if (typeof shell.lanGetStatus !== 'function') return;
    const st = await shell.lanGetStatus().catch(() => ({ running: false }));
    renderLanStatus(st);
    return st;
  }

  function renderLanDevices(devices) {
    if (!lanDevicesList) return;
    lastLanDevices = devices || [];
    lanDevicesList.innerHTML = '';
    if (!lastLanDevices.length) {
      const empty = document.createElement('div');
      empty.className = 'lan-empty';
      empty.textContent = '还没有已配对的设备';
      lanDevicesList.appendChild(empty);
      return;
    }
    lastLanDevices.forEach(dev => {
      const item = document.createElement('div');
      item.className = 'lan-device';
      const row1 = document.createElement('div');
      row1.className = 'lan-device-row1';
      const cb = document.createElement('input');
      cb.type = 'checkbox';
      cb.title = '自动同步到该设备';
      cb.checked = dev.autoSync !== false;
      cb.style.flexShrink = '0';
      cb.addEventListener('change', async () => {
        if (typeof shell.lanUpdateDeviceAutoSync !== 'function') return;
        await shell.lanUpdateDeviceAutoSync(dev.id, cb.checked).catch(() => {});
        toast(cb.checked ? '已开启自动同步到 ' + (dev.name || '该设备') : '已关闭自动同步到 ' + (dev.name || '该设备'), 2000);
      });
      const main = document.createElement('div');
      main.className = 'lan-device-main';
      const name = document.createElement('div');
      name.className = 'lan-device-name';
      name.textContent = dev.name || ('设备-' + (dev.id || '').substring(0, 6));
      const meta = document.createElement('div');
      meta.className = 'lan-device-meta';
      meta.textContent = (dev.host || '') + ':' + (dev.port || '') + ' · 已配对';
      main.appendChild(name);
      main.appendChild(meta);
      const st = lanDeviceStatus[dev.id] || { state: 'idle' };
      const statusBadge = document.createElement('span');
      statusBadge.className = 'lan-device-status ' + (st.state || 'idle');
      if (st.state === 'pushing') statusBadge.textContent = '推送中...';
      else if (st.state === 'ok') statusBadge.textContent = '已同步';
      else if (st.state === 'error') statusBadge.textContent = '失败';
      if (st.message) statusBadge.title = st.message;
      row1.appendChild(cb);
      row1.appendChild(main);
      row1.appendChild(statusBadge);
      const actions = document.createElement('div');
      actions.className = 'lan-device-actions';
      const editBtn = document.createElement('button');
      editBtn.textContent = '编辑';
      editBtn.title = '编辑设备信息';
      editBtn.addEventListener('click', () => {
        lanEditDeviceId = dev.id;
        openPanel('lan-device-edit', 'sync');
      });
      const pullBtn = document.createElement('button');
      pullBtn.textContent = '拉取';
      pullBtn.title = '拉取对方数据';
      pullBtn.addEventListener('click', async () => {
        if (typeof shell.lanPullData !== 'function') return;
        toast('正在拉取 ' + (dev.name || '') + ' 的数据...', 2000);
        const r = await shell.lanPullData(dev.id).catch(() => ({ ok: false, error: '未知错误' }));
        if (!r || !r.ok) {
          setLanDeviceStatus(dev.id, 'error', (r && r.error) || '未知错误');
          toast('拉取失败：' + ((r && r.error) || '未知错误'), 3000);
          return;
        }
        if (!r.payload || !r.payload.data) { toast('数据格式无效', 2500); return; }
        setLanDeviceStatus(dev.id, 'ok');
        pendingImportPayload = r.payload;
        pendingImportSource = 'lan';
        openPanel('import-mode', 'sync');
      });
      const syncBtn = document.createElement('button');
      syncBtn.textContent = '同步';
      syncBtn.className = 'primary';
      syncBtn.title = '手动推送一次';
      syncBtn.addEventListener('click', async () => {
        if (typeof shell.lanPushData !== 'function') return;
        setLanDeviceStatus(dev.id, 'pushing');
        const r = await shell.lanPushData(dev.id).catch(() => ({ ok: false, error: '未知错误' }));
        if (r && r.ok) {
          setLanDeviceStatus(dev.id, 'ok');
          toast('已推送到 ' + (dev.name || ''), 2500);
        } else {
          setLanDeviceStatus(dev.id, 'error', (r && r.error) || '未知错误');
          toast('推送失败：' + ((r && r.error) || '未知错误'), 3000);
        }
      });
      const removeBtn = document.createElement('button');
      removeBtn.textContent = '移除';
      removeBtn.className = 'danger';
      removeBtn.title = '移除已配对设备';
      removeBtn.addEventListener('click', async () => {
        if (!(await showConfirm('移除设备', '移除设备「' + (dev.name || '') + '」？'))) return;
        if (typeof shell.lanRemoveDevice !== 'function') return;
        const list = await shell.lanRemoveDevice(dev.id).catch(() => []);
        delete lanDeviceStatus[dev.id];
        renderLanDevices(list);
      });
      actions.appendChild(editBtn);
      actions.appendChild(pullBtn);
      actions.appendChild(syncBtn);
      actions.appendChild(removeBtn);
      item.appendChild(row1);
      item.appendChild(actions);
      lanDevicesList.appendChild(item);
    });
    if (typeof setLanControlsEnabled === 'function') {
      setLanControlsEnabled(!!(lanEnableSwitch && lanEnableSwitch.checked));
    }
  }

  async function refreshLanDevices() {
    if (typeof shell.lanListDevices !== 'function') return;
    const list = await shell.lanListDevices().catch(() => []);
    renderLanDevices(list);
  }

  if (lanEnableSwitch) {
    lanEnableSwitch.addEventListener('change', async () => {
      if (lanEnableSwitch.checked) {
        if (typeof shell.lanStartServer !== 'function') { toast('当前平台不支持', 2000); lanEnableSwitch.checked = false; return; }
        const port = lanPortInput ? (parseInt(lanPortInput.value, 10) || 18080) : 18080;
        const r = await shell.lanStartServer(port).catch(() => ({ ok: false, error: '未知错误' }));
        if (r && r.ok) {
          toast('局域网同步已启用 · 端口 ' + r.port, 2500);
          renderLanStatus({ running: true, port: r.port, token: r.token, ips: r.ips });
        } else {
          toast('启用失败：' + ((r && r.error) || '未知错误'), 3000);
          lanEnableSwitch.checked = false;
        }
      } else {
        if (typeof shell.lanStopServer === 'function') {
          await shell.lanStopServer().catch(() => {});
          toast('局域网同步已关闭', 2000);
        }
        renderLanStatus({ running: false });
      }
    });
  }
  if (lanCopyTokenBtn) {
    lanCopyTokenBtn.addEventListener('click', async () => {
      const st = await shell.lanGetStatus().catch(() => null);
      if (!st || !st.token) { toast('本机服务未启动，无配对码可复制', 2500); return; }
      try {
        if (navigator.clipboard && navigator.clipboard.writeText) {
          await navigator.clipboard.writeText(st.token);
        } else {
          const ta = document.createElement('textarea');
          ta.value = st.token;
          document.body.appendChild(ta);
          ta.select();
          document.execCommand('copy');
          document.body.removeChild(ta);
        }
        toast('配对码已复制', 2000);
      } catch (e) {
        toast('复制失败：' + (e && e.message ? e.message : e), 2500);
      }
    });
  }
  if (lanConnectBtn) {
    lanConnectBtn.addEventListener('click', async () => {
      if (typeof shell.lanConnect !== 'function') { toast('当前平台不支持', 2000); return; }
      const host = (lanConnectHost && lanConnectHost.value.trim()) || '';
      const port = lanConnectPort ? (parseInt(lanConnectPort.value, 10) || 18080) : 18080;
      const token = (lanConnectToken && lanConnectToken.value.trim()) || '';
      if (!host) { toast('请输入对方 IP', 2000); return; }
      if (!token) { toast('请输入配对码', 2000); return; }
      toast('正在连接 ' + host + ':' + port + ' ...', 2000);
      const r = await shell.lanConnect(host, port, token).catch(() => ({ ok: false, error: '未知错误' }));
      if (r && r.ok) {
        let msg = '已连接 ' + ((r.device && r.device.name) || host);
        if (r.reversePaired === false) {
          msg += '（对方无法反连：' + (r.reverseError || '未知') + '）';
        }
        toast(msg, 3500);
        if (lanConnectToken) lanConnectToken.value = '';
        refreshLanDevices();
      } else {
        toast('连接失败：' + ((r && r.error) || '未知错误'), 3000);
      }
    });
  }

  if (typeof shell.onLanDevicesChanged === 'function') {
    shell.onLanDevicesChanged(() => {
      if (typeof refreshLanDevices === 'function') refreshLanDevices();
    });
  }

  if (typeof shell.onConflictsChanged === 'function') {
    shell.onConflictsChanged(() => {
      if (typeof updateSyncConflictsCount === 'function') updateSyncConflictsCount();
      if (panelOpen === 'conflicts') renderConflicts();
    });
  }

  if (typeof shell.onConflictRollback === 'function') {
    shell.onConflictRollback(() => {
      toast('推送失败，已回滚（对方设备可能未连接）', 3500);
      if (panelOpen === 'conflicts') renderConflicts();
      if (typeof updateSyncConflictsCount === 'function') updateSyncConflictsCount();
    });
  }

  if (typeof shell.onLanDataImported === 'function') {
    shell.onLanDataImported((result) => {
      if (!result || !result.ok) return;
      const stats = result.stats || {};
      const conflicts = Array.isArray(result.conflicts) ? result.conflicts.length : 0;
      let msg = '收到对方推送的数据';
      msg += ' · 书签 ' + (stats.bookmarks || 0) + ' · 历史 ' + (stats.history || 0);
      if (conflicts > 0) msg += ' · ' + conflicts + ' 项冲突';
      toast(msg, 4500);
      renderBookmarks();
      updateBookmarkButtonState();
      if (typeof updateSyncConflictsCount === 'function') updateSyncConflictsCount();
    });
  }

  async function renderLanTabsPanel() {
    if (!lanTabsList) return;
    const devId = lanTabsDeviceSelect ? lanTabsDeviceSelect.value : '';
    if (!devId) {
      lanTabsList.innerHTML = '<div class="lan-empty">还没有已配对的设备</div>';
      return;
    }
    if (typeof shell.lanGetTabs !== 'function') {
      lanTabsList.innerHTML = '<div class="lan-empty">当前平台不支持</div>';
      return;
    }
    const r = await shell.lanGetTabs(devId).catch(() => ({ ok: false, error: '未知错误' }));
    if (!r || !r.ok) {
      lanTabsList.innerHTML = '<div class="lan-empty">连接失败：' + ((r && r.error) || '未知错误') + '</div>';
      return;
    }
    const tabsList = Array.isArray(r.tabs) ? r.tabs : [];
    lanTabsList.innerHTML = '';
    if (!tabsList.length) {
      const empty = document.createElement('div');
      empty.className = 'lan-empty';
      empty.textContent = '对方没有打开的标签页';
      lanTabsList.appendChild(empty);
      return;
    }
    tabsList.forEach(t => {
      const item = document.createElement('div');
      item.className = 'lan-tab-item' + (t.active ? ' active' : '');
      const main = document.createElement('div');
      main.className = 'lan-tab-main';
      const title = document.createElement('div');
      title.className = 'lan-tab-title';
      title.textContent = t.title || '未命名';
      title.title = t.title || '';
      const url = document.createElement('div');
      url.className = 'lan-tab-url';
      url.textContent = t.url || '';
      url.title = t.url || '';
      main.appendChild(title);
      main.appendChild(url);
      const closeBtn = document.createElement('span');
      closeBtn.className = 'lan-tab-close';
      closeBtn.textContent = '✕';
      closeBtn.title = '关闭对方标签页';
      closeBtn.addEventListener('click', async (e) => {
        e.stopPropagation();
        if (!(await showConfirm('关闭远程标签页', '关闭对方设备的这个标签页？'))) return;
        if (typeof shell.lanCloseTab !== 'function') return;
        const cr = await shell.lanCloseTab(devId, t.id).catch(() => ({ ok: false, error: '未知错误' }));
        if (cr && cr.ok) {
          toast('已关闭对方标签页', 2000);
          renderLanTabsPanel();
        } else {
          toast('关闭失败：' + ((cr && cr.error) || '未知错误'), 3000);
        }
      });
      item.appendChild(main);
      item.appendChild(closeBtn);
      item.addEventListener('click', () => {
        if (t.url) {
          if (typeof shell.createTabWithLink === 'function') {
            shell.createTabWithLink(t.url, { remoteDeviceId: devId, remoteTabId: t.id, remoteUrl: t.url }).catch(() => {});
          } else if (typeof shell.createTab === 'function') {
            shell.createTab(t.url).catch(() => {});
          }
          closePanel();
        }
      });
      lanTabsList.appendChild(item);
    });
  }

  async function startLanTabsPanel() {
    if (!lanTabsDeviceSelect) return;
    if (typeof shell.lanListDevices !== 'function') return;
    const list = await shell.lanListDevices().catch(() => []);
    const current = lanTabsDeviceSelect.value;
    lanTabsDeviceSelect.innerHTML = '';
    if (!list || !list.length) {
      if (lanTabsList) lanTabsList.innerHTML = '<div class="lan-empty">还没有已配对的设备，请先在数据同步面板中配对</div>';
      return;
    }
    list.forEach(d => {
      const opt = document.createElement('option');
      opt.value = d.id;
      opt.textContent = d.name || ('设备-' + (d.id || '').substring(0, 6));
      lanTabsDeviceSelect.appendChild(opt);
    });
    if (current && Array.from(lanTabsDeviceSelect.options).some(o => o.value === current)) {
      lanTabsDeviceSelect.value = current;
    }
    renderLanTabsPanel();
    if (lanTabsPollTimer) clearInterval(lanTabsPollTimer);
    lanTabsPollTimer = setInterval(() => {
      if (panelOpen === 'lan-tabs') renderLanTabsPanel();
    }, 3000);
  }

  function stopLanTabsPanel() {
    if (lanTabsPollTimer) { clearInterval(lanTabsPollTimer); lanTabsPollTimer = null; }
  }

  if (lanTabsDeviceSelect) {
    lanTabsDeviceSelect.addEventListener('change', () => renderLanTabsPanel());
  }
  if (lanTabsRefresh) {
    lanTabsRefresh.addEventListener('click', () => renderLanTabsPanel());
  }
  if (importModeMergeBtn) importModeMergeBtn.addEventListener('click', () => doImportApply('merge'));
  if (importModeOverwriteBtn) importModeOverwriteBtn.addEventListener('click', () => doImportApply('overwrite'));

  if (syncOpenConflicts) {
    syncOpenConflicts.addEventListener('click', () => openPanel('conflicts', 'sync'));
  }

  if (conflictsClear) {
    conflictsClear.addEventListener('click', async () => {
      if (!(await showConfirm('清空冲突记录', '清空全部冲突记录？未处理的冲突将被丢弃。'))) return;
      if (typeof shell.clearConflicts !== 'function') return;
      await shell.clearConflicts().catch(() => {});
      renderConflicts();
      updateSyncConflictsCount();
    });
  }

  if (conflictsBatchLocal) {
    conflictsBatchLocal.addEventListener('click', async () => {
      if (typeof shell.getConflicts !== 'function') return;
      const list = await shell.getConflicts().catch(() => []);
      let count = 0;
      for (const entry of (list || [])) {
        for (const it of (entry.items || [])) {
          if (!it.resolved) {
            await shell.resolveConflictItem(entry.id, it.id, 'local').catch(() => {});
            count++;
          }
        }
      }
      toast(count > 0 ? '已以本地为准处理 ' + count + ' 项' : '没有未处理的冲突', 2000);
      renderConflicts();
      updateSyncConflictsCount();
    });
  }

  if (conflictsBatchRemote) {
    conflictsBatchRemote.addEventListener('click', async () => {
      if (typeof shell.getConflicts !== 'function') return;
      const list = await shell.getConflicts().catch(() => []);
      let count = 0;
      for (const entry of (list || [])) {
        for (const it of (entry.items || [])) {
          if (!it.resolved) {
            await shell.resolveConflictItem(entry.id, it.id, 'remote').catch(() => {});
            count++;
          }
        }
      }
      toast(count > 0 ? '已以远程为准处理 ' + count + ' 项' : '没有未处理的冲突', 2000);
      renderConflicts();
      updateSyncConflictsCount();
      renderBookmarks();
      updateBookmarkButtonState();
    });
  }

  function updateSyncConflictsCount() {
    if (!syncConflictsCount || typeof shell.getConflicts !== 'function') return;
    shell.getConflicts().then((list) => {
      let n = 0;
      (list || []).forEach((entry) => {
        const items = Array.isArray(entry.items) ? entry.items : [];
        items.forEach((it) => { if (!it.resolved) n += 1; });
      });
      syncConflictsCount.textContent = String(n);
    }).catch(() => {});
  }

  function buildConflictFolderMap(list) {
    const byId = new Map();
    for (const x of (list || [])) byId.set(x.id, x);
    const pathMap = {};
    for (const x of (list || [])) {
      if (x.type !== 'folder') continue;
      const parts = [];
      let cur = x;
      let safety = 0;
      while (cur && cur.id && safety < 50) {
        parts.unshift(cur.name || '文件夹');
        cur = cur.parentId ? byId.get(cur.parentId) : null;
        safety++;
      }
      pathMap[x.id] = parts.join(' / ');
    }
    return pathMap;
  }

  function formatConflictSide(type, value, folderMap) {
    if (value === null || value === undefined) return '（空）';
    if (typeof value !== 'object') return String(value);
    if (type === 'bookmark') {
      const parts = [];
      parts.push('标题：' + (value.title || ''));
      parts.push('URL：' + (value.url || ''));
      const pid = value.parentId || '';
      let parentLabel = '根目录';
      if (pid) {
        const path = (folderMap && folderMap[pid]) || null;
        parentLabel = path ? path : (pid + '（未找到）');
      }
      parts.push('父级：' + parentLabel);
      parts.push('标签：' + (Array.isArray(value.tags) && value.tags.length ? value.tags.join(', ') : '（无）'));
      return parts.join('\n');
    }
    if (type === 'history') {
      const parts = [];
      parts.push('标题：' + (value.title || ''));
      parts.push('URL：' + (value.url || ''));
      if (value.visitedAt) {
        try { parts.push('时间：' + new Date(value.visitedAt).toLocaleString()); } catch (e) {}
      }
      return parts.join('\n');
    }
    if (type === 'settings') {
      const parts = [];
      parts.push('语音：' + (value.voiceName || '默认'));
      parts.push('语速：' + (value.rate !== undefined ? value.rate : 1));
      parts.push('段落字数：' + (value.blockSize !== undefined ? value.blockSize : 80));
      parts.push('滚动偏移：' + (value.scrollRatio !== undefined ? value.scrollRatio : 0.35));
      return parts.join('\n');
    }
    if (type === 'bookmark-order') {
      const order = value && value.order ? value.order : {};
      let total = 0;
      const parts = [];
      for (const pid of Object.keys(order)) {
        const ids = order[pid] || [];
        total += ids.length;
        parts.push((pid === '' ? '根目录' : pid) + ': ' + ids.join(', '));
      }
      return '排序（共 ' + total + ' 项）\n' + parts.slice(0, 5).join('\n');
    }
    try { return JSON.stringify(value).substring(0, 200); } catch (e) { return String(value); }
  }

  function renderConflicts() {
    if (!conflictsList) return;
    if (typeof shell.getConflicts !== 'function') {
      conflictsList.innerHTML = '<div class="conflict-empty">当前平台不支持</div>';
      if (conflictsSummary) conflictsSummary.textContent = '当前平台不支持';
      return;
    }
    const pConflicts = shell.getConflicts().catch(() => []);
    const pTree = (typeof shell.getBookmarksTree === 'function') ? shell.getBookmarksTree().catch(() => []) : Promise.resolve([]);
    Promise.all([pConflicts, pTree]).then(([list, tree]) => {
      const folderMap = buildConflictFolderMap(tree || []);
      if (!list || !list.length) {
        conflictsList.innerHTML = '<div class="conflict-empty">暂无冲突记录</div>';
        if (conflictsSummary) conflictsSummary.textContent = '无未处理冲突';
        if (syncConflictsCount) syncConflictsCount.textContent = '0';
        return;
      }
      let totalUnresolved = 0, totalItems = 0;
      list.forEach(e => (e.items || []).forEach(it => { totalItems += 1; if (!it.resolved) totalUnresolved += 1; }));
      if (conflictsSummary) conflictsSummary.textContent = totalUnresolved > 0 ? '未处理 ' + totalUnresolved + ' 项' : '全部已处理';
      if (syncConflictsCount) syncConflictsCount.textContent = String(totalUnresolved);
      conflictsList.innerHTML = '';
      const srcMap = { file: '文件', clip: '剪贴板', webdav: 'WebDAV', lan: '局域网', manual: '手动' };
      list.forEach((entry) => {
        const entryEl = document.createElement('div');
        entryEl.className = 'conflict-entry';
        const header = document.createElement('div');
        header.className = 'conflict-entry-header';
        const sourceLabel = document.createElement('span');
        sourceLabel.className = 'conflict-source';
        sourceLabel.textContent = '来源：' + (srcMap[entry.source] || entry.source || '未知');
        const timeLabel = document.createElement('span');
        timeLabel.textContent = formatRelativeTime(entry.createdAt);
        header.appendChild(sourceLabel);
        header.appendChild(timeLabel);
        entryEl.appendChild(header);
        const items = Array.isArray(entry.items) ? entry.items : [];
        items.forEach((it) => {
          const itemEl = document.createElement('div');
          itemEl.className = 'conflict-item' + (it.resolved ? ' resolved' : '');
          const reason = document.createElement('div');
          reason.className = 'conflict-reason';
          reason.textContent = '差异：' + (it.reason || '未知');
          itemEl.appendChild(reason);
          const keyEl = document.createElement('div');
          keyEl.className = 'conflict-key';
          keyEl.textContent = it.type === 'settings' ? 'TTS 设置' : (it.type === 'bookmark-order' ? '书签排序' : (it.key || ''));
          itemEl.appendChild(keyEl);
          const compare = document.createElement('div');
          compare.className = 'conflict-compare';
          const localSide = document.createElement('div');
          localSide.className = 'conflict-side';
          const localLabel = document.createElement('div');
          localLabel.className = 'side-label';
          localLabel.textContent = '本地' + (it.resolved === 'local' ? ' ✓' : '');
          const localVal = document.createElement('div');
          localVal.style.whiteSpace = 'pre-wrap';
          localVal.textContent = formatConflictSide(it.type, it.local, folderMap);
          localSide.appendChild(localLabel);
          localSide.appendChild(localVal);
          compare.appendChild(localSide);
          const remoteSide = document.createElement('div');
          remoteSide.className = 'conflict-side';
          const remoteLabel = document.createElement('div');
          remoteLabel.className = 'side-label';
          remoteLabel.textContent = '远程' + (it.resolved === 'remote' ? ' ✓' : '');
          const remoteVal = document.createElement('div');
          remoteVal.style.whiteSpace = 'pre-wrap';
          remoteVal.textContent = formatConflictSide(it.type, it.remote, folderMap);
          remoteSide.appendChild(remoteLabel);
          remoteSide.appendChild(remoteVal);
          compare.appendChild(remoteSide);
          itemEl.appendChild(compare);
          const actions = document.createElement('div');
          actions.className = 'conflict-actions';
          const btnLocal = document.createElement('button');
          btnLocal.textContent = '以本地为准';
          if (it.resolved === 'local') btnLocal.classList.add('chosen');
          btnLocal.addEventListener('click', () => {
            if (it.resolved === 'local') return;
            console.log('[conflict] click local:', entry.id, it.id, 'prevState=' + it.resolved);
            shell.resolveConflictItem(entry.id, it.id, 'local').then((r) => {
              console.log('[conflict] local result len:', r ? r.length : 'null');
              try { renderConflicts(); } catch (e) { console.error('[conflict] renderConflicts error:', e); }
              try { updateSyncConflictsCount(); } catch (e) {}
            }).catch((e) => { console.error('[conflict] local error:', e); });
          });
          const btnRemote = document.createElement('button');
          btnRemote.textContent = '以远程为准';
          if (it.resolved === 'remote') btnRemote.classList.add('chosen');
          btnRemote.addEventListener('click', () => {
            if (it.resolved === 'remote') return;
            console.log('[conflict] click remote:', entry.id, it.id, 'prevState=' + it.resolved);
            shell.resolveConflictItem(entry.id, it.id, 'remote').then((r) => {
              console.log('[conflict] remote result len:', r ? r.length : 'null');
              try { renderConflicts(); } catch (e) { console.error('[conflict] renderConflicts error:', e); }
              try { updateSyncConflictsCount(); } catch (e) {}
              try { renderBookmarks(); } catch (e) { console.error('[conflict] renderBookmarks error:', e); }
              try { updateBookmarkButtonState(); } catch (e) { console.error('[conflict] updateBookmarkButtonState error:', e); }
            }).catch((e) => { console.error('[conflict] remote error:', e); });
          });
          actions.appendChild(btnLocal);
          actions.appendChild(btnRemote);
          itemEl.appendChild(actions);
          entryEl.appendChild(itemEl);
        });
        conflictsList.appendChild(entryEl);
      });
    }).catch(() => {
      conflictsList.innerHTML = '<div class="conflict-empty">读取失败</div>';
    });
  }

  // ── 通用输入弹窗 ──
  function customPrompt(title, defaultValue, onConfirm, returnTo) {
    if (!promptPanel) return;
    if (promptTitle) promptTitle.textContent = title || '输入';
    if (promptInput) promptInput.value = defaultValue || '';
    promptCallback = onConfirm || null;
    openPanel('prompt', returnTo || 'bookmark');
    setTimeout(() => {
      if (promptInput) { promptInput.focus(); promptInput.select(); }
    }, 60);
  }

  function doPromptOk() {
    const v = promptInput ? promptInput.value : '';
    const cb = promptCallback;
    closePanel();
    if (typeof cb === 'function') { try { cb(v); } catch (e) {} }
  }

  if (promptBtnOk) promptBtnOk.addEventListener('click', doPromptOk);
  if (promptBtnCancel) promptBtnCancel.addEventListener('click', () => closePanel());
  if (promptCancelX) promptCancelX.addEventListener('click', () => closePanel());
  if (promptInput) {
    promptInput.addEventListener('keydown', (e) => {
      if (e.key === 'Enter') { e.preventDefault(); doPromptOk(); }
      else if (e.key === 'Escape') { e.preventDefault(); closePanel(); }
    });
  }

  // ── 书签编辑弹窗 ──
  let bmEditState = { mode: 'add', bookmark: null, tags: [] };
  let lastActiveUrlForBm = null;

  function buildFolderPath(list, folderId) {
    const parts = [];
    let cur = folderId;
    let safety = 0;
    while (cur && safety < 50) {
      const item = list.find(x => x.id === cur);
      if (!item) break;
      parts.unshift(item.name || '文件夹');
      cur = item.parentId;
      safety++;
    }
    return parts;
  }

  function buildFolderOptions(list) {
    const opts = [{ id: '', label: '根目录' }];
    const byParent = new Map();
    for (const x of (list || [])) {
      if (x.type !== 'folder') continue;
      const p = x.parentId || '';
      if (!byParent.has(p)) byParent.set(p, []);
      byParent.get(p).push(x);
    }
    function walk(parentId, depth) {
      const children = byParent.get(parentId) || [];
      for (const f of children) {
        const indent = '　'.repeat(depth);
        opts.push({ id: f.id, label: indent + (f.name || '文件夹') });
        walk(f.id, depth + 1);
      }
    }
    walk('', 0);
    return opts;
  }

  function openBookmarkEdit(mode, bookmark, returnTo) {
    bmEditState.mode = mode;
    bmEditState.bookmark = bookmark || null;
    bmEditState.tags = bookmark && Array.isArray(bookmark.tags) ? bookmark.tags.slice() : [];
    openPanel('bookmark-edit', returnTo === undefined ? 'bookmark' : returnTo);
  }

  function renderBookmarkEdit(overrideParent) {
    const isEdit = bmEditState.mode === 'edit';
    if (bmEditTitle) bmEditTitle.textContent = isEdit ? '编辑书签' : '添加书签';
    const active = lastTabs.find(t => t.active);
    const curUrl = active ? active.url : '';
    const curTitle = active ? (active.title || '') : '';
    if (bmEditName) bmEditName.value = isEdit ? (bmEditState.bookmark.title || '') : (curTitle || curUrl || '');
    shell.getBookmarksTree().then((list) => {
      bmParentOptions = buildFolderOptions(list);
      const curParent = (overrideParent !== undefined && overrideParent !== null) ? overrideParent : (isEdit ? (bmEditState.bookmark.parentId || '') : '');
      setBmParentValue(curParent);
    }).catch(() => {});
    if (bmBtnSecondary) bmBtnSecondary.textContent = isEdit ? '移除' : '取消';
    if (bmBtnPrimary) bmBtnPrimary.textContent = isEdit ? '保存' : '完成';
    if (bmBtnSecondary) {
      bmBtnSecondary.classList.toggle('danger', isEdit);
      bmBtnSecondary.classList.toggle('secondary', !isEdit);
    }
    if (bmBtnPrimary) {
      bmBtnPrimary.classList.toggle('primary', true);
    }
    renderBmTagChips();
  }

  function setBmParentValue(id) {
    bmParentValue = id || '';
    const opt = bmParentOptions.find(o => o.id === bmParentValue) || bmParentOptions[0];
    if (bmParentLabel) bmParentLabel.textContent = opt ? opt.label : '根目录';
    renderBmParentDropdown();
  }

  function positionBmParentDropdown() {
    if (!bmParentDropdown || !bmParentTrigger) return;
    if (bmParentDropdown.classList.contains('hidden')) return;
    const rect = bmParentTrigger.getBoundingClientRect();
    const winW = window.innerWidth;
    const winH = window.innerHeight;
    let left = rect.left;
    const width = rect.width;
    if (left + width > winW - 8) left = winW - width - 8;
    if (left < 8) left = 8;
    bmParentDropdown.style.left = left + 'px';
    bmParentDropdown.style.width = width + 'px';
    bmParentDropdown.style.top = rect.bottom + 2 + 'px';
    const dropH = bmParentDropdown.offsetHeight || 0;
    if (rect.bottom + 2 + dropH > winH - 8) {
      if (rect.top - dropH - 2 > 8) {
        bmParentDropdown.style.top = (rect.top - dropH - 2) + 'px';
      } else {
        const maxH = Math.max(80, winH - rect.top - 16);
        bmParentDropdown.style.maxHeight = maxH + 'px';
      }
    } else {
      bmParentDropdown.style.maxHeight = '220px';
    }
  }

  window.addEventListener('resize', positionBmParentDropdown);

  function renderBmParentDropdown() {
    if (!bmParentDropdown) return;
    bmParentDropdown.innerHTML = '';
    bmParentOptions.forEach(o => {
      const el = document.createElement('div');
      el.className = 'bm-parent-option' + (o.id === bmParentValue ? ' selected' : '');
      el.textContent = o.label;
      el.addEventListener('mousedown', (ev) => {
        ev.preventDefault();
        setBmParentValue(o.id);
        bmParentDropdown.classList.add('hidden');
        if (bmParentTrigger) bmParentTrigger.classList.remove('open');
      });
      bmParentDropdown.appendChild(el);
    });
    bmParentDropdown.style.maxHeight = '220px';
    if (!bmParentDropdown.classList.contains('hidden')) positionBmParentDropdown();
  }

  function toggleBmParentDropdown() {
    if (!bmParentDropdown || !bmParentTrigger) return;
    const isHidden = bmParentDropdown.classList.contains('hidden');
    if (isHidden) {
      renderBmParentDropdown();
      bmParentDropdown.classList.remove('hidden');
      bmParentTrigger.classList.add('open');
      positionBmParentDropdown();
    } else {
      bmParentDropdown.classList.add('hidden');
      bmParentTrigger.classList.remove('open');
    }
  }

  if (bmParentTrigger) {
    bmParentTrigger.addEventListener('click', (e) => {
      e.stopPropagation();
      toggleBmParentDropdown();
    });
    bmParentTrigger.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); toggleBmParentDropdown(); }
      else if (e.key === 'Escape') { bmParentDropdown.classList.add('hidden'); bmParentTrigger.classList.remove('open'); }
    });
  }

  document.addEventListener('mousedown', (e) => {
    if (!bmParentDropdown || bmParentDropdown.classList.contains('hidden')) return;
    if (bmParentDropdown.contains(e.target)) return;
    if (bmParentTrigger && bmParentTrigger.contains(e.target)) return;
    bmParentDropdown.classList.add('hidden');
    if (bmParentTrigger) bmParentTrigger.classList.remove('open');
  });

  function renderBmTagChips() {
    if (!bmTagsWrap) return;
    const chips = bmTagsWrap.querySelectorAll('.bm-tag-chip');
    chips.forEach(c => c.remove());
    const input = bmTagInput;
    bmEditState.tags.forEach((t, idx) => {
      const chip = document.createElement('span');
      chip.className = 'bm-tag-chip';
      const label = document.createElement('span');
      label.textContent = t;
      const x = document.createElement('span');
      x.className = 'bm-tag-x';
      x.textContent = '✕';
      x.addEventListener('click', () => {
        bmEditState.tags.splice(idx, 1);
        renderBmTagChips();
      });
      chip.appendChild(label);
      chip.appendChild(x);
      if (input && input.parentNode === bmTagsWrap) {
        bmTagsWrap.insertBefore(chip, input);
      } else {
        bmTagsWrap.appendChild(chip);
      }
    });
  }

  let bmTagCandidates = [];
  let bmTagActiveIndex = -1;

  async function refreshBmTagCandidates() {
    try {
      const list = await shell.getBookmarkTags();
      bmTagCandidates = Array.isArray(list) ? list : [];
    } catch (e) { bmTagCandidates = []; }
  }

  function positionBmTagDropdown() {
    if (!bmTagDropdown || !bmTagsWrap) return;
    if (bmTagDropdown.classList.contains('hidden')) return;
    const rect = bmTagsWrap.getBoundingClientRect();
    const winW = window.innerWidth;
    const winH = window.innerHeight;
    const width = Math.max(rect.width, 160);
    let left = rect.left;
    if (left + width > winW - 8) left = winW - width - 8;
    if (left < 8) left = 8;
    bmTagDropdown.style.left = left + 'px';
    bmTagDropdown.style.width = width + 'px';
    bmTagDropdown.style.top = rect.bottom + 2 + 'px';
    const dropH = bmTagDropdown.offsetHeight || 0;
    if (rect.bottom + 2 + dropH > winH - 8) {
      if (rect.top - dropH - 2 > 8) {
        bmTagDropdown.style.top = (rect.top - dropH - 2) + 'px';
      } else {
        const maxH = Math.max(80, winH - rect.top - 16);
        bmTagDropdown.style.maxHeight = maxH + 'px';
      }
    } else {
      bmTagDropdown.style.maxHeight = '220px';
    }
  }

  window.addEventListener('resize', positionBmTagDropdown);

  function renderBmTagDropdown(query) {
    if (!bmTagDropdown) return;
    const q = (query || '').trim().toLowerCase();
    const selected = new Set(bmEditState.tags.map(t => t.toLowerCase()));
    const matched = bmTagCandidates.filter(t => {
      if (selected.has(t.toLowerCase())) return false;
      if (!q) return true;
      return t.toLowerCase().includes(q);
    }).slice(0, 8);
    bmTagActiveIndex = -1;
    if (matched.length === 0) {
      bmTagDropdown.classList.add('hidden');
      bmTagDropdown.innerHTML = '';
      return;
    }
    bmTagDropdown.innerHTML = '';
    matched.forEach((t, i) => {
      const el = document.createElement('div');
      el.className = 'bm-tag-option';
      el.textContent = t;
      el.dataset.idx = String(i);
      el.addEventListener('mousedown', (ev) => {
        ev.preventDefault();
        addBmTag(t);
      });
      bmTagDropdown.appendChild(el);
    });
    bmTagDropdown.classList.remove('hidden');
    bmTagDropdown.style.maxHeight = '220px';
    bmTagDropdown._matched = matched;
    positionBmTagDropdown();
  }

  function addBmTag(t) {
    const tag = (t || '').trim();
    if (!tag) return;
    const lower = tag.toLowerCase();
    if (bmEditState.tags.some(x => x.toLowerCase() === lower)) {
      if (bmTagInput) bmTagInput.value = '';
      if (bmTagDropdown) bmTagDropdown.classList.add('hidden');
      return;
    }
    bmEditState.tags.push(tag);
    renderBmTagChips();
    if (bmTagInput) bmTagInput.value = '';
    if (bmTagDropdown) bmTagDropdown.classList.add('hidden');
    if (bmTagInput) bmTagInput.focus();
  }

  if (bmTagInput) {
    bmTagInput.addEventListener('focus', async () => {
      await refreshBmTagCandidates();
      renderBmTagDropdown(bmTagInput.value);
    });
    bmTagInput.addEventListener('input', () => {
      renderBmTagDropdown(bmTagInput.value);
    });
    bmTagInput.addEventListener('keydown', (e) => {
      const matched = (bmTagDropdown && bmTagDropdown._matched) || [];
      if (!bmTagDropdown || bmTagDropdown.classList.contains('hidden')) {
        if (e.key === 'Enter') {
          e.preventDefault();
          addBmTag(bmTagInput.value);
          return;
        }
      }
      if (e.key === 'ArrowDown') {
        if (matched.length === 0) return;
        e.preventDefault();
        bmTagActiveIndex = Math.min(bmTagActiveIndex + 1, matched.length - 1);
        highlightBmTagOption();
        return;
      }
      if (e.key === 'ArrowUp') {
        if (matched.length === 0) return;
        e.preventDefault();
        bmTagActiveIndex = Math.max(bmTagActiveIndex - 1, -1);
        highlightBmTagOption();
        return;
      }
      if (e.key === 'Enter') {
        e.preventDefault();
        if (bmTagActiveIndex >= 0 && matched[bmTagActiveIndex]) {
          addBmTag(matched[bmTagActiveIndex]);
        } else {
          addBmTag(bmTagInput.value);
        }
        return;
      }
      if (e.key === 'Escape') {
        if (bmTagDropdown) bmTagDropdown.classList.add('hidden');
        return;
      }
      if (e.key === 'Backspace' && bmTagInput.value === '' && bmEditState.tags.length > 0) {
        bmEditState.tags.pop();
        renderBmTagChips();
        return;
      }
    });
    bmTagInput.addEventListener('blur', () => {
      setTimeout(() => {
        if (bmTagDropdown) bmTagDropdown.classList.add('hidden');
      }, 150);
    });
  }

  function highlightBmTagOption() {
    if (!bmTagDropdown) return;
    const opts = bmTagDropdown.querySelectorAll('.bm-tag-option');
    opts.forEach((el, i) => {
      if (i === bmTagActiveIndex) el.style.background = '#e8f1fb';
      else el.style.background = '';
    });
  }

  if (bmTagsWrap) {
    bmTagsWrap.addEventListener('click', (e) => {
      if (e.target === bmTagsWrap && bmTagInput) bmTagInput.focus();
    });
  }

  if (bmBtnSecondary) {
    bmBtnSecondary.addEventListener('click', async () => {
      if (bmEditState.mode === 'edit' && bmEditState.bookmark) {
        await shell.removeBookmarkById(bmEditState.bookmark.id).catch(() => {});
        closePanel();
        updateBookmarkButtonState();
      } else {
        closePanel();
      }
    });
  }

  if (bmBtnPrimary) {
    bmBtnPrimary.addEventListener('click', async () => {
      const active = lastTabs.find(t => t.active);
      const curUrl = active ? active.url : '';
      const name = (bmEditName && bmEditName.value.trim()) || (active ? (active.title || curUrl) : '');
      const parentId = bmParentValue || '';
      const tags = bmEditState.tags.slice();
      try {
        if (bmEditState.mode === 'edit' && bmEditState.bookmark) {
          await shell.updateBookmark(bmEditState.bookmark.id, { title: name, parentId, tags });
        } else {
          if (!curUrl || curUrl === 'about:blank') {
            toast('当前没有可收藏的页面', 2000);
            return;
          }
          await shell.addBookmarkWithParent({ title: name, url: curUrl, parentId, tags });
          toast('已添加到书签', 1500);
        }
        closePanel();
        updateBookmarkButtonState();
      } catch (err) {
        toast('保存失败', 2000);
      }
    });
  }

  async function updateBookmarkButtonState() {
    const active = lastTabs.find(t => t.active);
    const url = active ? active.url : '';
    let exists = false;
    if (url && url !== 'about:blank') {
      const bm = await shell.findBookmarkByUrl(url).catch(() => null);
      exists = !!bm;
    }
    const icon = exists ? '★' : '☆';
    const color = exists ? '#f5a623' : '';
    if (btnBookmark) {
      btnBookmark.textContent = icon;
      btnBookmark.style.color = color;
    }
    const dockBm = document.getElementById('dock-bookmark');
    if (dockBm) {
      dockBm.textContent = icon;
      dockBm.style.color = color;
    }
  }

  // ── 收藏 ──
  const bmCollapsed = {};
  let bmDragState = null;
  let bmManageMode = false;
  const bmSelected = new Set();

  function toggleBmManageMode(force) {
    bmManageMode = (typeof force === 'boolean') ? force : !bmManageMode;
    bmSelected.clear();
    const panel = document.getElementById('bookmark-panel');
    if (panel) panel.classList.toggle('manage-mode', bmManageMode);
    const btn = document.getElementById('bm-manage-toggle');
    if (btn) btn.textContent = bmManageMode ? '完成' : '管理';
    renderBookmarks();
    updateBmManageBar();
  }

  function updateBmManageBar() {
    const info = document.getElementById('bm-manage-info');
    const moveBtn = document.getElementById('bm-batch-move');
    const delBtn = document.getElementById('bm-batch-delete');
    if (info) info.textContent = '已选 ' + bmSelected.size + ' 项';
    const has = bmSelected.size > 0;
    if (moveBtn) moveBtn.disabled = !has;
    if (delBtn) delBtn.disabled = !has;
  }

  function getBmDescendantIds(list, folderId) {
    const ids = [];
    const queue = [folderId];
    while (queue.length > 0) {
      const cur = queue.shift();
      for (const x of list) {
        if (x.parentId === cur) {
          ids.push(x.id);
          if (x.type === 'folder') queue.push(x.id);
        }
      }
    }
    return ids;
  }

  function toggleBmFolderSelection(folderId, list) {
    const desc = getBmDescendantIds(list, folderId);
    const all = [folderId].concat(desc);
    const allSelected = all.every(id => bmSelected.has(id));
    if (allSelected) all.forEach(id => bmSelected.delete(id));
    else all.forEach(id => bmSelected.add(id));
    renderBookmarks();
    updateBmManageBar();
  }

  function toggleBmBookmarkSelection(id) {
    if (bmSelected.has(id)) bmSelected.delete(id);
    else bmSelected.add(id);
    renderBookmarks();
    updateBmManageBar();
  }

  function getBmSelectedRoots(list) {
    const selected = Array.from(bmSelected);
    const rootIds = [];
    for (const id of selected) {
      const item = list.find(x => x.id === id);
      if (!item) continue;
      const parentId = item.parentId || '';
      if (!parentId || !bmSelected.has(parentId)) {
        rootIds.push(id);
      }
    }
    return rootIds;
  }

  function bmFolderCheckState(folderId, list) {
    if (!bmSelected.has(folderId)) return 'unchecked';
    const desc = getBmDescendantIds(list, folderId);
    return desc.every(id => bmSelected.has(id)) ? 'checked' : 'partial';
  }

  function makeBmCheckbox(state, onClick) {
    const slot = document.createElement('span');
    slot.className = 'bm-checkbox-slot';
    const cb = document.createElement('span');
    cb.className = 'bm-checkbox' + (state === 'checked' ? ' checked' : (state === 'partial' ? ' partial' : ''));
    slot.appendChild(cb);
    slot.addEventListener('click', (e) => {
      e.stopPropagation();
      onClick();
    });
    return slot;
  }

  function clearBmDropIndicators() {
    if (!bookmarkList) return;
    const els = bookmarkList.querySelectorAll('.drag-before, .drag-after, .drag-over');
    els.forEach(el => el.classList.remove('drag-before', 'drag-after', 'drag-over'));
  }

  function findNextSiblingBmId(list, item) {
    const parentId = item.parentId || null;
    const siblings = list.filter(x => (x.parentId || null) === parentId);
    const idx = siblings.findIndex(x => x.id === item.id);
    if (idx < 0 || idx + 1 >= siblings.length) return null;
    return siblings[idx + 1].id;
  }

  function isBmDescendant(list, ancestorId, nodeId) {
    let cur = list.find(x => x.id === nodeId);
    while (cur && cur.parentId) {
      if (cur.parentId === ancestorId) return true;
      const pid = cur.parentId;
      cur = list.find(x => x.id === pid);
    }
    return false;
  }

  async function doBmMove(id, newParentId, beforeId) {
    if (!id) return;
    bmDragState = null;
    clearBmDropIndicators();
    await shell.moveBookmark(id, newParentId || '', beforeId || null).catch(() => {});
    renderBookmarks();
  }

  function handleBmItemDragOver(e, target) {
    if (!bmDragState) return;
    if (bmDragState.id === target.id) return;
    e.preventDefault();
    if (e.dataTransfer) e.dataTransfer.dropEffect = 'move';
    const rect = target.element.getBoundingClientRect();
    const y = e.clientY - rect.top;
    const h = rect.height;
    clearBmDropIndicators();
    if (target.type === 'folder') {
      if (y < h / 3) target.element.classList.add('drag-before');
      else if (y > h * 2 / 3) target.element.classList.add('drag-after');
      else target.element.classList.add('drag-over');
    } else {
      if (y < h / 2) target.element.classList.add('drag-before');
      else target.element.classList.add('drag-after');
    }
  }

  function handleBmItemDrop(e, target, list) {
    if (!bmDragState) return;
    if (bmDragState.id === target.id) return;
    if (bmDragState.type === 'folder' && target.type === 'folder' && isBmDescendant(list, bmDragState.id, target.id)) return;
    e.preventDefault();
    const rect = target.element.getBoundingClientRect();
    const y = e.clientY - rect.top;
    const h = rect.height;
    if (target.type === 'folder') {
      if (y < h / 3) {
        doBmMove(bmDragState.id, target.parentId || '', target.id);
      } else if (y > h * 2 / 3) {
        doBmMove(bmDragState.id, target.parentId || '', findNextSiblingBmId(list, target));
      } else {
        doBmMove(bmDragState.id, target.id, null);
      }
    } else {
      if (y < h / 2) {
        doBmMove(bmDragState.id, target.parentId || '', target.id);
      } else {
        doBmMove(bmDragState.id, target.parentId || '', findNextSiblingBmId(list, target));
      }
    }
  }

  function countFolderItems(list, folderId) {
    let n = 0;
    for (const x of list) {
      if (x.parentId === folderId) {
        n += 1;
        if (x.type === 'folder') n += countFolderItems(list, x.id);
      }
    }
    return n;
  }

  function makeBmBookmarkItem(bm, depth, list) {
    const item = document.createElement('div');
    item.className = 'bm-item';
    item.style.paddingLeft = (16 + depth * 16) + 'px';
    item.draggable = true;
    item.dataset.bmId = bm.id;
    item.dataset.bmType = 'bookmark';
    const main = document.createElement('div');
    main.className = 'bm-main';
    const title = document.createElement('div');
    title.className = 'bm-title';
    title.textContent = bm.title || bm.url || '未命名';
    title.title = bm.title || '';
    const url = document.createElement('div');
    url.className = 'bm-url';
    url.textContent = bm.url || '';
    url.title = bm.url || '';
    main.appendChild(title);
    main.appendChild(url);
    const edit = document.createElement('span');
    edit.className = 'bm-del';
    edit.textContent = '✎';
    edit.title = '编辑';
    edit.style.color = '#4a90e2';
    edit.addEventListener('click', (e) => {
      e.stopPropagation();
      openBookmarkEdit('edit', bm);
    });
    const del = document.createElement('span');
    del.className = 'bm-del';
    del.textContent = '✕';
    del.title = '删除';
    del.addEventListener('click', async (e) => {
      e.stopPropagation();
      if (!(await showConfirm('删除书签', '删除书签「' + (bm.title || bm.url || '') + '」？'))) return;
      await shell.removeBookmarkById(bm.id).catch(() => {});
      renderBookmarks();
      updateBookmarkButtonState();
    });
    if (bmManageMode) {
      const cb = makeBmCheckbox(bmSelected.has(bm.id) ? 'checked' : 'unchecked', () => toggleBmBookmarkSelection(bm.id));
      item.insertBefore(cb, item.firstChild);
      edit.style.display = 'none';
      del.style.display = 'none';
    }
    item.appendChild(main);
    item.appendChild(edit);
    item.appendChild(del);
    main.addEventListener('click', () => {
      if (bmManageMode) {
        toggleBmBookmarkSelection(bm.id);
        return;
      }
      if (bm.url) shell.createTab(bm.url).catch(() => {});
      closePanel();
    });

    item.addEventListener('dragstart', (e) => {
      bmDragState = { id: bm.id, type: 'bookmark' };
      item.classList.add('dragging');
      if (e.dataTransfer) {
        e.dataTransfer.effectAllowed = 'move';
        try { e.dataTransfer.setData('text/plain', bm.id); } catch (err) {}
      }
    });
    item.addEventListener('dragend', () => {
      bmDragState = null;
      item.classList.remove('dragging');
      clearBmDropIndicators();
    });
    item.addEventListener('dragover', (e) => {
      handleBmItemDragOver(e, { id: bm.id, type: 'bookmark', parentId: bm.parentId, element: item });
    });
    item.addEventListener('dragleave', () => {
      item.classList.remove('drag-before', 'drag-after');
    });
    item.addEventListener('drop', (e) => {
      handleBmItemDrop(e, { id: bm.id, type: 'bookmark', parentId: bm.parentId, element: item }, list);
    });

    return item;
  }

  function makeBmFolderItem(folder, depth, list) {
    const wrap = document.createElement('div');
    const isCollapsed = !!bmCollapsed[folder.id];
    const header = document.createElement('div');
    header.className = 'bm-folder';
    header.style.paddingLeft = (12 + depth * 16) + 'px';
    header.draggable = true;
    header.dataset.bmId = folder.id;
    header.dataset.bmType = 'folder';
    const toggle = document.createElement('span');
    toggle.className = 'bm-folder-toggle';
    toggle.textContent = isCollapsed ? '▶' : '▼';
    const icon = document.createElement('span');
    icon.className = 'bm-folder-icon';
    icon.textContent = '📁';
    const name = document.createElement('span');
    name.className = 'bm-folder-name';
    name.textContent = folder.name || '文件夹';
    name.title = '双击重命名';
    const count = document.createElement('span');
    count.className = 'bm-folder-count';
    count.textContent = String(countFolderItems(list, folder.id));
    const addSubBtn = document.createElement('span');
    addSubBtn.className = 'bm-folder-add';
    addSubBtn.textContent = '+';
    addSubBtn.title = '新建子文件夹';
    addSubBtn.addEventListener('click', (e) => {
      e.stopPropagation();
      customPrompt('新建子文件夹', '新建文件夹', async (name) => {
        const trimmed = (name || '').trim();
        if (!trimmed) return;
        bmCollapsed[folder.id] = false;
        await shell.createFolder(trimmed, folder.id).catch(() => {});
        renderBookmarks();
      });
    });

    const editBtn = document.createElement('span');
    editBtn.className = 'bm-folder-del';
    editBtn.textContent = '✎';
    editBtn.title = '编辑文件夹';
    editBtn.style.color = '#4a90e2';
    editBtn.addEventListener('click', (e) => {
      e.stopPropagation();
      openFolderEdit(folder);
    });

    const delBtn = document.createElement('span');
    delBtn.className = 'bm-folder-del';
    delBtn.textContent = '✕';
    delBtn.title = '删除文件夹及其全部内容';
    delBtn.addEventListener('click', async (e) => {
      e.stopPropagation();
      if (!folder || typeof folder.id !== 'string' || !folder.id.trim()) return;
      if (!(await showConfirm('删除文件夹', '删除文件夹「' + (folder.name || '') + '」及其全部内容？'))) return;
      await shell.deleteFolder(folder.id).catch(() => {});
      renderBookmarks();
      updateBookmarkButtonState();
    });
    if (bmManageMode) {
      const cb = makeBmCheckbox(bmFolderCheckState(folder.id, list), () => toggleBmFolderSelection(folder.id, list));
      header.insertBefore(cb, header.firstChild);
      addSubBtn.style.display = 'none';
      editBtn.style.display = 'none';
      delBtn.style.display = 'none';
    }
    header.appendChild(toggle);
    header.appendChild(icon);
    header.appendChild(name);
    header.appendChild(count);
    header.appendChild(addSubBtn);
    header.appendChild(editBtn);
    header.appendChild(delBtn);

    header.addEventListener('dragstart', (e) => {
      bmDragState = { id: folder.id, type: 'folder' };
      header.classList.add('dragging');
      if (e.dataTransfer) {
        e.dataTransfer.effectAllowed = 'move';
        try { e.dataTransfer.setData('text/plain', folder.id); } catch (err) {}
      }
    });
    header.addEventListener('dragend', () => {
      bmDragState = null;
      header.classList.remove('dragging');
      clearBmDropIndicators();
    });
    header.addEventListener('dragover', (e) => {
      if (!bmDragState) return;
      if (bmDragState.id === folder.id) return;
      if (bmDragState.type === 'folder' && isBmDescendant(list, bmDragState.id, folder.id)) return;
      handleBmItemDragOver(e, { id: folder.id, type: 'folder', parentId: folder.parentId, element: header });
    });
    header.addEventListener('dragleave', () => {
      header.classList.remove('drag-before', 'drag-after', 'drag-over');
    });
    header.addEventListener('drop', (e) => {
      handleBmItemDrop(e, { id: folder.id, type: 'folder', parentId: folder.parentId, element: header }, list);
    });
    header.addEventListener('click', (e) => {
      if (e.target === delBtn) return;
      if (bmManageMode) {
        toggleBmFolderSelection(folder.id, list);
        return;
      }
      bmCollapsed[folder.id] = !isCollapsed;
      renderBookmarks();
    });
    name.addEventListener('dblclick', (e) => {
      e.stopPropagation();
      openFolderEdit(folder);
    });
    wrap.appendChild(header);
    if (!isCollapsed) {
      const children = list.filter(x => x.parentId === folder.id);
      for (const child of children) {
        if (child.type === 'folder') {
          wrap.appendChild(makeBmFolderItem(child, depth + 1, list));
        } else {
          wrap.appendChild(makeBmBookmarkItem(child, depth + 1, list));
        }
      }
    }
    return wrap;
  }

  function renderBookmarks() {
    console.log('[renderBookmarks] called');
    if (typeof shell.getBookmarksTree !== 'function') {
      shell.getBookmarks().then((list) => renderBookmarkListFallback(list)).catch(() => {
        bookmarkList.innerHTML = '<div class="bm-empty">读取失败</div>';
      });
      return;
    }
    shell.getBookmarksTree().then((list) => {
      console.log('[renderBookmarks] got list, length=' + (list ? list.length : 'null'));
      bookmarkList.innerHTML = '';
      if (!list || !list.length) {
        const empty = document.createElement('div');
        empty.className = 'bm-empty';
        empty.textContent = '暂无书签';
        bookmarkList.appendChild(empty);
        return;
      }
      const roots = list.filter(x => !x.parentId);
      for (const node of roots) {
        if (node.type === 'folder') {
          bookmarkList.appendChild(makeBmFolderItem(node, 0, list));
        } else {
          bookmarkList.appendChild(makeBmBookmarkItem(node, 0, list));
        }
      }
      updateBmManageBar();
    }).catch((err) => {
      console.error('[renderBookmarks] error:', err);
      bookmarkList.innerHTML = '<div class="bm-empty">读取失败：' + ((err && err.message) || '未知错误') + '</div>';
    });
  }

  function renderBookmarkListFallback(list) {
    bookmarkList.innerHTML = '';
    if (!list || !list.length) {
      const empty = document.createElement('div');
      empty.className = 'bm-empty';
      empty.textContent = '暂无书签';
      bookmarkList.appendChild(empty);
      return;
    }
    list.forEach((bm, idx) => {
      const item = document.createElement('div');
      item.className = 'bm-item';
      const main = document.createElement('div');
      main.className = 'bm-main';
      const title = document.createElement('div');
      title.className = 'bm-title';
      title.textContent = bm.title || bm.url;
      const url = document.createElement('div');
      url.className = 'bm-url';
      url.textContent = bm.url || '';
      main.appendChild(title);
      main.appendChild(url);
      const del = document.createElement('span');
      del.className = 'bm-del';
      del.textContent = '✕';
      del.addEventListener('click', async (e) => {
        e.stopPropagation();
        await shell.removeBookmark(idx).catch(() => {});
        renderBookmarks();
      });
      item.appendChild(main);
      item.appendChild(del);
      item.addEventListener('click', () => {
        if (bm.url) shell.createTab(bm.url).catch(() => {});
        closePanel();
      });
      bookmarkList.appendChild(item);
    });
  }

  if (bookmarkList) {
    bookmarkList.addEventListener('dragover', (e) => {
      if (!bmDragState) return;
      if (e.target === bookmarkList) {
        e.preventDefault();
        if (e.dataTransfer) e.dataTransfer.dropEffect = 'move';
      }
    });
    bookmarkList.addEventListener('drop', (e) => {
      if (!bmDragState) return;
      if (e.target === bookmarkList) {
        e.preventDefault();
        doBmMove(bmDragState.id, '', null);
      }
    });
  }

  const bmManageToggle = document.getElementById('bm-manage-toggle');
  if (bmManageToggle) {
    bmManageToggle.addEventListener('click', () => toggleBmManageMode());
  }

  const bmBatchCancel = document.getElementById('bm-batch-cancel');
  if (bmBatchCancel) {
    bmBatchCancel.addEventListener('click', () => toggleBmManageMode(false));
  }

  const bmBatchMoveDropdown = document.getElementById('bm-batch-move-dropdown');
  const bmBatchMoveBtn = document.getElementById('bm-batch-move');
  const bmBatchDeleteBtn = document.getElementById('bm-batch-delete');

  function positionBmBatchMoveDropdown() {
    if (!bmBatchMoveDropdown || !bmBatchMoveBtn) return;
    if (bmBatchMoveDropdown.classList.contains('hidden')) return;
    const rect = bmBatchMoveBtn.getBoundingClientRect();
    const winW = window.innerWidth;
    const winH = window.innerHeight;
    const width = Math.max(rect.width, 180);
    let left = rect.left + rect.width - width;
    if (left < 8) left = 8;
    if (left + width > winW - 8) left = winW - width - 8;
    bmBatchMoveDropdown.style.left = left + 'px';
    bmBatchMoveDropdown.style.width = width + 'px';
    bmBatchMoveDropdown.style.top = (rect.top - bmBatchMoveDropdown.offsetHeight - 4) + 'px';
    if (rect.top - bmBatchMoveDropdown.offsetHeight - 4 < 8) {
      bmBatchMoveDropdown.style.top = (rect.bottom + 4) + 'px';
    }
  }

  function renderBmBatchMoveDropdown() {
    if (!bmBatchMoveDropdown) return;
    return shell.getBookmarksTree().then((list) => {
      const opts = buildFolderOptions(list);
      bmBatchMoveDropdown.innerHTML = '';
      opts.forEach(o => {
        const el = document.createElement('div');
        el.className = 'bm-parent-option';
        el.textContent = o.label;
        el.addEventListener('mousedown', async (ev) => {
          ev.preventDefault();
          bmBatchMoveDropdown.classList.add('hidden');
          await doBmBatchMove(o.id);
        });
        bmBatchMoveDropdown.appendChild(el);
      });
      bmBatchMoveDropdown.style.maxHeight = '220px';
    }).catch(() => {});
  }

  async function doBmBatchMove(newParentId) {
    const list = await shell.getBookmarksTree().catch(() => []);
    const roots = getBmSelectedRoots(list);
    if (roots.length === 0) return;
    for (const id of roots) {
      await shell.moveBookmark(id, newParentId || '', null).catch(() => {});
    }
    bmSelected.clear();
    toggleBmManageMode(false);
  }

  if (bmBatchMoveBtn) {
    bmBatchMoveBtn.addEventListener('click', async (e) => {
      e.stopPropagation();
      if (bmSelected.size === 0) return;
      const isHidden = bmBatchMoveDropdown.classList.contains('hidden');
      if (isHidden) {
        await renderBmBatchMoveDropdown();
        bmBatchMoveDropdown.classList.remove('hidden');
        positionBmBatchMoveDropdown();
      } else {
        bmBatchMoveDropdown.classList.add('hidden');
      }
    });
  }

  document.addEventListener('mousedown', (e) => {
    if (!bmBatchMoveDropdown || bmBatchMoveDropdown.classList.contains('hidden')) return;
    if (bmBatchMoveDropdown.contains(e.target)) return;
    if (bmBatchMoveBtn && bmBatchMoveBtn.contains(e.target)) return;
    bmBatchMoveDropdown.classList.add('hidden');
  });

  window.addEventListener('resize', positionBmBatchMoveDropdown);

  if (bmBatchDeleteBtn) {
    bmBatchDeleteBtn.addEventListener('click', async () => {
      if (bmSelected.size === 0) return;
      const list = await shell.getBookmarksTree().catch(() => []);
      const roots = getBmSelectedRoots(list);
      if (roots.length === 0) return;
      if (!(await showConfirm('批量删除', '删除选中的 ' + roots.length + ' 项及其全部内容？'))) return;
      for (const id of roots) {
        const item = list.find(x => x.id === id);
        if (!item) continue;
        if (item.type === 'folder') await shell.deleteFolder(id).catch(() => {});
        else await shell.removeBookmarkById(id).catch(() => {});
      }
      bmSelected.clear();
      toggleBmManageMode(false);
      updateBookmarkButtonState();
    });
  }

  const bmNewFolderBtn = document.getElementById('bm-new-folder');
  if (bmNewFolderBtn) {
    bmNewFolderBtn.addEventListener('click', () => {
      customPrompt('新建文件夹', '新建文件夹', async (name) => {
        const trimmed = (name || '').trim();
        if (!trimmed) return;
        await shell.createFolder(trimmed, '').catch(() => {});
        renderBookmarks();
      });
    });
  }

  btnBookmark.addEventListener('click', async (e) => {
    if (e.shiftKey) { openPanel('bookmark'); return; }
    const active = lastTabs.find(t => t.active);
    if (!active || !active.url || active.url === 'about:blank') {
      openPanel('bookmark');
      return;
    }
    const existing = await shell.findBookmarkByUrl(active.url).catch(() => null);
    if (existing) openBookmarkEdit('edit', existing, null);
    else openBookmarkEdit('add', null, null);
  });

  const menuPopup = document.getElementById('menu-popup');
  const historyPopup = document.getElementById('history-popup');
  const webContextMenu = document.getElementById('web-context-menu');
  let webContextLink = '';

  function closeWebContextMenu() {
    const wasOpen = webContextMenu && !webContextMenu.classList.contains('hidden');
    if (webContextMenu) webContextMenu.classList.add('hidden');
    webContextLink = '';
    if (wasOpen) {
      const isAndroid = document.body.classList.contains('android');
      if (isAndroid) {
        if (window.AndroidBridge && typeof window.AndroidBridge.setOverlayActive === 'function') {
          try { window.AndroidBridge.setOverlayActive(panelOpen !== null); } catch (e) {}
        }
      } else {
        const h = panelOpen !== null ? 2000 : BASE_UI_HEIGHT;
        shell.setUiHeight(h).catch(() => {});
      }
    }
  }

  function showWebContextMenu(info) {
    if (!webContextMenu || !info || !info.linkURL) return;
    webContextLink = info.linkURL;
    webContextMenu.innerHTML = '';
    const item = document.createElement('div');
    item.className = 'web-context-menu-item';
    item.textContent = '新标签页打开链接';
    item.addEventListener('click', (e) => {
      e.stopPropagation();
      const url = webContextLink;
      closeWebContextMenu();
      if (url && typeof shell.contextOpenNewTab === 'function') {
        shell.contextOpenNewTab(url).catch(() => {});
      } else if (url && typeof shell.createTab === 'function') {
        shell.createTab(url).catch(() => {});
      }
    });
    webContextMenu.appendChild(item);
    const isAndroid = document.body.classList.contains('android');
    if (isAndroid) {
      if (window.AndroidBridge && typeof window.AndroidBridge.setOverlayActive === 'function') {
        try { window.AndroidBridge.setOverlayActive(true); } catch (e) {}
      }
    } else {
      shell.setUiHeight(2000).catch(() => {});
    }
    webContextMenu.style.visibility = 'hidden';
    webContextMenu.classList.remove('hidden');
    const doPosition = () => {
      const winW = window.innerWidth;
      const winH = window.innerHeight;
      const pr = webContextMenu.getBoundingClientRect();
      let left, top;
      if (isAndroid) {
        left = (winW - pr.width) / 2;
        top = (winH - pr.height) / 2;
      } else {
        left = info.x || 0;
        top = info.y || 0;
        if (left + pr.width > winW - 8) left = winW - pr.width - 8;
        if (left < 8) left = 8;
        if (top + pr.height > winH - 8) top = winH - pr.height - 8;
        if (top < 8) top = 8;
      }
      webContextMenu.style.left = left + 'px';
      webContextMenu.style.top = top + 'px';
      webContextMenu.style.visibility = '';
    };
    requestAnimationFrame(() => requestAnimationFrame(doPosition));
  }

  if (typeof shell.onWebContextMenu === 'function') {
    shell.onWebContextMenu(showWebContextMenu);
  }

  document.addEventListener('mousedown', (e) => {
    if (webContextMenu && !webContextMenu.classList.contains('hidden') && !webContextMenu.contains(e.target)) {
      closeWebContextMenu();
    }
  });

  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && webContextMenu && !webContextMenu.classList.contains('hidden')) {
      closeWebContextMenu();
    }
  });

  function getMenuAnchor() {
    const isAndroid = document.body.classList.contains('android');
    if (isAndroid) {
      return document.getElementById('dock-menu') || btnMenu;
    }
    return btnMenu;
  }

  function restoreUiAfterMenu() {
    const h = panelOpen !== null ? 2000 : BASE_UI_HEIGHT;
    shell.setUiHeight(h).catch(() => {});
    if (window.AndroidBridge && typeof window.AndroidBridge.setOverlayActive === 'function') {
      try { window.AndroidBridge.setOverlayActive(panelOpen !== null); } catch (e) {}
    }
  }

  function closeMenuPopups() {
    const wasOpen = (menuPopup && !menuPopup.classList.contains('hidden')) || (historyPopup && !historyPopup.classList.contains('hidden'));
    if (menuPopup) menuPopup.classList.add('hidden');
    if (historyPopup) historyPopup.classList.add('hidden');
    if (wasOpen) restoreUiAfterMenu();
  }

  function positionPopup(popup, anchorEl) {
    if (!popup || !anchorEl) return;
    const anchorRect = anchorEl.getBoundingClientRect();
    popup.classList.remove('hidden');
    const pr = popup.getBoundingClientRect();
    const winW = window.innerWidth;
    const winH = window.innerHeight;
    let left = anchorRect.right - pr.width;
    if (left < 8) left = 8;
    if (left + pr.width > winW - 8) left = winW - pr.width - 8;
    popup.style.left = left + 'px';
    const isAndroid = document.body.classList.contains('android');
    let top;
    if (isAndroid) {
      top = anchorRect.top - pr.height - 4;
      if (top < 8) top = Math.max(8, anchorRect.bottom + 4);
    } else {
      top = anchorRect.bottom + 4;
      if (top + pr.height > winH - 8) top = Math.max(8, anchorRect.top - pr.height - 4);
    }
    popup.style.top = top + 'px';
  }

  window.addEventListener('resize', () => {
    if (menuPopup && !menuPopup.classList.contains('hidden')) positionPopup(menuPopup, getMenuAnchor());
    if (historyPopup && !historyPopup.classList.contains('hidden')) positionPopup(historyPopup, getMenuAnchor());
  });

  function buildMenuPopup() {
    if (!menuPopup) return;
    menuPopup.innerHTML = '';
    const items = [
      { label: '书签', action: 'bookmarks' },
      { label: '历史', action: 'history-submenu', arrow: '▸' },
      { label: 'TTS 设置', action: 'settings' },
      { label: '数据同步 / 备份', action: 'sync' },
      { label: '同步设备', action: 'lan-tabs' },
      { label: '日志', action: 'logs' },
      { label: '开发者工具', action: 'devtools' },
      { label: '退出', action: 'quit' }
    ];
    items.forEach(it => {
      const el = document.createElement('div');
      el.className = 'popup-menu-item';
      const label = document.createElement('span');
      label.textContent = it.label;
      el.appendChild(label);
      if (it.arrow) {
        const arrow = document.createElement('span');
        arrow.className = 'popup-menu-arrow';
        arrow.textContent = it.arrow;
        el.appendChild(arrow);
      }
      el.addEventListener('click', () => {
        if (it.action === 'history-submenu') {
          menuPopup.classList.add('hidden');
          buildHistoryPopup();
          if (historyPopup) positionPopup(historyPopup, getMenuAnchor());
        } else {
          closeMenuPopups();
          if (it.action === 'bookmarks') openPanel('bookmark');
          else if (it.action === 'settings') openPanel('settings');
          else if (it.action === 'sync') openPanel('sync');
          else if (it.action === 'lan-tabs') openPanel('lan-tabs');
          else if (it.action === 'logs') openPanel('logs');
          else if (it.action === 'devtools') {
            if (shell.platform === 'android') {
              toast('安卓端暂不支持开发者工具', 2000);
            } else if (typeof shell.openDevTools === 'function') {
              shell.openDevTools().then(r => {
                if (r && !r.ok) toast('打开失败：' + (r.error || '未知错误'), 2500);
              }).catch(() => toast('打开失败', 2000));
            } else {
              toast('当前平台不支持', 2000);
            }
          }
          else if (it.action === 'quit') { try { shell.close(); } catch (e) {} }
        }
      });
      menuPopup.appendChild(el);
    });
  }

  function buildHistoryPopup() {
    if (!historyPopup) return;
    historyPopup.innerHTML = '';
    const header = document.createElement('div');
    header.className = 'popup-menu-header';
    const back = document.createElement('span');
    back.className = 'popup-menu-back';
    back.textContent = '‹';
    back.title = '返回';
    back.addEventListener('click', (e) => {
      e.stopPropagation();
      historyPopup.classList.add('hidden');
      buildMenuPopup();
      if (menuPopup) positionPopup(menuPopup, getMenuAnchor());
    });
    const title = document.createElement('span');
    title.className = 'popup-menu-title';
    title.textContent = '历史';
    header.appendChild(back);
    header.appendChild(title);
    historyPopup.appendChild(header);
    const items = [
      { label: '最近关闭的标签页', action: 'closed-tabs' },
      { label: '历史记录', action: 'history' }
    ];
    items.forEach(it => {
      const el = document.createElement('div');
      el.className = 'popup-menu-item';
      const label = document.createElement('span');
      label.textContent = it.label;
      el.appendChild(label);
      el.addEventListener('click', () => {
        closeMenuPopups();
        if (it.action === 'closed-tabs') openPanel('closed-tabs');
        else if (it.action === 'history') openPanel('history');
      });
      historyPopup.appendChild(el);
    });
  }

  function showMenuPopup() {
    if (!menuPopup) return;
    closeMenuPopups();
    buildMenuPopup();
    shell.setUiHeight(2000).catch(() => {});
    if (window.AndroidBridge && typeof window.AndroidBridge.setOverlayActive === 'function') {
      try { window.AndroidBridge.setOverlayActive(true); } catch (e) {}
    }
    setTimeout(() => { positionPopup(menuPopup, getMenuAnchor()); }, 10);
  }

  if (btnMenu) {
    btnMenu.addEventListener('click', (e) => {
      e.stopPropagation();
      if (menuPopup && !menuPopup.classList.contains('hidden')) {
        closeMenuPopups();
        return;
      }
      showMenuPopup();
    });
  }

  document.addEventListener('mousedown', (e) => {
    const anchor = getMenuAnchor();
    const inMenu = (menuPopup && menuPopup.contains(e.target)) || (historyPopup && historyPopup.contains(e.target));
    const inAnchor = anchor && anchor.contains(e.target);
    if (inMenu || inAnchor) return;
    if ((menuPopup && !menuPopup.classList.contains('hidden')) || (historyPopup && !historyPopup.classList.contains('hidden'))) {
      closeMenuPopups();
    }
  });
  if (btnTabs) btnTabs.addEventListener('click', () => openPanel('tab'));

  // ── 浮窗（仅 Android）──
  const dockFloat = document.getElementById('dock-float');
  if (dockFloat) {
    dockFloat.addEventListener('click', () => {
      if (typeof shell.startFloatService === 'function') {
        shell.startFloatService().catch(() => {});
      } else {
        toast('当前平台不支持浮窗', 2000);
      }
    });
  }

  if (typeof shell.onFloatError === 'function') {
    shell.onFloatError((data) => {
      toast(data && data.message ? data.message : '浮窗启动失败', 3000);
    });
  }

  // ── TTS 按钮（三态图标，状态条由底部独立视图承载）──
  function updateTtsButton() {
    const dockTts = document.getElementById('dock-tts');
    const androidBar = document.getElementById('android-tts-bar');
    const androidProgress = document.getElementById('android-tts-progress');
    function setBar(active) {
      if (androidBar) androidBar.classList.toggle('active', active);
      if (window.AndroidBridge && typeof window.AndroidBridge.setTtsBarActive === 'function') {
        try { window.AndroidBridge.setTtsBarActive(active); } catch (e) {}
      }
    }
    if (ttsState === 'reading') {
      btnTts.textContent = '⏸';
      btnTts.title = '暂停朗读';
      if (dockTts) { dockTts.textContent = '⏸'; dockTts.title = '暂停朗读'; }
      setBar(true);
      if (androidProgress) androidProgress.textContent = '朗读中 ' + (ttsIndex + 1) + '/' + ttsTotal;
    } else if (ttsState === 'paused') {
      btnTts.textContent = '▶';
      btnTts.title = '继续朗读';
      if (dockTts) { dockTts.textContent = '▶'; dockTts.title = '继续朗读'; }
      setBar(true);
      if (androidProgress) androidProgress.textContent = '已暂停 ' + (ttsIndex + 1) + '/' + ttsTotal;
    } else {
      btnTts.textContent = '🔊';
      btnTts.title = '朗读';
      if (dockTts) { dockTts.textContent = '🔊'; dockTts.title = '朗读'; }
      setBar(false);
    }
  }

  shell.onTtsState((data) => {
    if (!data) return;
    if (data.error === 'no-content') {
      toast('当前页面没有可朗读的内容', 2000);
      return;
    }
    ttsState = data.state || 'idle';
    if (typeof data.index === 'number') ttsIndex = data.index;
    if (typeof data.total === 'number') ttsTotal = data.total;
    updateTtsButton();
  });

  window.__androidTtsNoContent = function () {
    toast('当前页面没有可朗读的内容', 2000);
  };

  btnTts.addEventListener('click', async () => {
    try {
      if (ttsState === 'idle') await shell.ttsStart();
      else if (ttsState === 'reading') await shell.ttsPause();
      else if (ttsState === 'paused') await shell.ttsStart();
    } catch (err) {}
  });

  // ── 语音列表与设置 ──
  let savedVoiceName = '';

  function applyVoiceSelection(name) {
    if (!name) return false;
    const has = Array.from(setTtsEngine.options).some(o => o.value === name);
    if (has) { setTtsEngine.value = name; return true; }
    return false;
  }

  function fillVoices(voices) {
    const current = setTtsEngine.value || savedVoiceName;
    while (setTtsEngine.options.length > 1) setTtsEngine.remove(1);
    if (!voices || !voices.length) return;
    voices.forEach(v => {
      const opt = document.createElement('option');
      opt.value = v.name;
      opt.textContent = v.name + ' (' + v.lang + ')';
      setTtsEngine.appendChild(opt);
    });
    if (current) applyVoiceSelection(current);
  }

  shell.onTtsVoices(fillVoices);

  shell.ttsGetOptions().then((data) => {
    if (!data) return;
    if (data.voiceName !== undefined) savedVoiceName = data.voiceName;
    if (data.rate !== undefined) {
      setTtsRate.value = data.rate;
      setTtsRateVal.textContent = parseFloat(data.rate).toFixed(1);
    }
    if (data.blockSize !== undefined) setTtsBlockSize.value = data.blockSize;
    if (data.scrollRatio !== undefined) {
      setTtsScrollRatio.value = data.scrollRatio;
      setTtsScrollRatioVal.textContent = parseFloat(data.scrollRatio).toFixed(2);
    }
    if (data.voices) fillVoices(data.voices);
    applyVoiceSelection(savedVoiceName);
  }).catch(() => {});

  setTtsEngine.addEventListener('change', () => {
    shell.ttsSetOptions({ voiceName: setTtsEngine.value }).catch(() => {});
  });
  setTtsRate.addEventListener('input', () => {
    setTtsRateVal.textContent = parseFloat(setTtsRate.value).toFixed(1);
  });
  setTtsRate.addEventListener('change', () => {
    shell.ttsSetOptions({ rate: parseFloat(setTtsRate.value) }).catch(() => {});
  });
  setTtsBlockSize.addEventListener('change', () => {
    shell.ttsSetOptions({ blockSize: parseInt(setTtsBlockSize.value) || 80 }).catch(() => {});
  });
  setTtsScrollRatio.addEventListener('input', () => {
    setTtsScrollRatioVal.textContent = parseFloat(setTtsScrollRatio.value).toFixed(2);
  });
  setTtsScrollRatio.addEventListener('change', () => {
    shell.ttsSetOptions({ scrollRatio: parseFloat(setTtsScrollRatio.value) }).catch(() => {});
  });

  // ── 标签面板 ──
  function renderTabPanel() {
    shell.getTabList().then((list) => {
      tabList.innerHTML = '';
      if (!list || !list.length) {
        const empty = document.createElement('div');
        empty.className = 'tab-empty';
        empty.textContent = '没有打开的标签页';
        tabList.appendChild(empty);
        return;
      }
      list.forEach(t => {
        const item = document.createElement('div');
        item.className = 'tab-item' + (t.active ? ' active' : '');
        const dot = document.createElement('span'); dot.className = 'tab-dot';
        const main = document.createElement('div'); main.className = 'tab-main';
        const title = document.createElement('div'); title.className = 'tab-title';
        title.textContent = t.title || '新标签页';
        title.title = t.title || '';
        const url = document.createElement('div'); url.className = 'tab-url';
        url.textContent = t.url || '';
        url.title = t.url || '';
        main.appendChild(title);
        main.appendChild(url);
        const closeBtn = document.createElement('span'); closeBtn.className = 'tab-close'; closeBtn.textContent = '✕';
        closeBtn.title = '关闭';
        closeBtn.addEventListener('click', (e) => {
          e.stopPropagation();
          console.log('[tabPanel] click close id=' + t.id);
          shell.closeTab(t.id).then((r) => {
            console.log('[tabPanel] result=' + JSON.stringify(r));
            if (r && r.needConfirm) handleCloseTabConfirm(t.id, r.link);
          }).catch(() => {});
        });
        item.appendChild(dot);
        item.appendChild(main);
        item.appendChild(closeBtn);
        item.addEventListener('click', () => {
          shell.switchTab(t.id).catch(() => {});
          closePanel();
        });
        tabList.appendChild(item);
      });
    }).catch(() => {
      tabList.innerHTML = '<div class="tab-empty">读取失败</div>';
    });
  }

  const tabNewBtn = document.getElementById('tab-new-btn');
  if (tabNewBtn) {
    tabNewBtn.addEventListener('click', () => {
      shell.createTab('').catch(() => {});
      closePanel();
    });
  }

  // ── 菜单与历史 ──
  function formatRelativeTime(ts) {
    if (!ts) return '';
    const diff = Date.now() - ts;
    const min = Math.floor(diff / 60000);
    if (min < 1) return '刚刚';
    if (min < 60) return min + ' 分钟前';
    const hr = Math.floor(min / 60);
    if (hr < 24) return hr + ' 小时前';
    const day = Math.floor(hr / 24);
    if (day < 30) return day + ' 天前';
    try { return new Date(ts).toLocaleDateString(); } catch (e) { return ''; }
  }

  function renderClosedTabs() {
    if (!closedTabsList) return;
    if (typeof shell.getClosedTabs !== 'function') {
      closedTabsList.innerHTML = '<div class="closed-empty">当前平台不支持</div>';
      return;
    }
    shell.getClosedTabs().then((list) => {
      closedTabsList.innerHTML = '';
      const TTL = 30 * 24 * 60 * 60 * 1000;
      const now = Date.now();
      const filtered = (list || []).filter(t => {
        if (!t.closedAt) return true;
        return (now - t.closedAt) < TTL;
      });
      filtered.sort((a, b) => (b.closedAt || 0) - (a.closedAt || 0));
      if (!filtered.length) {
        const empty = document.createElement('div');
        empty.className = 'closed-empty';
        empty.textContent = '最近 30 天内没有关闭的标签页';
        closedTabsList.appendChild(empty);
        return;
      }
      filtered.forEach(t => {
        const item = document.createElement('div');
        item.className = 'closed-item';
        const main = document.createElement('div');
        main.className = 'closed-main';
        const title = document.createElement('div');
        title.className = 'closed-title';
        title.textContent = t.title || t.url || '未命名';
        title.title = t.title || '';
        const meta = document.createElement('div');
        meta.className = 'closed-meta';
        const rel = formatRelativeTime(t.closedAt);
        meta.textContent = rel ? rel + (t.url ? ' · ' + t.url : '') : (t.url || '');
        meta.title = t.url || '';
        main.appendChild(title);
        main.appendChild(meta);
        const restore = document.createElement('span');
        restore.className = 'closed-restore';
        restore.textContent = '↺';
        restore.title = '恢复';
        restore.addEventListener('click', () => {
          if (shell.platform === 'android') {
            shell.createTab(t.url || '').then(() => { renderClosedTabs(); }).catch(() => {});
          } else if (typeof shell.reopenClosedTab === 'function' && t.id) {
            shell.reopenClosedTab(t.id).then(() => { renderClosedTabs(); }).catch(() => {});
          } else {
            shell.createTab(t.url || '').then(() => { renderClosedTabs(); }).catch(() => {});
          }
          closePanel();
        });
        item.appendChild(main);
        item.appendChild(restore);
        closedTabsList.appendChild(item);
      });
    }).catch(() => {
      closedTabsList.innerHTML = '<div class="closed-empty">读取失败</div>';
    });
  }

  const menuBookmarks = document.getElementById('menu-bookmarks');
  if (menuBookmarks) menuBookmarks.addEventListener('click', () => openPanel('bookmark'));

  const menuHistory = document.getElementById('menu-history');
  if (menuHistory) menuHistory.addEventListener('click', () => openPanel('history-submenu'));

  const menuTtsSettings = document.getElementById('menu-tts-settings');
  if (menuTtsSettings) menuTtsSettings.addEventListener('click', () => openPanel('settings'));

  const historyBack = document.getElementById('history-submenu-back');
  if (historyBack) historyBack.addEventListener('click', () => openPanel('menu'));

  const menuClosedTabs = document.getElementById('menu-closed-tabs');
  if (menuClosedTabs) menuClosedTabs.addEventListener('click', () => openPanel('closed-tabs'));

  const menuHistoryRecords = document.getElementById('menu-history-records');
  if (menuHistoryRecords) menuHistoryRecords.addEventListener('click', () => openPanel('history'));

  // ── 历史记录渲染 ──
  function formatTime(ts) {
    const d = new Date(ts || 0);
    return String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0');
  }

  function formatDateLabel(d) {
    const now = new Date();
    const y = d.getFullYear(), m = d.getMonth(), day = d.getDate();
    const ny = now.getFullYear(), nm = now.getMonth(), nd = now.getDate();
    if (y === ny && m === nm && day === nd) return '今天';
    const yesterday = new Date(now.getTime() - 86400000);
    if (y === yesterday.getFullYear() && m === yesterday.getMonth() && day === yesterday.getDate()) return '昨天';
    return y + '-' + String(m + 1).padStart(2, '0') + '-' + String(day).padStart(2, '0');
  }

  function formatSize(bytes) {
    if (!bytes || bytes <= 0) return '0 B';
    if (bytes < 1024) return bytes + ' B';
    if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
    return (bytes / 1024 / 1024).toFixed(2) + ' MB';
  }

  function buildHistoryRow(e) {
    const row = document.createElement('div');
    row.className = 'history-item';
    const time = document.createElement('span');
    time.className = 'history-time';
    time.textContent = formatTime(e.visitedAt);
    const main = document.createElement('div');
    main.className = 'history-main';
    const title = document.createElement('div');
    title.className = 'history-title';
    title.textContent = e.title || e.url || '未命名';
    title.title = e.title || '';
    const url = document.createElement('div');
    url.className = 'history-url';
    url.textContent = e.url || '';
    url.title = e.url || '';
    main.appendChild(title);
    main.appendChild(url);
    const del = document.createElement('span');
    del.className = 'history-del';
    del.textContent = '✕';
    del.title = '删除这条';
    del.addEventListener('click', (ev) => {
      ev.stopPropagation();
      if (typeof shell.deleteHistoryEntry !== 'function') return;
      shell.deleteHistoryEntry(e.id).then(() => renderHistory()).catch(() => {});
    });
    main.addEventListener('click', () => {
      if (e.url) shell.createTab(e.url).catch(() => {});
      closePanel();
    });
    row.appendChild(time);
    row.appendChild(main);
    row.appendChild(del);
    return row;
  }

  function renderHistory() {
    if (!historyList) return;
    if (typeof shell.getHistory !== 'function') {
      historyList.innerHTML = '<div class="history-empty">当前平台不支持</div>';
      return;
    }
    shell.getHistory().then((list) => {
      historyList.innerHTML = '';
      const sorted = (list || []).slice().sort((a, b) => (b.visitedAt || 0) - (a.visitedAt || 0));
      if (!sorted.length) {
        const empty = document.createElement('div');
        empty.className = 'history-empty';
        empty.textContent = '暂无历史记录';
        historyList.appendChild(empty);
        return;
      }
      const groups = {};
      const order = [];
      sorted.forEach(e => {
        const d = new Date(e.visitedAt || 0);
        const key = d.getFullYear() + '-' + (d.getMonth() + 1) + '-' + d.getDate();
        if (!groups[key]) { groups[key] = { date: d, items: [] }; order.push(key); }
        groups[key].items.push(e);
      });
      order.forEach(key => {
        const g = groups[key];
        const header = document.createElement('div');
        header.className = 'history-date-header';
        header.textContent = formatDateLabel(g.date);
        historyList.appendChild(header);
        g.items.forEach(e => historyList.appendChild(buildHistoryRow(e)));
      });
    }).catch(() => {
      historyList.innerHTML = '<div class="history-empty">读取失败</div>';
    });
    if (typeof shell.getHistorySize === 'function') {
      shell.getHistorySize().then(size => {
        if (historySizeText) historySizeText.textContent = '占用空间：' + formatSize(size);
      }).catch(() => {});
    }
  }

  if (historyDelToday) historyDelToday.addEventListener('click', async () => {
    const start = new Date(); start.setHours(0, 0, 0, 0);
    if (!(await showConfirm('删除历史记录', '删除今天之前的所有历史记录？'))) return;
    if (typeof shell.deleteHistoryBefore !== 'function') return;
    shell.deleteHistoryBefore(start.getTime()).then(() => renderHistory()).catch(() => {});
  });

  if (historyDelWeek) historyDelWeek.addEventListener('click', async () => {
    const ts = Date.now() - 7 * 24 * 60 * 60 * 1000;
    if (!(await showConfirm('删除历史记录', '删除 7 天前的所有历史记录？'))) return;
    if (typeof shell.deleteHistoryBefore !== 'function') return;
    shell.deleteHistoryBefore(ts).then(() => renderHistory()).catch(() => {});
  });

  if (historyDelAll) historyDelAll.addEventListener('click', async () => {
    if (!(await showConfirm('清空历史记录', '删除全部历史记录？此操作不可撤销。'))) return;
    if (typeof shell.deleteHistoryBefore !== 'function') return;
    shell.deleteHistoryBefore(Date.now() + 86400000).then(() => renderHistory()).catch(() => {});
  });

  // ── 设备编辑弹窗 ──
  function renderLanEditAltRow(alt) {
    const row = document.createElement('div');
    row.className = 'lan-alt-row';
    const hostInput = document.createElement('input');
    hostInput.type = 'text';
    hostInput.placeholder = '备用 IP';
    hostInput.value = (alt && alt.host) || '';
    const portInput = document.createElement('input');
    portInput.type = 'number';
    portInput.className = 'alt-port';
    portInput.placeholder = '端口';
    portInput.min = '1';
    portInput.max = '65535';
    portInput.value = (alt && alt.port) || '';
    const delBtn = document.createElement('button');
    delBtn.className = 'alt-del';
    delBtn.textContent = '✕';
    delBtn.title = '删除';
    delBtn.addEventListener('click', () => row.remove());
    row.appendChild(hostInput);
    row.appendChild(portInput);
    row.appendChild(delBtn);
    return row;
  }

  function renderLanDeviceEdit() {
    if (!lanEditDeviceId) return;
    const dev = lastLanDevices.find(d => d.id === lanEditDeviceId);
    if (!dev) { closePanel(); return; }
    if (lanEditName) lanEditName.value = dev.name || '';
    if (lanEditHost) lanEditHost.value = dev.host || '';
    if (lanEditPort) lanEditPort.value = dev.port || '';
    if (lanEditToken) lanEditToken.value = dev.token || '';
    if (lanEditAlts) {
      lanEditAlts.innerHTML = '';
      const alts = Array.isArray(dev.altHosts) ? dev.altHosts : [];
      alts.forEach(a => lanEditAlts.appendChild(renderLanEditAltRow(a)));
    }
  }

  if (lanEditAddAlt) {
    lanEditAddAlt.addEventListener('click', () => {
      if (!lanEditAlts) return;
      lanEditAlts.appendChild(renderLanEditAltRow({ host: '', port: '' }));
    });
  }
  if (lanEditCancel) lanEditCancel.addEventListener('click', () => { lanEditDeviceId = null; closePanel(); });
  if (lanEditSave) {
    lanEditSave.addEventListener('click', async () => {
      if (!lanEditDeviceId) { closePanel(); return; }
      const name = (lanEditName && lanEditName.value.trim()) || '';
      const host = (lanEditHost && lanEditHost.value.trim()) || '';
      const port = lanEditPort ? (parseInt(lanEditPort.value, 10) || 0) : 0;
      const token = (lanEditToken && lanEditToken.value) || '';
      if (!host) { toast('请输入 IP 地址', 2000); return; }
      if (!port || port <= 0 || port >= 65536) { toast('请输入正确的端口', 2000); return; }
      const altHosts = [];
      if (lanEditAlts) {
        const rows = lanEditAlts.querySelectorAll('.lan-alt-row');
        rows.forEach(r => {
          const inputs = r.querySelectorAll('input');
          if (inputs.length >= 2) {
            const ah = inputs[0].value.trim();
            const ap = parseInt(inputs[1].value, 10) || 0;
            if (ah && ap > 0 && ap < 65536) altHosts.push({ host: ah, port: ap });
          }
        });
      }
      if (typeof shell.lanUpdateDevice !== 'function') { closePanel(); return; }
      const list = await shell.lanUpdateDevice(lanEditDeviceId, { name, host, port, token, altHosts }).catch(() => []);
      lanEditDeviceId = null;
      renderLanDevices(list);
      toast('设备已保存', 2000);
      closePanel();
    });
  }

  // ── 日志面板 ──
  function renderLogs() {
    if (!logsContent) return;
    if (typeof shell.getLogs !== 'function') {
      logsContent.textContent = '当前平台不支持';
      return;
    }
    shell.getLogs().then((text) => {
      logsContent.textContent = text || '（暂无日志）';
      logsContent.scrollTop = logsContent.scrollHeight;
    }).catch(() => { logsContent.textContent = '读取失败'; });
  }

  if (logsRefreshBtn) logsRefreshBtn.addEventListener('click', () => renderLogs());
  if (logsClearBtn) logsClearBtn.addEventListener('click', async () => {
    if (typeof shell.clearLogs !== 'function') return;
    await shell.clearLogs().catch(() => {});
    renderLogs();
  });
  if (logsCopyBtn) logsCopyBtn.addEventListener('click', async () => {
    const txt = logsContent ? logsContent.textContent : '';
    if (!txt) { toast('没有可复制的内容', 2000); return; }
    try {
      if (navigator.clipboard && navigator.clipboard.writeText) {
        await navigator.clipboard.writeText(txt);
      } else {
        const ta = document.createElement('textarea');
        ta.value = txt;
        document.body.appendChild(ta);
        ta.select();
        document.execCommand('copy');
        document.body.removeChild(ta);
      }
      toast('日志已复制', 2000);
    } catch (e) {
      toast('复制失败：' + (e && e.message ? e.message : e), 2500);
    }
  });

  // ── 面板关闭 ──
  document.querySelectorAll('[data-close]').forEach(el => {
    el.addEventListener('click', () => closePanel());
  });

  panelLayer.addEventListener('click', (e) => {
    if (e.target === panelLayer) closePanel();
  });

  const androidTtsScrollBtn = document.getElementById('android-tts-scroll');
  const androidTtsStopBtn = document.getElementById('android-tts-stop');
  if (androidTtsScrollBtn) {
    androidTtsScrollBtn.addEventListener('click', () => shell.ttsScrollToCurrent().catch(() => {}));
  }
  if (androidTtsStopBtn) {
    androidTtsStopBtn.addEventListener('click', () => shell.ttsStop().catch(() => {}));
  }

  // ── Windows 端键盘快捷键 ──
  // Android WebView 没有物理键盘，跳过
  if (!/Android/i.test(navigator.userAgent)) {
    document.addEventListener('keydown', (e) => {
      const ctrl = e.ctrlKey || e.metaKey;
      const alt = e.altKey;
      const k = (e.key || '').toLowerCase();

      if (ctrl && !e.shiftKey && !alt && k === 't') {
        e.preventDefault();
        shell.createTab('').catch(() => {});
        return;
      }
      if (ctrl && !e.shiftKey && !alt && k === 'w') {
        e.preventDefault();
        const active = lastTabs.find(t => t.active);
        if (active) shell.closeTab(active.id).then((r) => {
          if (r && r.needConfirm) handleCloseTabConfirm(active.id, r.link);
        }).catch(() => {});
        return;
      }
      if (ctrl && !e.shiftKey && !alt && k === 'l') {
        e.preventDefault();
        addrInput.focus();
        addrInput.select();
        return;
      }
      if ((ctrl && !e.shiftKey && !alt && k === 'r') || e.key === 'F5') {
        e.preventDefault();
        shell.reload().catch(() => {});
        return;
      }
      if (ctrl && e.key === 'Tab') {
        e.preventDefault();
        if (lastTabs.length < 2) return;
        const idx = lastTabs.findIndex(t => t.active);
        let next = e.shiftKey ? idx - 1 : idx + 1;
        if (next < 0) next = lastTabs.length - 1;
        if (next >= lastTabs.length) next = 0;
        shell.switchTab(lastTabs[next].id).catch(() => {});
        return;
      }
      if (alt && e.key === 'ArrowLeft') {
        e.preventDefault();
        shell.goBack().catch(() => {});
        return;
      }
      if (alt && e.key === 'ArrowRight') {
        e.preventDefault();
        shell.goForward().catch(() => {});
        return;
      }
    });
  }

  if (typeof shell.onShortcutCloseTabConfirm === 'function') {
    shell.onShortcutCloseTabConfirm((info) => {
      if (info && info.tabId !== undefined && info.link) {
        handleCloseTabConfirm(info.tabId, info.link);
      }
    });
  }

  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && panelOpen) closePanel();
  });

  (function moveOrphanPanels() {
    const pl = document.getElementById('panel-layer');
    if (!pl) return;
    ['logs-panel', 'lan-device-edit-panel', 'confirm-panel'].forEach(id => {
      const el = document.getElementById(id);
      if (el && el.parentNode !== pl) {
        try { pl.appendChild(el); } catch (e) {}
      }
    });
  })();
})();
