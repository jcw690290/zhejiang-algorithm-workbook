# 浙江选考算法专题练习册

> 本项目为个人整理的非官方练习册，已在 GitHub 公开以便查阅、做题与反馈。原仓库贡献者对原解析、题图和真题转载范围的进一步确认尚未收到；公开只表示项目所有者的意愿，不等于已获得第三方材料的转载授权。如权利人提出异议，将按 [NOTICE.md](NOTICE.md) 缩小或移除相应内容。

面向浙江信息技术选考的单文件静态练习册。覆盖 2023 年 1 月至 2026 年 6 月的 8 次非学考考试，每次第 10、11、12、15 题，共 32 题、17 个交叉专题。

原生 Android 2.14 预览版请见[安卓工程](#安卓工程)。下方 v1.1 的下载链接仍指向旧版。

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

[android/](android/) 为 2.14 原生预览版，使用 Java 和 Android Views。APK 内包含题库、演示和题图，运行时无需 WebView 或 JavaScript。网页仍单独提供。

- 底栏分为「首页」「题库」「学习」「复习」「助教」。首页并排展示真题掌握进度与随堂答对进度。点卡片进入相应目录，点卡片内的按钮可回到上次的题目或小节。题库可按专题或年份浏览，右上角可按关键词、考次和状态选题。复习优先展示错题与标记题。
- 「学习」首页仅列十章的章名与描述，点入后查看小节和进度，共 124 节。首页底部预留「杂谈」栏目。每节都有讲解、动手推演、随堂练习和真题入口。各章分别记录答对情况和学习位置，独立于真题状态。从首页或学习页的讲义进入真题后，返回可继续阅读。
- [第十章 · 综合应用](lessons/comprehensive.md) 用 18 节拆解 2023 年 1 月至 2026 年 6 月的八道第 15 题，配 36 组逐行推演。每道题分两节讲解，另有开篇审题和机房排座模拟题。
- [第九章 · 进阶算法](lessons/advanced.md) 共 18 节，分为扫描与推理、连续区间、选择与复用。36 组预设输入可逐行回放，拖动进度条可定位任意步骤。关键语句的解释由 `android/advanced_notes.py` 提供。关联 11 道真题，拓展前缀和配字典、单调队列和带权区间调度。
- 第一章[数组与字符串](lessons/arrays.md) 12 节，第四章[排序](lessons/sorting.md) 14 节，第五章[栈](lessons/stack.md) 8 节，第六章[队列与循环队列](lessons/queue.md) 10 节，第八章[递归与迭代](lessons/recursion.md) 10 节。每节有两组预设输入。点「做实验」可逐行观察变量、下标、调用层数和返回值，也可以播放、暂停、单步后退。
- [查找树](lessons/search-tree.md) 共 10 节。前八节用 2024 年两道第 10 题讲判定树、取中点、计数、失败空位、倒推目标、改变表长、最坏与平均轮数。最后两节拓展二叉搜索树的插入顺序、中序遍历与退化。点数字或方块可观察成功与失败路径。可在六月题数据上调节长度至 1～31 个数，前十个取自原题及其追加数据，其后为演示数据。第 6 节可同步比较九个数和十个数的路径。
- [查找 · 对分查找与变式](lessons/search.md) 共 13 节，覆盖顺序查找、判定树、重复值、分界线、降序、邻近检查与循环边界。最后三节拓展二分答案、单峰和旋转数组。4 道二分查找题可点「学查找」回到相应变式。2024 年两道第 10 题另有「学查找树」入口。
- [链表](lessons/linked-list.md) 从读卡片到任务工期共 11 节。点「做实验」可播放、暂停、单步推演或手动修改入口和后继。自由改线时遇环会提示并停止。8 道链表真题的「学链表」按钮可打开相关讲解。2025 年 1 月第 15 题同时保留链表、查找两个入口。
- 首页右上角月亮可选跟随系统、浅色、深色。首页「我的记录」集中查看感悟、收藏、题本、对话和草稿。
- 真题底栏「草稿」可对照题干手写推演，宽屏横向并排。支持仅笔输入、橡皮、撤销与逐题自动保存。「感悟」可记录多条想法，支持编辑与收藏。
- 助教的「保存」保留本机对话快照。生成练习后可点「加入题本」，之后离线作答。记录存于应用私有目录，卸载或清除应用数据会删除。
- 做题时可用底栏或在正文快速左右滑动切题。代码和表格可独立横向滚动。点代码行可带入助教提问，需确认发送。第 15 题可在代码空位填写，自动保存至本机，另保留整题草稿。复制代码只复制题目原文。综合题仍需对照参考答案自行核对。
- 题目下方可以标记复习或掌握，展开答案、演示和两层解析。逐步执行时会标出与上一步不同的值。未联网也可做题。
- AI 助教可使用 OpenRouter、DeepSeek 或自定义 HTTPS 兼容接口。Android 6 及以上通过 Android Keystore 和 AES-GCM 加密保存接口、模型及密钥，Android 5 仅在内存中使用。助教默认使用流式回复。发送后立即显示问题和等待气泡，可在生成过程中停止。题干图片默认不发送，可在提问或生成同类练习时选择附图。详见 [AI 使用说明](AI使用说明.md)。需要打印或下载原始 Markdown 时请使用网页版。
- 原生版的进度和草稿使用 Android 本地偏好存储，不会自动导入旧版 WebView 或其他浏览器中的记录。建议保留旧应用。

### 免安装更新题库和课程

2.14 起，打开「首页 → 内容管理 → 更新与导入」。本地导入时直接选 ZIP，无需解压。确认后回到首页，离线即可使用。可先导出当前内容包留作备份，或选择「恢复内置内容」回到当前 APK 自带版本。更换内容保留本机记录，导出的 ZIP 只含教材，不包含笔记、进度、草稿、聊天和密钥。只导入可信来源的完整内容包。

**在手机上更新讲义**

1. 在 GitHub 编辑 `lessons/` 下的 Markdown，保留小节编号和各级标题。新增普通章节时，将[章节模板](android/test/binary-bounds.md)复制到 `lessons/extra/binary-bounds.md`，再按需修改。文件名使用小写英文、数字和短横线。按文件名排序，支持讲解、动手推演文字、三选一练习和真题链接。首次发布后保留文件名和已有小节顺序，以便匹配进度。
2. 把改动合入 `main`。首次需要将[发布工作流](.github/workflows/content.yml)一同提交到公开仓库，开启 Actions 并允许工作流写入仓库内容。也可在 Actions 中手动运行「发布 Android 内容包」。校验通过后会更新 `content` 标签下的 `content.zip`。
3. 在应用中选择「检查在线更新」。每次会下载完整 ZIP 比较内容指纹，版本不同就提示确认。指纹只区分内容，不表示时间先后。默认地址为 `https://github.com/jcw690290/zhejiang-algorithm-workbook/releases/download/content/content.zip`。私有仓库或无法连接 GitHub 时请使用本地导入。

**本地生成内容包**

安装 Node.js 22.12+ 和 Python 3.12，在仓库根目录执行以下命令。首次执行需要安装依赖，之后只需运行第二行。无需 Android SDK。

```sh
npm install --omit=dev
python3 android/pack.py
```

输出文件为 `android/build/content.zip`。重新构建 APK 会清空该目录。内容包最多 512 个文件，解压后共 32 MiB，正文最多 12 MiB，单图最多 4 MiB、800 万像素。

新增真题时沿用第 10、11、12、15 题的结构，保持 `data.json`、`traces.json` 和讲义中的题号一致，可用 `label` 设置选题表短标题。新增或修改算法时同步更新 `verify_algorithms.py` 并运行它生成轨迹。录制型课程的 Python 示例与讲义代码须一致。新的原生交互实验、题型和界面功能仍需更新 APK。

### 构建原生 APK

在 Linux 或 macOS 安装 Node.js 22.12+、JDK 17、Python 3、Android SDK Platform 34 和 Build Tools 34.0.0。配置 ANDROID_HOME 后，在仓库根目录执行以下命令。

```sh
npm install
python3 verify_algorithms.py
python3 android/test/advanced_test.py
python3 android/test/comprehensive_test.py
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

课程正文、练习和真题关联取自 `lessons/` 的十份 Markdown 讲义。链表推演由 `android/lessons.py` 提供，查找和查找树实验分别由 `SearchTrace.java` 和 `TreeTrace.java` 计算。下面的测试覆盖链表入口与后继组合、查找变式、左右中点、成功与失败路径和三种插入顺序。

逐行实验的示例函数和预期结果在 `android/examples.py` 、`android/advanced.py` 和 `android/comprehensive.py` 中，`android/walkthrough.py` 在构建时运行固定示例并记录每行执行前和函数返回时的状态。修改示例时同步更新对应讲义的代码块。手机离线回放，无需安装 Python。构建和校验请使用同一 Python 版本。

```sh
CP="android/build/classes:android/build-libs/*:$ANDROID_JSON_JAR"
javac --release 8 -encoding UTF-8 -cp "$CP" -d android/build/classes android/test/ChainPathTest.java android/test/SearchTraceTest.java android/test/TreeTraceTest.java android/test/WalkLabTest.java
java -cp "$CP" com.jcw690290.zjalgorithm.TreeTraceTest android/build/assets
java -cp "$CP" com.jcw690290.zjalgorithm.WalkLabTest android/build/assets
java -cp "$CP" com.jcw690290.zjalgorithm.SearchTraceTest android/build/assets
java -cp "$CP" com.jcw690290.zjalgorithm.ChainPathTest android/build/assets
```

脚本将 Markdown 转为原生内容块，生成签名预览包 `android/build/preview.apk`。包名为 `com.jcw690290.zjalgorithm.nativepreview`，可与 v1.1 及 1.2 系列预览版共存。本机预览密钥仅供测试。验证脚本检查安装包内容与题库是否一致，不代替真机交互测试。

执行 `python3 android/build.py` 生成原包名的 `android/build/unsigned.apk`（versionCode 19）。正式发布需使用原发布密钥签名并验证，且应先处理旧版学习记录的迁移。请勿提交密钥。
