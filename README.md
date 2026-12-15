# 日语小站 Hibi 1.0

面向中文母语初学者的离线安卓日语学习应用，涵盖旅行、职场和日常交流。课程、插图与音频随应用提供，无需账号或在线模型。

**[下载 Android 安装包](https://github.com/hn1044837367/hibi/releases/download/v1.0/Hibi-1.0.apk)** · [1.0 发布说明](https://github.com/hn1044837367/hibi/releases/tag/v1.0) · Android 8.0 及以上

建议从首页「今日计划」选择零基础，先学五个平假名，再练问候。也可以从「学习 → 实用小课」直接选场景。

- 32 节小课，24 组情景对话，支持慢速朗读、盲听和区间循环。
- 平片假名分开学习，支持笔顺、描红、看中文默写和听写。
- 3,140 张词卡，100 项语法练习，300 篇分级短文，配有点词、逐句听写和阅读理解依据。
- 本地保存学习进度，可从「我的 → 本地备份」导出。恢复会替换现有记录。

部分音频为合成语音，阅读分级与手写判分仅供练习参考。资源来源与许可见应用内「我的 → 关于与资源说明」、assets/credits.json 和 assets/voice.txt。

## 界面预览

| 首页 | 假名练习 | 情景对话 |
| --- | --- | --- |
| ![首页](docs/screenshots/start.png) | ![假名练习](docs/screenshots/card.png) | ![情景对话](docs/screenshots/voice.png) |
| **短文阅读** | **听力训练** | **复习** |
| ![短文阅读](docs/screenshots/study.png) | ![听力训练](docs/screenshots/listen.png) | ![复习](docs/screenshots/review.png) |

## 开发与构建

src 目录包含 Android WebView 容器与后台播放服务。assets 目录包含网页界面、课程和音频。AndroidManifest.xml 中的版本名为 1.0，内部构建号为 9。

Windows 需安装 JDK 17、Python 3.10+、Android SDK Platform 35 和 Build Tools 35.0.0，配置 JAVA_HOME、ANDROID_HOME 并确保 python 可用。项目根目录下运行

    .\build.ps1

生成 build/Hibi-debug.apk。调试包使用本机生成的调试密钥，无法覆盖安装正式签名包。请用独立模拟器测试。正式签名私钥不随源码分发。

电脑试用版可在项目根目录运行以下命令生成，再用浏览器打开 Hibi.html。

    python desktop.py

