<div align="center">

# 柠檬音乐（SPICa Music）

**把本地音乐与多个云端音乐库整合到同一个 Android 播放器**

[![Release](https://img.shields.io/github/v/release/GGBond-xxg/SPICaMusic_Android)](https://github.com/GGBond-xxg/SPICaMusic_Android/releases)
[![Android](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

[下载最新版](https://github.com/GGBond-xxg/SPICaMusic_Android/releases) ·
[提交问题](https://github.com/GGBond-xxg/SPICaMusic_Android/issues) ·
[源项目](https://github.com/yangSpica27/SPICaMusic_Android)

</div>

## 项目说明

本仓库基于
[yangSpica27/SPICaMusic_Android](https://github.com/yangSpica27/SPICaMusic_Android)
继续开发，但功能、界面和交互已经有较大变化，不再是源项目的原样镜像。因此 README
不再展示已经不能代表当前版本的旧界面截图，以下内容以当前代码和 Release 为准。

当前版本在保留本地音乐扫描、播放、歌词、均衡器和频谱等基础能力的同时，加入了完整的
云端音乐入口。Telegram、Emby、Jellyfin、Subsonic、网易云音乐、QQ 音乐和 Bilibili 中的音频可以
与本地歌曲一起出现在“全部歌曲”页面，并按来源筛选和播放。

项目的创意、方向与需求由维护者提出，当前版本的新增开发与迭代主要由 **GPT（ChatGPT / Codex）** 协助完成。感谢原作者与开源社区提供的基础，也感谢每一位反馈问题、参与测试和支持项目的朋友。AI 生成或修改的代码仍需经过审查、编译、测试和实机验证。

[安装下载](#安装) · [主要功能](#主要功能) · [源码构建](#从源码构建) · [赞助支持](#赞助支持) · [参与贡献](#参与贡献)

## v1.9.2 平板播放页背景与模糊/流体修复

- 平板播放器（侧栏与全屏）接入动态播放页背景，支持顶部流光、液态极光、流体效果、动态流体封面、模糊封面与关闭。
- 平板全屏切换改为“一镜到底”形变：容器从侧栏卡片或底部迷你条展开到全屏，封面作为共享元素从右侧滑向全屏封面位，收起时原路返回；全屏歌词编辑按钮改为右下角悬浮按钮。
- 顶部悬浮歌词支持直接拖动定位，设置页保留文字对齐、字体颜色、宽度、字号、透明度，移除位置滑块，范围适配平板并持久化。
- 修复模糊封面背景不显示；修复流体效果在亮色主题下几乎不可见。
- 修复选择模糊封面或关闭背景时“动态波形”进度条停止动画，FFT 采样改为同时服务于进度条样式。
- 竖屏紧凑布局主内容增加系统导航栏避让，迷你播放条不再与系统导航键重叠。
- 版本码 3060030，沿用原签名，可覆盖安装保留数据。

## v1.9.1 升级弹窗与平板崩溃页优化

- 手机版升级弹窗统一使用简短的“关闭 / 取消 / 下载”按钮，并排显示，避免英文下载状态和取消按钮换行堆叠。
- 下载进度继续显示在弹窗正文，关闭后仍可后台下载，取消会停止下载；完成后按钮显示“安装”。平板升级弹窗保持原有布局。
- 平板崩溃页面使用原生密度和受限内容宽度，横屏双栏、窄屏上下排列；操作按钮和可滚动日志分开显示。
- 版本码 3060029，沿用原签名，可覆盖安装保留数据。

## v1.9.0 平板布局与酷狗资料修复

- 新增平板双栏布局、侧边导航和全屏播放器；搜索、设置、歌单等在左侧切换，右侧持续展示播放器，保留手机主界面及播放器布局。
- 平板播放器支持标题式页签、左右滑动、逐字歌词预览、波形进度与自适应播放控制区；统一适配音效、定时器等弹窗。
- 修复平板系统导航栏背景、按钮可见性和顶部状态栏重叠，优化页面切换与返回行为。
- 修复酷狗歌曲名称、歌手、专辑及封面信息解析；歌单详情与速览按歌单封面、首曲封面、默认图标回退，并保留首曲封面缓存。
- 保留曲库排序偏好，修复速览来源文字裁切。具体上游筛选与验证见 [上游同步说明](UPSTREAM_SYNC.md)。
- 版本码 3060028，Android 10 及以上、arm64，沿用原签名，可覆盖安装保留数据。

## v1.8.6 小米媒体通知图标修复

- 修复 1.8.5 在小米媒体卡片中将彩色应用图标变成白色前景的问题：小米、Redmi、POCO 的媒体通知恢复使用彩色桌面图标。
- vivo 等设备继续使用透明底四音柱通知图标，避免实心方块；桌面图标、M3 单色图标和应用内更新功能保持原样。
- 版本码 3060027，沿用原签名，可覆盖安装保留数据。

## v1.8.5 通知图标与应用内更新

- 修复通知栏、锁屏媒体卡片左上角显示实心方块的问题，改为透明底四音柱图标，颜色跟随系统。
- 关于页面的更新弹窗直接在应用内下载，显示进度和下载大小，完成校验后“更新”按钮变为“安装”。关闭弹窗仍可继续下载，再次检查更新可恢复进度；支持取消和失败重试。
- 按当前普通版或内置 API 版选择对应安装包，校验大小、SHA-256（发布提供时）、包名、版本及签名；首次安装会引导开启系统安装授权。
- 版本码 3060026，沿用原签名，可覆盖安装保留数据。

## v1.8.4 四色图标与听歌统计

- 更换白底四色音柱图标，前景保留充足留白；M3 使用相同轮廓，玻璃图标作为备用资源保留。
- 资料库统计卡支持进入听歌统计，查看本地歌曲的周/月/年趋势、歌曲排行和音质分布。
- 升级时保留原歌曲、歌单与播放历史，补充每日统计和播放时的源音质快照。
- 修复大曲库查询、收藏、忽略、删除与专辑替换时的 SQLite 参数超限问题。
- 对照 SPICa 与 XiangsuPlayerHQ 筛选适配，具体来源及未移植项目见 [上游同步说明](UPSTREAM_SYNC.md)。版本码 3060025，沿用原签名，可覆盖安装。

## v1.8.0 兼容更新

本轮对照 SPICa 原项目（2026-11-07）及像素播放器（2026-11-12）筛选更新，完整记录见 [上游同步说明](UPSTREAM_SYNC.md)。

- 新增辉光粒子进度条：在设置或播放页的进度条样式中选择，支持播放页和歌词页。
- 歌词搜索同时匹配歌名与歌手，歌词源列表显示封面。
- 歌单右上角菜单新增本地 M3U/M3U8 导入及 M3U8 导出；导入前先扫描本机音频，云端歌曲继续使用现有备份。
- 修复 EQ 提升后的硬削波、滚动与入场动画冲突、队列替换后播放模式恢复，以及通知协程的生命周期清理。
- 保留云端曲库、Glass/普通主题、冷启动播放控制和状态栏歌词；本轮没有更换数据库、路由框架或整套音频引擎。

## 相比源项目修改了什么

| 方向 | 本仓库的主要改动 |
| --- | --- |
| 统一音乐库 | 将本地歌曲和云端歌曲合并到“全部歌曲”，支持全部、本地、Telegram、Emby、Jellyfin、Subsonic、网易云音乐、QQ 音乐来源筛选 |
| Telegram | 集成 TDLib 登录状态机，支持 API 配置、手机号、验证码、两步验证密码、频道选择、分页歌曲列表、封面和音频串流 |
| 媒体服务器 | 支持 Emby 与 Jellyfin 账号连接、媒体库读取、封面加载和远程播放 |
| Subsonic | 支持 Navidrome 等 Subsonic 兼容服务器的认证、曲库、搜索、封面和串流 |
| 在线音乐 | 增加网易云音乐与 QQ 音乐的网页登录、账号曲库和播放入口 |
| 主题交互 | 封面动态取色；点击歌曲、上一首或下一首时，从触点执行窗口级圆形揭示主题动画 |
| 明暗模式 | 设置页使用“跟随系统 / 浅色 / 深色”行内选项；浅色与深色切换使用对应的圆形收缩或展开效果 |
| 封面体验 | 补充远程封面回退地址、稳定保留上一张封面并交叉淡入，减少切歌时闪烁和占位图跳变 |
| 返回交互 | 适配 Android 预测性返回，修复部分云端页面连续返回时的导航卡死问题 |
| 大列表性能 | Telegram 和统一曲库使用 Paging、稳定键和受控缓存，降低大曲库滚动与封面加载压力 |
| 播放稳定性 | 改善远程歌曲队列、上一首/下一首继续播放、主题取色和冷启动主题首帧 |
| 发布安全 | 提供不含 Telegram API 与内置加密 API 两种 APK；本地凭据使用 Android Keystore 保存 |

## 云端来源

| 来源 | 接入方式 | 当前能力 |
| --- | --- | --- |
| Telegram | TDLib 用户账号登录 | 选择频道、分页读取音频、封面、播放与统一曲库 |
| Emby | 服务器地址、用户名和密码 | 登录、曲库、搜索、封面和串流 |
| Jellyfin | 服务器地址、用户名和密码 | 登录、曲库、搜索、封面和串流 |
| Subsonic | 服务器地址、用户名和密码 | 兼容 Navidrome 等服务，支持曲库、搜索、封面和串流 |
| 网易云音乐 | 应用内网页登录 | 读取账号曲库、搜索和播放 |
| QQ 音乐 | 应用内网页登录 | 读取账号曲库、搜索和播放 |
| Bilibili | 访客浏览或应用内网页登录 | 音乐榜、关键词搜索、BV 链接与分 P 音频、登录后读取收藏夹 |
| 酷狗音乐 / 概念版 | 手机验证码或官方客户端扫码确认 | 云端歌单、我喜欢、搜索、播放与统一曲库来源筛选 |

酷狗入口位于「资料库 → 云端音乐库 → 酷狗音乐 / 概念版」。同机登录可保存二维码，
再使用酷狗扫一扫的相册识别；确认后回到本应用。二维码过期可刷新，登录凭据由
Android Keystore 加密保存在本机。播放使用账号实际可访问的标准音质，服务方返回的
试听会保留试听标记。也可使用中国大陆手机号获取短信验证码登录，同一手机号关联多个账号时可选择账号。

登录酷狗后，账号页提供每日自动签到开关（默认开启），按北京时间、按账号每天自动尝试一次；
领取畅听 VIP 与升级概念版会员两步都成功后才显示完成，失败可手动重试。后台由 Android
调度，强制停止或系统限制后台运行时会延后，重新打开应用也会检查。听歌奖励需在本应用
连续播放一首酷狗歌曲满 60 秒后手动领取。广告奖励入口打开官方概念版，用户需登录同一账号
并实际完成广告任务；本应用不发送模拟广告观看报告。

在线服务的接口、地区限制和账号策略可能随服务方变化。请仅使用自己有权访问的账号、
频道、服务器和媒体内容。

## v1.7.2 更新

- 新增酷狗音乐 / 概念版扫码、短信验证码登录、云端曲库和会员奖励入口；验证码登录支持关联账号选择。
- 登录酷狗账号后每日自动签到一次；听歌奖励手动领取，广告奖励由用户在官方概念版观看并领取。
- 播放页、歌词与队列弹窗、迷你播放器按钮统一提供点击震动；设置 → 播放界面可开关，默认开启，强度支持轻、中、强并可试震。
- 修复首页和本地歌单滚动期间封面延迟显示：共享图片缓存、提前加载，移出屏幕不再取消正在解码的封面。
- versionCode 3060007，沿用原签名，提供普通版与内置 Telegram API 版，可覆盖安装保留数据。

## v1.7.1 更新

- 上一首、下一首新增轻脆触觉反馈；播放与暂停使用不同的短促反馈，与按钮动画同时触发。
- 覆盖完整播放页、歌词页和底部迷你播放条，仅手动点击触发。
- 遵循手机系统触觉反馈开关，需开启系统触觉反馈才能感受到震动。
- Android versionCode 提升至 3060006，沿用原签名，可覆盖安装保留数据。

## v1.7.0 更新

- 新增 Bilibili 云端音频：在「资料库 → 云端音乐库 → Bilibili」进入，可先以访客浏览公开音乐榜。
- 搜索框支持关键词、BV 号或包含 BV 号的完整视频链接；多 P 视频按分 P 列出。暂不解析 b23.tv 短链。
- 登录 Bilibili 后可读取自己的收藏夹；播放与添加到本地歌单沿用统一播放器。收藏夹仅浏览，不会修改云端内容。
- 本地与在线歌单点歌后保持在列表，高亮当前歌曲；统一歌单样式并修复滚动时封面延迟出现。
- 合入上游适用改进：打开筛选前收起键盘、播放页长歌名滚动显示。
- Android versionCode 提升至 3060005，使用原签名，可直接覆盖安装旧版并保留数据。

## Telegram API 配置

Telegram 用户账号登录依赖 TDLib，因此应用必须提供 Telegram `API ID` 和 `API Hash`。
可在 [my.telegram.org](https://my.telegram.org) 创建凭据。

复制示例文件：

```text
config/telegram-api.properties.example
```

保存为：

```text
config/telegram-api.properties
```

然后在本地填写：

```properties
TELEGRAM_API_ID=123456
TELEGRAM_API_HASH=your_api_hash
```

`config/telegram-api.properties` 已被 Git 忽略，不应提交到公开仓库。

项目提供两种正式构建：

| Gradle 任务 | 输出 | Telegram API |
| --- | --- | --- |
| `:app:assembleRelease` | `SPICaMusic-版本号-no-telegram-api.apk` | 不内置，用户首次使用时在应用中填写 |
| `:app:assembleWithApi` | `SPICaMusic-版本号-with-telegram-api.apk` | 构建时读取本地配置并写入绑定签名证书的 AES-GCM 密文 |

应用内填写的 API 凭据和云端账号令牌使用 Android Keystore 加密后保存在设备本地。
内置加密可以避免 APK 中直接出现 API 明文，但客户端中的凭据无法成为绝对不可提取的
秘密；公开分发前请自行评估风险。

## 主要功能

- 本地 MediaStore 与指定文件夹音乐扫描。
- 本地及云端歌曲统一浏览和来源筛选。
- 歌曲、专辑、艺术家、收藏、歌单、最近播放与常听统计。
- 后台播放、MediaSession、媒体通知和播放队列。
- 在线歌词搜索、同步歌词和歌词页。
- 通知显示可选关闭、免模块状态栏歌词、Android 16+ 实时动态通知和词幕（Lyricon）。支持原生接口的魅族使用 Flyme 歌词，其他设备使用可调位置、宽度、字号和透明度的顶部悬浮歌词；具体权限、兼容性和验证范围见 [状态栏歌词说明](STATUS_LYRICS.md)。
- EQ 均衡器、音效、FFT 频谱及多种进度条样式。
- FLAC、ALAC、Opus、Vorbis、MP3、AAC、WAV、AC3、EAC3、DTS、MLP、
  TrueHD 等格式支持。
- 封面动态取色、流体背景、浅色/深色模式和圆形揭示转场。
- Android 预测性返回与边到边界面。
- 关于我们、版本检查、开源许可与自愿赞助入口。
- 设置与本机歌单的 JSON 备份/恢复。
- 云端歌曲主动下载、离线播放、容量上限与下载清理。

## 备份与离线使用

在 **设置 → 备份与恢复** 中导出或导入 JSON 文件。备份包含可迁移设置、本地歌单及其中的云端歌曲引用，网易云/QQ 本机创建的歌单会恢复为统一歌单。不包含音频文件、账号密码、令牌或自定义字体文件。

换设备时先扫描本地音乐、重新连接云端账号，再导入备份。恢复会保留现有歌单并新增备份歌单，按文件路径和歌曲信息匹配本地歌曲；未找到或存在歧义的歌曲会跳过并显示数量。同一份备份不会重复创建歌单。云端账号优先按原 ID 匹配，否则尝试匹配同来源、同名称的唯一账号。

在云端歌曲菜单选择 **下载供离线播放**，或进入 **设置 → 离线下载管理** 下载当前云端歌曲。下载在前台服务中执行，完整文件独立于播放时缓存；管理页提供离线播放、容量上限、单曲删除和全部清理。下载达到空间上限时停止，不会自动删除已下载歌曲。失败或取消的临时文件不会作为离线歌曲使用，中断后可重新发起下载。

已有离线文件时会优先本地播放；切换在线音质不会替换已有文件，需要删除后重新下载。离线管理页可在没有云端曲库连接时打开已完成的下载。下载仅适用于当前账号可访问的完整音频串流，不支持 DRM 或 HLS 分段媒体。

## 技术与模块

主要技术栈：

- Kotlin、Jetpack Compose、Material 3
- AndroidX Media3、ExoPlayer、MediaSession
- Koin、Room、DataStore、Paging 3
- OkHttp、Retrofit、Moshi
- TDLib
- Landscapist / Coil
- Amplituda、TarsosDSP

模块职责：

| 模块 | 职责 |
| --- | --- |
| `app` | Compose UI、云端来源、ViewModel、PlaybackService、运行时装配 |
| `common` | 跨模块共享实体和模型 |
| `core-preferences` | DataStore 偏好设置及首帧渲染缓存 |
| `feature-library-data` | Room、DAO、MediaStore 扫描和音乐库仓库 |
| `feature-library-domain` | Song、Album、Playlist、PlayHistory、MusicScan 用例 |
| `feature-player-data` | MediaBrowser 客户端桥接和播放器实现 |
| `feature-player-domain` | 播放控制领域接口 |
| `feature-lyrics-data` | 歌词数据源实现 |
| `feature-lyrics-domain` | 歌词查询领域接口 |
| `feature-settings-domain` | 设置领域接口 |
| `navkit` | 场景导航和返回栈 |

## 安装

从 [GitHub Releases](https://github.com/GGBond-xxg/SPICaMusic_Android/releases)
下载最新版 APK：

- `no-telegram-api`：公开版本，不包含 Telegram API。
- `with-telegram-api`：维护者构建的内置 API 版本。

当前 APK 面向 `arm64-v8a`，最低支持 Android 10（API 29）。

## 从源码构建

环境要求：

- JDK 21
- Android SDK / compileSdk 37
- Android Studio 或命令行 Gradle 环境

Windows：

```powershell
git clone https://github.com/GGBond-xxg/SPICaMusic_Android.git
cd SPICaMusic_Android
.\gradlew.bat :app:assembleDebug
```

macOS / Linux：

```bash
git clone https://github.com/GGBond-xxg/SPICaMusic_Android.git
cd SPICaMusic_Android
./gradlew :app:assembleDebug
```

常用任务：

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleRelease
.\gradlew.bat :app:assembleWithApi
.\gradlew.bat :app:ktlintCheck
```

## 项目来源与许可证

- 当前项目主页：
  [GGBond-xxg/SPICaMusic_Android](https://github.com/GGBond-xxg/SPICaMusic_Android)
- 源项目：
  [yangSpica27/SPICaMusic_Android](https://github.com/yangSpica27/SPICaMusic_Android)
- 云端串流产品与交互参考：
  [r3n011/XiangsuPlayerHQ](https://github.com/r3n011/XiangsuPlayerHQ)
本仓库继续遵循 [MIT License](LICENSE)。第三方依赖、参考项目及适配实现的许可说明见
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) 和应用内“开源许可”页面。

XiangsuPlayerHQ 仅作为产品和交互参考，其源码与二进制未复制或打包到本项目。

## 赞助支持

如果柠檬音乐让你的日常听歌更愉快，欢迎通过自愿赞助支持项目持续开发。
项目保持免费、开源，赞助不会解锁额外功能；提交反馈、参与测试和贡献代码同样是支持。

应用内入口：**设置 → 关于我们 → 更多 → 赞助支持**，支持查看、复制完整地址和显示二维码。二维码在设备本地生成，内容为对应的完整地址。

| 网络 / 资产 | 赞助地址 |
| --- | --- |
| Solana · SOL | `GseMb4yCgfhyMvkA7jP6QhMe4e5nMPnxgJqqrA8Aq7eJ` |
| Ethereum · ETH / ERC20 | `0xcB2f6fc5eF905e89cDeE7F2eB59faD9A93043324` |
| TON | `UQATTF8wVv_Q8x42OYyDOUcM1Ti0HA-VdZ0b5zUd78_lEYqj` |
| TRON · TRX / TRC20 | `TXDFyQKRSLt6dmbs3tcJbEJbcHsokbgKSn` |
| Sui · SUI | `0xd61db83d28fc0da34e55b9488d3927fc5b6515cc96c6109c0f8ed451980af4bb` |
| Bitcoin · BTC | `1BhMBUVLySJg3qNgFNxYPFMGbcd4KFxkrK` |
| Dogecoin · DOGE | `DEJ6MMqAjX55YfXXtFQVeYrCbadntYwZCs` |

请使用对应网络，并在转账前核对完整地址。ERC20 使用 Ethereum 网络，TRC20 使用 TRON 网络。
感谢你的支持！

## 参与贡献

欢迎提交 Issue 或 Pull Request。反馈问题时请附上应用版本、Android 版本、设备型号、歌曲来源、复现步骤与预期表现；如附日志，请先移除账号与凭据。

提交前建议至少执行：

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

若改动云端来源，请避免在日志、测试数据、截图、提交记录或 PR 描述中包含真实账号、
Token、Cookie、Telegram API ID/API Hash。
