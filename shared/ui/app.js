(function () {
  const shell = window.browserShell;
  if (!shell) {
    document.body.innerHTML = '<div style="padding:20px;color:#c00">未检测到 shell 桥接，请通过 Electron 启动本页面。</div>';
    return;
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
  const btnMenu = $('btn-menu');
  const winMin = $('win-min');
  const winMax = $('win-max');
  const winClose = $('win-close');
  const progressBar = $('progress-bar');
  const panelLayer = $('panel-layer');
  const bookmarkPanel = $('bookmark-panel');
  const bookmarkList = $('bookmark-list');
  const settingsPanel = $('settings-panel');
  const setTtsRate = $('set-tts-rate');
  const setTtsRateVal = $('set-tts-rate-val');
  const setTtsScrollRatio = $('set-tts-scroll-ratio');
  const setTtsScrollRatioVal = $('set-tts-scroll-ratio-val');

  let lastTabs = [];
  let panelOpen = null;

  // ── 窗口控制 ──
  winMin.addEventListener('click', () => shell.minimize());
  winMax.addEventListener('click', () => shell.toggleMaximize());
  winClose.addEventListener('click', () => shell.close());

  // ── 标签渲染 ──
  function renderTabs(list) {
    lastTabs = list || [];
    tabsEl.innerHTML = '';
    if (!lastTabs.length) {
      addrInput.value = '';
      return;
    }
    const active = lastTabs.find(t => t.active);
    if (active && document.activeElement !== addrInput) {
      addrInput.value = active.url && active.url !== 'about:blank' ? active.url : '';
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
        shell.closeTab(t.id);
      });
      el.appendChild(title);
      el.appendChild(closeBtn);
      el.addEventListener('click', () => shell.switchTab(t.id));
      tabsEl.appendChild(el);
    });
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
    if (!url) return;
    shell.navigate(url).catch(() => {});
    addrInput.blur();
  }

  addrInput.addEventListener('keydown', (e) => {
    if (e.key === 'Enter') doNavigate();
    else if (e.key === 'Escape') addrInput.blur();
  });

  // ── 导航按钮 ──
  navBack.addEventListener('click', () => shell.goBack().catch(() => {}));
  navForward.addEventListener('click', () => shell.goForward().catch(() => {}));
  navReload.addEventListener('click', () => shell.reload().catch(() => {}));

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
      setTimeout(() => {
        progressBar.classList.remove('done');
      }, 400);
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

  // ── 下载完成提示 ──
  shell.onDownloadDone((info) => {
    if (info.state === 'completed') {
      toast('已下载：' + info.filename + '（保存到程序目录 Downloads）', 3500);
    } else if (info.state === 'cancelled') {
      toast('下载已取消', 2000);
    } else {
      toast('下载失败：' + info.filename, 3000);
    }
  });

  btnDownload.addEventListener('click', () => {
    toast('普通下载会存到程序目录的 Downloads 文件夹；部分网页的 blob 下载暂不支持，后续迭代再加入。', 4000);
  });

  // ── 面板控制 ──
  async function openPanel(name) {
    if (panelOpen === name) {
      await closePanel();
      return;
    }
    await shell.setUiHeight(2000).catch(() => {});
    panelLayer.classList.remove('hidden');
    bookmarkPanel.classList.toggle('hidden', name !== 'bookmark');
    settingsPanel.classList.toggle('hidden', name !== 'settings');
    panelOpen = name;
    if (name === 'bookmark') renderBookmarks();
  }

  async function closePanel() {
    if (panelOpen === null) return;
    panelOpen = null;
    panelLayer.classList.add('hidden');
    bookmarkPanel.classList.add('hidden');
    settingsPanel.classList.add('hidden');
    await shell.setUiHeight(80).catch(() => {});
  }

  // ── 收藏面板 ──
  function renderBookmarks() {
    shell.getBookmarks().then((list) => {
      bookmarkList.innerHTML = '';
      if (!list || !list.length) {
        const empty = document.createElement('div');
        empty.className = 'bm-empty';
        empty.textContent = '暂无收藏';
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
        title.title = bm.title || bm.url;
        const url = document.createElement('div');
        url.className = 'bm-url';
        url.textContent = bm.url;
        main.appendChild(title);
        main.appendChild(url);
        const del = document.createElement('span');
        del.className = 'bm-del';
        del.textContent = '✕';
        del.title = '删除';
        del.addEventListener('click', async (e) => {
          e.stopPropagation();
          await shell.removeBookmark(idx).catch(() => {});
          renderBookmarks();
        });
        item.appendChild(main);
        item.appendChild(del);
        item.addEventListener('click', () => {
          shell.navigate(bm.url).catch(() => {});
          closePanel();
        });
        bookmarkList.appendChild(item);
      });
    }).catch(() => {
      bookmarkList.innerHTML = '<div class="bm-empty">读取失败</div>';
    });
  }

  // ── 收藏按钮 ──
  btnBookmark.addEventListener('click', async (e) => {
    if (e.shiftKey) {
      openPanel('bookmark');
      return;
    }
    const active = lastTabs.find(t => t.active);
    if (!active || !active.url || active.url === 'about:blank') {
      openPanel('bookmark');
      return;
    }
    const list = await shell.getBookmarks().catch(() => []);
    if (list.some(b => b.url === active.url)) {
      openPanel('bookmark');
      return;
    }
    try {
      await shell.addBookmark({ title: active.title || active.url, url: active.url });
      toast('已收藏', 1500);
    } catch (err) {
      toast('收藏失败', 2000);
    }
  });

  // ── 设置按钮 ──
  btnMenu.addEventListener('click', () => openPanel('settings'));

  // ── TTS 按钮（功能待接入） ──
  btnTts.addEventListener('click', () => {
    toast('朗读功能将在下一批接入', 2000);
  });

  // ── 设置面板 range 联动显示 ──
  setTtsRate.addEventListener('input', () => {
    setTtsRateVal.textContent = parseFloat(setTtsRate.value).toFixed(1);
  });
  setTtsScrollRatio.addEventListener('input', () => {
    setTtsScrollRatioVal.textContent = parseFloat(setTtsScrollRatio.value).toFixed(2);
  });

  // ── 面板关闭 ──
  document.querySelectorAll('[data-close]').forEach(el => {
    el.addEventListener('click', () => closePanel());
  });

  panelLayer.addEventListener('click', (e) => {
    if (e.target === panelLayer) closePanel();
  });

  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && panelOpen) closePanel();
  });
})();
