# 浙江选考算法专题练习册

> 本项目为个人整理的非官方练习册，已在 GitHub 公开以便查阅、做题与反馈。原仓库贡献者对原解析、题图和真题转载范围的进一步确认尚未收到；公开只表示项目所有者的意愿，不等于已获得第三方材料的转载授权。如权利人提出异议，将按 [NOTICE.md](NOTICE.md) 缩小或移除相应内容。

面向浙江信息技术选考的单文件静态练习册。覆盖 2023 年 1 月至 2026 年 6 月的 8 次非学考考试，每次第 10、11、12、15 题，共 32 题、17 个交叉专题。

原生 Android 2.6 预览版请见[安卓工程](#安卓工程)。下方 v1.1 的下载链接仍指向旧版。

## 网页版使用

下载本仓库（Code → Download ZIP），解压后双击 `index.html`。无需安装 Node.js 即可阅读和做题。

- 首页按考次和题号列出全部 32 题。点击考次筛选整卷，点击题格直接做题。✓ 表示已掌握，☆ 表示待复习。可按年份、专题或待复习状态练习。
- 选择题核对答案，非选择题记录草稿；答案、仓库原解析与新增教学解析分别展示。
- 全部 32 题附逐步执行示例；题图内嵌，可离线使用，可打印筛选后的题目。
- 可选的自备 API 助教：OpenRouter、DeepSeek 预设及自定义兼容接口。密钥和对话不写入本地存储；刷新即清空。
- 做题记录、复习标记和草稿保存在当前浏览器。不同设备和不同网页来源之间不会自动同步。

AI 需要联网并使用自己的密钥，受服务商计费、额度与跨域策略约束。配置方法见 [AI使用说明.md](AI使用说明.md)。切换供应商会清除旧密钥，任何密钥都不应提交到 Git 仓库。

## 已发布的安卓 APK（旧版）

不想解压文件夹、希望在手机上直接做题，可以安装打包好的 APK：

[**下载 zhejiang-algorithm-workbook-1.1.apk**](https://github.com/jcw690290/zhejiang-algorithm-workbook/releases/download/v1.1/zhejiang-algorithm-workbook-1.1.apk)

- 版本 1.1，约 1.31 MB，Android 5.0（API 21）及以上；可直接覆盖安装 1.0，做题记录、复习标记和草稿都会保留。
- 内置 v1.1 发布时的页面，尚无新版选题表和新增的 15 份演示：32 道题、10 张题干配图和两层解析全部打包在应用内，**不联网也能做题**。
- 首次安装需允许「安装未知来源应用」；浏览器提示「此类文件可能有害」属于未上架应用商店的常规提示。
- 校验：SHA-256 `1bd909db9b82b8821d8c12873cf7b849bf7159f2df6f9a5b5fcf5f6531524b46`，MD5 `9270b7beafc38150a3d5ab4ebffa0f8f`，APK Signature Scheme v1/v2/v3 均已签名（与 1.0 使用同一证书）。
- 应用内页面由 `https://appassets.local/` 这个虚拟源提供资产，所以内置 AI 助教发请求时 Origin 不是 `null`，与网页版行为一致；仍受服务商跨域策略约束。

发布页见 [Releases](https://github.com/jcw690290/zhejiang-algorithm-workbook/releases)：最新为 [v1.1](https://github.com/jcw690290/zhejiang-algorithm-workbook/releases/tag/v1.1)，旧版 [v1.0](https://github.com/jcw690290/zhejiang-algorithm-workbook/releases/tag/v1.0) 仍可下载。

## 开发与构建

需要 Node.js 22.12 或更高版本。

```sh
npm install
npm run build
```

生成根目录的 `index.html`，它包含全部题目数据、图片、样式和脚本。

| 文件 | 用途 |
| --- | --- |
| `template.html` | 主页、题目阅读、筛选、作答与打印界面 |
| `ai-panel.html`、`ai.js` | 可选 AI 配置及对话 |
| `data.json` | 32 题的题干、来源、分类、答案、两类解析和内嵌图片；构建的内容来源 |
| `traces.json` | 逐步执行演示数据 |
| `notes.md` | 本次新增教学解析的编辑底稿；修改后需同步到 `data.json` 才会参与构建 |
| `build.mjs` | 将 Markdown 和各组件打包成单文件 |
| `verify_algorithms.py` | 算法核对，重建演示数据与核对报告 |
| `test-ai.mjs`、`test-home.mjs` | 浏览器功能测试，API 采用模拟响应 |

## 验证

```sh
npx playwright install chromium
npm test
python verify_algorithms.py
```

浏览器测试共 29 项检查，包含主页导航、年份筛选、供应商预设、请求参数、会话隔离、取消与超时、密钥不落盘、移动布局等。算法脚本包含 38 项核对（含演示覆盖检查）。浏览器测试没有真实调用收费模型，不能证明服务商实时可用或一定支持浏览器跨域。

如果希望测试本机已安装的 Edge，可设置环境变量 `TEST_BROWSER_CHANNEL=msedge`。测试截图写入忽略提交的 `artifacts/`。

## 来源、许可与校勘

题目和仓库原解析来自 [sjxun/zhejiang-it-algorithm-exam](https://gitee.com/sjxun/zhejiang-it-algorithm-exam)，采用版本 `0f866ebfad0f4b2c4c9c7519a19c7c1bb4f65f09`。本项目不是官方试题发布平台，也不代表原作者对新增解析或 AI 回答的认可。

本项目自有软件代码按 [MIT](LICENSE) 提供。上游材料保留原有许可，见 [Mulan PSL v2 全文](LICENSE-MulanPSL-2.0) 和[来源与权利范围说明](NOTICE.md)；题干、截图、配图、引用解析等第三方材料保留原权利，不能仅凭本项目的软件许可证推定其另行授权。

专题参考用户提供的对应表，并补齐 6 道未映射题目；两处题干不符的表格分类已修正。仓库原文与新增教学说明分开展示，发现的笔误和边界问题在页面中注明。


## 安卓工程

[android/](android/) 为 2.6 原生预览版，使用 Java 和 Android Views。APK 内包含题库、演示和题图，运行时无需 WebView 或 JavaScript。网页仍单独提供。

- 底栏分为「学习」「知识」「题库」「复习」「助教」。学习页可继续上次练习，点统计数字可查看相应题目。题库可按专题或年份浏览，右上角搜索可按关键词、考次和状态选题。复习优先展示错题与标记题，清单为空时可练习未掌握题，全部掌握后可重练整套。
- 「知识」首章为[链表](lessons/linked-list.md)，从读卡片到任务工期共 11 节。点「做实验」可播放、暂停、单步推演或手动修改入口和后继。自由改线时遇环会提示并停止。回到演示会恢复该步原始数据。随堂练习答对记录和上次阅读的小节保存在本机，与真题状态分开。
- 8 道链表真题的「学链表」按钮可打开相关讲解。课程末尾的真题入口可直接做题，在知识页进入真题后返回会重新打开该节。
- 做题时可用底栏或在正文快速左右滑动切题。代码和表格可独立横向滚动。点代码行可带入助教提问，需确认发送。第 15 题可在代码空位填写，自动保存至本机，另保留整题草稿。复制代码只复制题目原文。综合题仍需对照参考答案自行核对。
- 题目下方可以标记复习或掌握，展开答案、演示和两层解析。逐步执行时会标出与上一步不同的值。未联网也可做题。
- AI 助教可使用 OpenRouter、DeepSeek 或自定义 HTTPS 兼容接口。Android 6 及以上通过 Android Keystore 和 AES-GCM 加密保存接口、模型及密钥，Android 5 仅在内存中使用。助教默认使用流式回复。发送后立即显示问题和等待气泡，可在生成过程中停止。题干图片默认不发送，可在提问或生成同类练习时选择附图。详见 [AI 使用说明](AI使用说明.md)。需要打印或下载原始 Markdown 时请使用网页版。
- 原生版的进度和草稿使用 Android 本地偏好存储，不会自动导入旧版 WebView 或其他浏览器中的记录。建议保留旧应用。

在 Linux 或 macOS 安装 Node.js 22.12+、JDK 17、Python 3、Android SDK Platform 34 和 Build Tools 34.0.0。配置 ANDROID_HOME 后，在仓库根目录执行以下命令。

```sh
npm install
python3 verify_algorithms.py
python3 android/build.py --preview
python3 android/verify.py
```

首次构建会从 Maven Central 下载 commonmark-java 0.21.0 及表格、删除线扩展，校验 SHA-256 后缓存到 `android/build-libs/`。APK 包含这三个库的许可文本。助教回复与仿题在本机解析，使用原生控件显示。

构建后可运行 Markdown 解析测试。

```sh
javac --release 8 -encoding UTF-8 -cp 'android/build-libs/*' -d android/build/classes android/src/Markdown.java android/test/MarkdownTest.java
java -cp 'android/build/classes:android/build-libs/*' com.jcw690290.zjalgorithm.MarkdownTest
```

运行流式解析测试时，将环境变量 ANDROID_JSON_JAR 指向 JVM 可用的 org.json 实现（例如 android-json），无需 API 密钥。

```sh
javac --release 8 -encoding UTF-8 -cp "$ANDROID_JSON_JAR" -d android/build/classes android/src/ChatStream.java android/test/ChatStreamTest.java
java -cp "android/build/classes:$ANDROID_JSON_JAR" com.jcw690290.zjalgorithm.ChatStreamTest
```

链表课程的讲解、练习和真题关联取自 `lessons/linked-list.md`，推演数据由 `android/lessons.py` 提供。下面的测试覆盖四张卡片的全部入口和后继组合，并检查每节推演的最终访问顺序。

```sh
CP="android/build/classes:android/build-libs/*:$ANDROID_JSON_JAR"
javac --release 8 -encoding UTF-8 -cp "$CP" -d android/build/classes android/test/ChainPathTest.java
java -cp "$CP" com.jcw690290.zjalgorithm.ChainPathTest android/build/assets
```

脚本将 Markdown 转为原生内容块，生成签名预览包 `android/build/preview.apk`。包名为 `com.jcw690290.zjalgorithm.nativepreview`，可与 v1.1 及 1.2 系列预览版共存。本机预览密钥仅供测试。验证脚本检查安装包内容与题库是否一致，不代替真机交互测试。

执行 `python3 android/build.py` 生成原包名的 `android/build/unsigned.apk`（versionCode 11）。正式发布需使用原发布密钥签名并验证，且应先处理旧版学习记录的迁移。请勿提交密钥。
