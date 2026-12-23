# 红心助手 RedProbe

Android 上的网易云音乐听歌助手。按最近一段时间的有效播放次数，帮你发现反复听的歌。开启自动收藏后，歌曲达到门槛时，助手会通过网易云音乐的媒体会话请求收藏。

**v0.8.7 · Android 11 及以上 · [MIT](LICENSE)**

默认规则为近 7 天内听满一首歌的 50% 计一次，累计 6 次达到收藏门槛。周期、次数和有效播放比例都能自定义。可将歌曲加入排除名单，也可从通知撤销符合条件的自动收藏。

**[下载红心助手 v0.8.7 安装包（APK，2.42 MiB）](https://raw.githubusercontent.com/arianlindall44-eng/RedProbe/dd2e5f053f522223d418147525ba6d2c3a3becf6/RedProbe-087.apk)** · [发布说明与校验值](https://github.com/arianlindall44-eng/RedProbe/releases/tag/v0.8.7)

## 开始使用

1. 下载上方 APK 并安装。升级前建议在「设置 → 本地数据」导出备份。若系统提示签名冲突，请先核对来源，保留已安装应用。
2. 在「权限与服务」授予通知使用权，播放歌曲，确认首页能识别当前曲目。
3. 按需修改「播放与收藏规则」。如需自动收藏，请允许收藏成功通知，再开启自动收藏。
4. 如需看进度，在系统无障碍设置中启用「红心助手 · 封面悬浮窗」，并打开应用内悬浮窗开关。在网易云黑胶唱片封面左上角可见「近7天  4/6」和进度条。歌词页和评论页不显示。

项目独立开发，与网易云音乐无隶属关系。网易云版本、播放器样式或系统后台策略可能影响识别和收藏。遇到问题可查看「设置 → 运行诊断」。

## 权限和数据

通知使用权允许系统向助手提供通知和媒体会话信息。无障碍服务可读取窗口结构，用于识别网易云唱片封面。关闭应用内开关可隐藏进度，撤销无障碍授权请前往系统设置。详见 [隐私说明](PRIVACY.md)。

## 从源码构建

使用 Linux x86_64、Bash、JDK 21、Python 3、curl、unzip 和 sha256sum。请先阅读并接受适用的 Android SDK 许可条款。工具脚本下载 Android 36、构建工具和 Kotlin 1.9.24，并校验 SHA-256。

```bash
cd src
bash prepare.sh
bash tests.sh
bash build.sh
```

产物为 build/redprobe-unsigned.apk。使用自有密钥签名后方可安装。开发时建议运行 bash trial.sh 生成独立包名的 build/trial-unsigned.apk，避免与正式版冲突。不要提交密钥或密码。

仓库附带已生成的 assets/index.html。修改 UI 时，在 src 目录执行以下命令重新生成并打包，需要 Node.js 和 npm。

```bash
(cd web && npm ci && npm run build)
bash build.sh
```

可选界面测试为 python3 check.py，需要 Python Playwright 和 /usr/bin/chromium。封面识别测试使用模拟控件 ID。

## 许可

本项目原创代码采用 [MIT](LICENSE)。第三方组件沿用各自许可，详见 [第三方声明](THIRD_PARTY.md)。
