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
  const winMin = document.getElementById('win-min');
  const winMax = document.getElementById('win-max');
  const winClose = document.getElementById('win-close');

  // ── 窗口控制 ──
  winMin.addEventListener('click', () => shell.minimize());
  winMax.addEventListener('click', () => shell.toggleMaximize());
  winClose.addEventListener('click', () => shell.close());

  // ── 标签渲染 ──
  function renderTabs(list) {
    tabsEl.innerHTML = '';
    if (!list || list.length === 0) {
      addrInput.value = '';
      return;
    }

    const active = list.find(t => t.active);
    if (active && document.activeElement !== addrInput) {
      addrInput.value = active.url && active.url !== 'about:blank' ? active.url : '';
    }

    list.forEach(t => {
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
  // 判断逻辑：带协议 → 原样；像域名（含点无空格）→ 补 https；其余当搜索词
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

  // 后退/前进/刷新暂未接（main.js 尚未暴露对应接口），保持置灰，避免点了没反应
  navBack.disabled = true;
  navForward.disabled = true;
  navReload.disabled = true;
  navReload.title = '刷新（下一批接入）';
})();
