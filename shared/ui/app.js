(function () {
  const shell = window.browserShell;
  if (!shell) {
    document.body.innerHTML = '<div style="padding:20px;color:#c00">未检测到 shell 桥接，请通过 Electron 启动本页面。</div>';
    return;
  }

  const tabsEl = document.getElementById('tabs');
  const newTabBtn = document.getElementById('new-tab-btn');
  const addrInput = document.getElementById('addr-input');
  const navBack = document.getElementById('nav-back');
  const navForward = document.getElementById('nav-forward');
  const navReload = document.getElementById('nav-reload');
  const btnBookmark = document.getElementById('btn-bookmark');
  const btnDownload = document.getElementById('btn-download');
  const btnMenu = document.getElementById('btn-menu');
  const winMin = document.getElementById('win-min');
  const winMax = document.getElementById('win-max');
  const winClose = document.getElementById('win-close');

  // ── 窗口控制 ──
  winMin.addEventListener('click', () => shell.minimize());
  winMax.addEventListener('click', () => shell.toggleMaximize());
  winClose.addEventListener('click', () => shell.close());

  // ── 标签渲染 ──
  let lastTabs = [];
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

  // ── 新建标签 ──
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
  navReload.disabled = false;

  shell.onNavState((state) => {
    navBack.disabled = !state.canGoBack;
    navForward.disabled = !state.canGoForward;
  });

  // ── 轻量 toast ──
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

  // ── 下载完成通知 ──
  shell.onDownloadDone((info) => {
    if (info.state === 'completed') {
      toast('已下载：' + info.filename + '（保存到程序目录 Downloads）', 3500);
    } else if (info.state === 'cancelled') {
      toast('下载已取消', 2000);
    } else {
      toast('下载失败：' + info.filename, 3000);
    }
  });

  // 下载按钮：提示保存位置与 blob 限制
  btnDownload.addEventListener('click', () => {
    toast('普通下载会存到程序目录的 Downloads 文件夹；部分网页的 blob 下载暂不支持，后续迭代再加入。', 4000);
  });

  // ── 收藏面板 ──
  let bookmarkPanel = null;

  function closeBookmarkPanel() {
    if (bookmarkPanel) {
      bookmarkPanel.remove();
      bookmarkPanel = null;
    }
  }

  function openBookmarkPanel() {
    closeBookmarkPanel();
    const panel = document.createElement('div');
    panel.style.cssText = 'position:fixed;top:80px;right:8px;width:320px;max-height:60vh;overflow:auto;background:#fff;border:1px solid #d5d8dc;border-radius:8px;box-shadow:0 4px 16px rgba(0,0,0,0.15);z-index:9998;font-size:13px;';
    document.body.appendChild(panel);
    bookmarkPanel = panel;

    function render(list) {
      panel.innerHTML = '';
      const header = document.createElement('div');
      header.style.cssText = 'padding:8px 12px;border-bottom:1px solid #eee;font-weight:bold;color:#333;display:flex;justify-content:space-between;align-items:center;';
      const label = document.createElement('span');
      label.textContent = '收藏';
      const closeX = document.createElement('span');
      closeX.textContent = '✕';
      closeX.style.cssText = 'cursor:pointer;color:#888;';
      closeX.addEventListener('click', closeBookmarkPanel);
      header.appendChild(label);
      header.appendChild(closeX);
      panel.appendChild(header);

      if (!list || !list.length) {
        const empty = document.createElement('div');
        empty.style.cssText = 'padding:16px 12px;color:#999;text-align:center;';
        empty.textContent = '暂无收藏';
        panel.appendChild(empty);
        return;
      }

      list.forEach((bm, idx) => {
        const row = document.createElement('div');
        row.style.cssText = 'padding:8px 12px;border-bottom:1px solid #f0f0f0;display:flex;justify-content:space-between;align-items:center;gap:8px;cursor:pointer;';
        row.addEventListener('mouseenter', () => { row.style.background = '#f5f6f7'; });
        row.addEventListener('mouseleave', () => { row.style.background = ''; });

        const titleEl = document.createElement('span');
        titleEl.textContent = bm.title || bm.url;
        titleEl.style.cssText = 'flex:1;overflow:hidden;white-space:nowrap;text-overflow:ellipsis;color:#333;';
        titleEl.title = bm.url;

        const delBtn = document.createElement('span');
        delBtn.textContent = '✕';
        delBtn.style.cssText = 'color:#aaa;cursor:pointer;padding:0 4px;';
        delBtn.addEventListener('click', (e) => {
          e.stopPropagation();
          shell.removeBookmark(idx).then(render).catch(() => {});
        });

        row.addEventListener('click', () => {
          shell.navigate(bm.url).catch(() => {});
          closeBookmarkPanel();
        });

        row.appendChild(titleEl);
        row.appendChild(delBtn);
        panel.appendChild(row);
      });
    }

    shell.getBookmarks().then(render).catch(() => render([]));
  }

  // 收藏按钮：左键收藏当前页；Shift+左键 或 当前页已收藏 时打开面板
  btnBookmark.addEventListener('click', (e) => {
    if (e.shiftKey) {
      toast('收藏列表将在后续版本加入', 2000);
      return;
    }
    const active = lastTabs.find(t => t.active);
    if (!active || !active.url || active.url === 'about:blank') {
      toast('当前页面无法收藏', 2000);
      return;
    }
    shell.getBookmarks().then((list) => {
      if (list.some(b => b.url === active.url)) {
        toast('该页已收藏', 1500);
        return;
      }
      shell.addBookmark({ title: active.title || active.url, url: active.url }).then(() => {
        toast('已收藏', 1500);
      }).catch(() => toast('收藏失败', 2000));
    }).catch(() => {});
  });

  document.addEventListener('click', (e) => {
    if (bookmarkPanel && !bookmarkPanel.contains(e.target) && e.target !== btnBookmark) {
      closeBookmarkPanel();
    }
  }, true);

  // 菜单按钮：设置面板后续接入
  btnMenu.addEventListener('click', () => {
    toast('设置面板将在后续批次接入', 2000);
  });
})();
