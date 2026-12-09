# 便携浏览器

一个个人自用的双端浏览器：Windows 端基于 Electron，安卓端基于原生 WebView。两端共用一套 HTML/CSS/JS 界面与朗读逻辑。

## 已实现功能

### Windows 端

- 多标签浏览（新建、切换、关闭、`target=\"_blank\"` 自动转为新标签）
- 地址栏右侧标签数按钮（>99 显示 `99+`），点击弹出标签列表；标签面板支持切换、关闭、新建
- 菜单按钮 `≡`：历史（最近关闭的标签、历史记录）、TTS 设置
- 最近关闭的标签页：最多 30 条，30 天自动过期，按关闭时间倒序展示，可单独恢复
- 历史记录：无上限，按日期分组，可单条删除、按日期批量删除（今天以前 / 7 天前 / 全部），显示占用空间
- 地址栏导航、后退、前进、刷新、加载进度条
- 收藏（单击收藏当前页，`Shift+单击` 打开收藏面板）
- 下载（静默存到程序目录 `Downloads/`，blob/data 下载拦截并提示）
- TTS 朗读：按段落切分、超长段落按标点二次切分、黄色高亮、自动滚动到视口约 35% 位置、双击从点击处起读、返回朗读位置按钮、语音/语速/段落字数/滚动偏移可调并持久化
- 便携化：`AppData`、`Downloads`、`Temp`、`CrashDumps` 全部落在程序所在目录
- 标签持久化：退出时保存标签列表和激活位置，启动时恢复但只加载当前标签，其余按需加载
- 便携化：`AppData`（含 `bookmarks.json`、`settings.json`、`history.json`、`tabs.json`）、`Downloads`、`Temp`、`CrashDumps` 全部落在程序所在目录
- 键盘快捷键：`Ctrl+T` 新建、`Ctrl+W` 关闭、`Ctrl+Shift+T` 恢复、`Ctrl+1~9` 跳转、`Ctrl+Tab` 切换、`Ctrl+L` 聚焦地址栏、`Ctrl+R`/`F5` 刷新、`Alt+←/→` 后退/前进
- 打包：GitHub Actions 产出便携版 exe

### 安卓端

- 单 WebView 浏览，顶部地址栏 + 底部 dock 布局
- 地址栏导航、后退、前进、刷新
- 收藏（`SharedPreferences` 持久化）
- 下载（系统 `DownloadManager` 接管，文件进系统下载目录；blob/data 下载拦截并提示）
- TTS 朗读：复用 Windows 端的段落切分与高亮逻辑，通过系统 `TextToSpeech` 朗读，支持引擎枚举与切换
- 浮窗：最小化后显示为可拖动小球，松手自动吸附左右边缘，单击回到浏览器
- 打包：GitHub Actions 产出 APK，推 tag 时用自有 keystore 签名

## 已知限制

- 安卓浮窗目前只有小球形态，浮窗内的完整浏览器界面尚未实现
- blob/data 协议的下载两端均不支持，会提示用户
- 安卓端 TTS 的暂停是「停止并保留当前位置」，系统 TTS 不支持句内暂停
- 安卓端多标签基于多 WebView 实例，标签多时内存占用上升（后续会升级为「活跃标签全 WebView + 后台 saveState」）
- 安卓浮窗卡片与主界面 WebView 数据不共享（登录态、Cookie、播放进度各自独立）
- 安卓端设置面板在极窄屏下可能拥挤
- 安卓端设置面板部分选项在极窄屏下可能拥挤

## 构建方式

推送到 `main` 分支自动构建 debug 包，推 `v*` 标签自动构建签名 release 包。产物在 GitHub Actions 的 Artifacts 里，推 tag 时同时挂到 Release 页面。

- Windows：`build-win-portable.yml`
- 安卓：`build-android-apk.yml`

签名所需的 4 个 Secrets：`KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`。

## 版本记录

- `0.1.0` 初版框架：Windows 端多标签与便携目录，安卓端 WebView 骨架
- `0.2.0` 两端功能完整：TTS 朗读、收藏、下载、安卓浮窗小球
- `0.3.0` 双端多标签、标签面板、菜单重做、关闭历史、历史记录、标签持久化、数据结构统一

详细变更见 `CHANGELOG.md`。
