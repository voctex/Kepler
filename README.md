<p align="center">
  <img src="Pics/kepler-logo.png" width="96" alt="Kepler 标志">
</p>

# Kepler

Kepler 是一个用 Java、Android Jetpack 和 Material Components 编写的 Android 示例应用。你可以用它记录本地备忘录，也可以从源码了解底部导航、滑动分页、自定义绘制和 Room 数据持久化。

[快速运行](#快速运行) · [使用备忘录](#使用备忘录) · [使用汇率转换](#使用汇率转换) · [扫码与生成](#扫码与生成) · [NFC 读写](#nfc-读写) · [项目架构](#项目架构) · [源码导航](#源码导航) · [构建与测试](#构建与测试)

## 当前功能

点击底部标签或左右滑动即可切换页面。首页支持日间和夜间配色。

| 标签 | 当前内容 |
| --- | --- |
| 推荐 | 默认打开，提供**备忘录**、**汇率转换**、**扫码与生成**、**NFC 读写**和**更多功能**入口 |
| 分类 | 按日常、界面和动效浏览 10 个功能，点星标收藏常用入口 |
| 日历 | 按最后修改日期查看和编辑备忘录，有记录的日期下方带圆点 |
| 个人 | 编辑昵称和签名、查看记录统计、打开备忘录或日历、选择外观主题 |

## 快速运行

准备 **JDK 17** 和 **Android SDK Platform 37**。项目使用自带的 [Gradle Wrapper](gradle/wrapper/gradle-wrapper.properties)，首次同步需要联网下载依赖。

### Android Studio

1. 打开仓库根目录，将 Gradle JDK 设为 17，在 SDK Manager 中确认已安装 API 37 平台和 Android SDK Build-Tools。
2. 同步完成后，在 **Build Variants** 中为 `app` 选择 `keplerDebug`。
3. 选择 Android 7.0（API 24）及以上的模拟器或已连接设备，运行 `app`。启动后应看到「推荐」页的「备忘录」「汇率转换」「扫码与生成」「NFC 读写」和「更多功能」卡片。

### 命令行

在仓库根目录执行命令。将 `JAVA_HOME` 指向 JDK 17，通过 `ANDROID_HOME` 或本地 `local.properties` 中的 `sdk.dir` 指定 Android SDK 路径。

**Windows PowerShell**

```powershell
.\gradlew.bat :app:assembleKeplerDebug
```

**macOS / Linux**

```bash
./gradlew :app:assembleKeplerDebug
```

构建成功后，APK 位于 `app/build/outputs/apk/kepler/debug/app-kepler-debug.apk`。如需安装，启动模拟器或连接设备，将上面命令中的任务替换为 `:app:installKeplerDebug`。安装后打开「克卜勒」（Kepler）。

## 分类与收藏

打开 **分类**，点击卡片进入功能，点击右上角的星标可以收藏或取消收藏。点击 **收藏** 只看已保存的入口。收藏保存在本机，重启应用后仍可使用。

| 分组 | 功能 |
| --- | --- |
| 日常 | 备忘录、日历、汇率转换 |
| 界面 | 滑动标签、列表布局、折叠工具栏、联系人示例 |
| 动效 | 水波与圆弧、加载动画、旋转动画 |

## 使用备忘录

1. 打开 **推荐 → 备忘录 → 新建**。列表为空时也可以点「写下第一条备忘录」。
2. 填写标题或正文，点击 **保存**。两项不能同时为空。仅填写正文时，列表标题显示为「无标题」。
3. 在列表中查看标题、正文摘要和修改时间。最近修改的记录排在最前面。
4. 点击任意记录查看全文。修改后点击 **保存**，或点击 **删除** 并确认。带着未保存的修改返回时，应用会询问是否放弃修改。

备忘录保存在应用本地的 SQLite 数据库 `notes.db` 中。退出后重新打开备忘录，即可检查已保存的记录。应用未提供跨设备同步功能。

在[日历](app/src/main/java/com/voctex/feature/notes/CalendarFragment.java)中，点击日期切换当天的记录。左右箭头切换周，点击顶部日期可跳到指定日期，点击「今天」返回当天。每条备忘录只显示在最后修改的日期下，跨天编辑并保存后会移到今天。

## 个人资料与外观

点击[个人页](app/src/main/java/com/voctex/feature/profile/ProfileFragment.java)顶部的资料卡即可修改昵称和签名，清空后保存可恢复默认文案。资料保存在本机，无需登录。

卡片显示备忘录总数、今日更新条数和全部正文字数。同一条备忘录当天多次修改只计一次。字数包含空格和换行，不含标题。

在 **个人 → 外观主题** 选择跟随系统、浅色或深色。这里与「更多功能」的主题切换共用设置，重启后仍然生效。

## 使用汇率转换

打开 **推荐 → 汇率转换**，选择原币种和目标币种，输入金额即可查看结果。点击「互换币种」可切换方向。金额在本机计算。

首次获取汇率需要联网。页面通过 [Frankfurter](https://frankfurter.dev/) 获取欧洲央行参考汇率，并显示数据日期。缓存超过一小时后再次打开页面会自动更新，也可点击「刷新」。更新失败时仍可使用上次保存的汇率。

## 扫码与生成

打开 **推荐 → 扫码与生成**，可在本机生成和识别码图。

- **生成**时选择二维码或条形码，输入内容后点击「生成预览」，再用「保存 PNG 图片」选择保存位置。二维码支持中文和网址，Code 128 条形码支持最多 48 个可打印 ASCII 字符。
- **扫一扫**仅在使用相机时请求权限。也可以点击「图片识别」选择刚保存的 PNG，核对识别结果是否与原文一致。
- **识别结果**支持复制或填入生成器。识别出的网址不会自动打开。

遇到对焦慢、斜放条码难识别或复杂背景下等待时间长的问题，可查看[扫码识别与速度优化](docs/scan-optimization.md)，其中包含排查步骤、解码流程、性能复测和真机验证方法。

## NFC 读写

在支持 NFC 的手机上打开 **推荐 → NFC 读写**。仅在当前页面位于前台时扫描标签。

1. **读取**时将标签贴近手机背面的 NFC 感应区，查看标签信息和 NDEF 文本或网址。网址不会自动打开。
2. **写入会覆盖原有内容**，请先移开标签。选择「文本」或「网址」，输入内容，点击「写入标签…」并确认。网址须以 `https://` 或 `http://` 开头。
3. 在 30 秒内贴近一枚可写标签，保持不动直到页面显示结果。已格式化的 NDEF 标签会自动读回核对。兼容的未格式化标签会先格式化并写入，请移开后再次贴近核对。

每次确认仅尝试写入一次。取消、超时或离开页面后，需重新确认才能写入。只读或容量不足的 NDEF 标签不会被覆盖。

点击右上角的 **历史记录**，按时间从新到旧查看成功读取和写入的 NDEF 消息。历史保存在本机的免备份目录中，不记录标签硬件编号。浏览历史时会暂停扫描。

- 点击一条记录查看操作时间、消息大小和完整文本或网址。
- 选择 **再次写入**，核对内容并确认，再贴近目标标签。应用会保留原消息中的记录顺序和类型，当前输入草稿不受影响。
- 选择 **删除** 并确认，仅移除这一条本机记录，标签内容保持原样。

## 项目架构

[应用模块](app/build.gradle) 通过 `implementation project(':codetools')` 引用独立的 [Android Library](codetools/build.gradle)。`:codetools` 包含工具界面、CameraX 相机预览、ZXing 编解码和图片读写，在[模块清单](codetools/src/main/AndroidManifest.xml)中声明页面和相机权限。两个模块均使用 Java 和 XML 布局。

应用模块的源码根包为 `com.voctex`，按职责分为四个目录。

| 包 | 职责 |
| --- | --- |
| [app](app/src/main/java/com/voctex/app) | `KeplerApplication` 恢复主题，按需创建应用级备忘录仓库 |
| [feature](app/src/main/java/com/voctex/feature) | 按首页、分类、备忘录、个人、汇率和示例组织界面及状态。日历与备忘录共用数据模型，位于 `feature.notes` |
| [data](app/src/main/java/com/voctex/data) | 仓库、Room 实体和 DAO、汇率请求、缓存与换算 |
| [core](app/src/main/java/com/voctex/core) | 共享控件、导航请求、示例基类和通用工具 |

以编辑备忘录为例，页面提交操作，ViewModel 在工作线程调用仓库，界面观察 LiveData 并更新列表。

```mermaid
flowchart LR
    A[备忘录与日历] --> B[NotesViewModel]
    C[个人页] --> D[ProfileViewModel]
    B --> E[NotesRepository]
    D --> E
    E --> F[Room NoteDao]
    F --> G[(notes.db)]
    B -. LiveData .-> A
    D -. LiveData .-> C
```

首页通过 `ViewPager2` 和 `TabLayoutMediator` 管理标签。分类与个人页通过 [HomeNavigation](app/src/main/java/com/voctex/core/ui/HomeNavigation.java) 发送 Fragment Result，由首页执行切换。首页、推荐卡片、备忘录和汇率界面使用 View Binding。Banner 2.0 和部分分页示例使用 AndroidX ViewPager。

**数据库升级**沿用 `notes.db`。从 SQLite v1 升级到 Room v2 时，[迁移代码](app/src/main/java/com/voctex/data/notes/NotesDatabase.java) 只添加修改时间索引，保留旧表、主键、正文及自增序列。后续修改实体时，请同步维护数据库版本、升级路径、[导出结构](app/schemas/com.voctex.data.notes.NotesDatabase/2.json)和迁移测试。

## 源码导航

| 想了解的功能 | 从这里开始 |
| --- | --- |
| 底部导航和侧边抽屉 | [MainActivity](app/src/main/java/com/voctex/feature/home/MainActivity.java) 绑定 `TabLayout`、`ViewPager2` 和 [首页布局](app/src/main/res/layout/activity_main.xml) |
| 推荐页入口 | 在 [推荐页布局](app/src/main/res/layout/fragment_recommendations.xml) 添加视图，在 [RecommendationsFragment](app/src/main/java/com/voctex/feature/home/RecommendationsFragment.java) 的 `onViewCreated()` 绑定点击事件。新 Activity 在所属模块的清单中注册 |
| NFC 读写 | [NfcReaderActivity](app/src/main/java/com/voctex/feature/examples/nfc/NfcReaderActivity.java) 管理前台扫描和单次写入确认，[NfcTags](app/src/main/java/com/voctex/feature/examples/nfc/NfcTags.java) 负责 NDEF 编解码及标签通信 |
| NFC 历史记录 | [NfcHistoryPanel](app/src/main/java/com/voctex/feature/examples/nfc/NfcHistoryPanel.java) 展示摘要与详情，[NfcHistoryDatabase](app/src/main/java/com/voctex/data/nfc/NfcHistoryDatabase.java) 使用 Room 保存原始消息 |
| 扫码与生成 | [CodeToolsActivity](codetools/src/main/java/com/voctex/codetools/CodeToolsActivity.java) 管理工具页，[ScanActivity](codetools/src/main/java/com/voctex/codetools/ScanActivity.java) 分析相机画面，[CodeCodec](codetools/src/main/java/com/voctex/codetools/CodeCodec.java) 负责生成和识别 |
| 备忘录界面 | [NotesActivity](app/src/main/java/com/voctex/feature/notes/NotesActivity.java) 管理[列表和编辑页](app/src/main/res/layout/activity_notes.xml)、[列表项](app/src/main/res/layout/item_note.xml)及未保存提示 |
| 汇率转换 | [CurrencyActivity](app/src/main/java/com/voctex/feature/currency/CurrencyActivity.java) 处理金额和币种选择，[CurrencyViewModel](app/src/main/java/com/voctex/feature/currency/CurrencyViewModel.java) 通过 [CurrencyRepository](app/src/main/java/com/voctex/data/currency/CurrencyRepository.java) 获取和缓存汇率，[ExchangeRates](app/src/main/java/com/voctex/data/currency/ExchangeRates.java) 负责换算 |
| 数据读写 | [NotesViewModel](app/src/main/java/com/voctex/feature/notes/NotesViewModel.java) 在后台串行执行任务。[NotesRepository](app/src/main/java/com/voctex/data/notes/NotesRepository.java) 为列表读取前 160 个字符，打开记录时再按主键取全文 |
| 分类与收藏 | [CategoriesFragment](app/src/main/java/com/voctex/feature/categories/CategoriesFragment.java) 管理分组、星标和跳转。打开预览时才播放 [CircleWaveView](app/src/main/java/com/voctex/core/widget/CircleWaveView.java) 和 [ExpandingRingView](app/src/main/java/com/voctex/core/widget/ExpandingRingView.java) |
| 主题和图标 | [日间配色](app/src/main/res/values/colors.xml) · [夜间配色](app/src/main/res/values-night/colors.xml) · [矢量标志](app/src/main/res/drawable-v21/kepler_mark.xml) · [位图](Pics/kepler-logo.png) |

<details>
<summary>更多功能与早期版本动图</summary>

打开 **推荐 → 更多功能**，即可查看本地图片轮播和下列示例。[MoreFeaturesActivity](app/src/main/java/com/voctex/feature/examples/menu/MoreFeaturesActivity.java) 加载原推荐页的 [FeatureMenuFragment](app/src/main/java/com/voctex/feature/examples/menu/FeatureMenuFragment.java)。以下动图来自早期版本。

<p>
  <img src="Pics/gif/kpl1.gif" width="30%" alt="Kepler 早期版本演示一">
  <img src="Pics/gif/kpl2.gif" width="30%" alt="Kepler 早期版本演示二">
  <img src="Pics/gif/kpl3.gif" width="30%" alt="Kepler 早期版本演示三">
</p>

| 菜单 | 可以观察到的效果 | 源码入口 |
| --- | --- | --- |
| 切换主题 | 切换日间与夜间模式，保存选择并重建页面 | [FeatureMenuFragment](app/src/main/java/com/voctex/feature/examples/menu/FeatureMenuFragment.java) |
| 滑动标签 · SlideTabView | 在四个页面间滑动，查看自定义标签与 ViewPager 的联动 | [SlidingTabsActivity](app/src/main/java/com/voctex/feature/examples/tabs/SlidingTabsActivity.java) · [自定义控件](app/src/main/java/com/voctex/core/widget/slidetab) |
| 加载动画 · LoadingView | 先显示加载动画，约 6 秒后切换到空数据提示 | [LoadingDemoActivity](app/src/main/java/com/voctex/feature/examples/animation/LoadingDemoActivity.java) |
| 工具栏与分页 · Toolbar | 切换三种 RecyclerView 布局，查看 TabLayout 与 ViewPager 联动及 Palette 取色 | [LayoutGalleryActivity](app/src/main/java/com/voctex/feature/examples/gallery/view/LayoutGalleryActivity.java) · [分页实现](app/src/main/java/com/voctex/feature/examples/gallery/view) |
| 折叠工具栏 · CollapsingToolbar | 上下滚动，观察工具栏折叠与展开 | [CollapsingToolbarActivity](app/src/main/java/com/voctex/feature/examples/gallery/view/CollapsingToolbarActivity.java) |
| 联系人 | 演示读取联系人权限申请，列表使用模拟数据。点击悬浮按钮可触发 Snackbar | [ContactsDemoActivity](app/src/main/java/com/voctex/feature/examples/contacts/ContactsDemoActivity.java) |
| 旋转动画 | 查看图片旋转动画 | [RotationDemoActivity](app/src/main/java/com/voctex/feature/examples/animation/RotationDemoActivity.java) |
| RxJava | 查看响应式编程示例 | [RxJavaActivity](app/src/main/java/com/voctex/feature/examples/rx/RxJavaActivity.java) |

</details>

## 构建与测试

项目使用 [Gradle 9.9.4](gradle/wrapper/gradle-wrapper.properties) 和 [Android Gradle Plugin 9.5.3](build.gradle)。[应用模块](app/build.gradle) 配置为 `minSdk 24`、`compileSdk 37`、`targetSdk 37`，使用 JDK 17 编译。

下表使用 macOS / Linux 命令。Windows PowerShell 下将 `./gradlew` 替换为 `.\gradlew.bat`。

| 任务 | 命令 |
| --- | --- |
| 运行两个模块的本地单元测试和 Robolectric 测试（API 35） | `./gradlew :app:testKeplerDebugUnitTest :codetools:testDebugUnitTest` |
| 使用额外安装的 JDK 21 测试 API 35 和 37 | `./gradlew :app:testKeplerDebugUnitTest :codetools:testDebugUnitTest -ProbolectricJdk=21` |
| 单独构建扫码工具库 | `./gradlew :codetools:assembleDebug` |
| 构建 AndroidX Test 测试 APK | `./gradlew :app:assembleKeplerDebugAndroidTest` |
| 在模拟器或设备上运行仪器测试 | `./gradlew :app:connectedKeplerDebugAndroidTest` |
| 构建未签名的 Release APK | `./gradlew :app:assembleKeplerRelease` |

`-ProbolectricJdk=21` 只改变测试进程使用的 JDK。前两项测试无需连接设备。

- [LaunchTest](app/src/test/java/com/voctex/feature/home/LaunchTest.java) 覆盖启动、页面重建、中文夜间模式、推荐页入口和分页联动。
- [NfcReaderTest](app/src/test/java/com/voctex/feature/examples/nfc/NfcReaderTest.java) 使用模拟标签验证读写、取消、超时、历史重开、单条删除和原样重写。
- [CurrencyTest](app/src/test/java/com/voctex/feature/currency/CurrencyTest.java) 覆盖汇率校验、金额舍入、币种互换、离线换算和页面恢复。
- [MoreFeaturesTest](app/src/test/java/com/voctex/feature/examples/menu/MoreFeaturesTest.java) 覆盖轮播、示例跳转、主题切换和加载状态。
- [CategoryTest](app/src/test/java/com/voctex/feature/categories/CategoryTest.java) 覆盖分组筛选、收藏恢复、卡片跳转和重复开关动画预览。
- [NotesMigrationTest](app/src/test/java/com/voctex/data/notes/NotesMigrationTest.java) 覆盖从旧版 SQLite 数据库原地升级到 Room。
- [NotesTest](app/src/test/java/com/voctex/feature/notes/NotesTest.java) 覆盖数据库重开、列表排序、长文编辑、草稿恢复和删除确认。
- [ProfileTest](app/src/test/java/com/voctex/feature/profile/ProfileTest.java) 覆盖资料保存、统计刷新、快捷入口与主题选择。
- [ApplicationTest](app/src/androidTest/java/com/voctex/ApplicationTest.java) 在设备上校验应用包名 `com.voctex`。

## 维护说明

- **查找布局**时，除 [res](app/src/main/res) 外，也要查看 [res-others](app/src/main/res-others) 下的 `tabhost`、`rx`、`contacts` 和 `slidetab`。这些目录都由应用模块的 `sourceSets` 加载。
- 从桌面首次打开首页时，系统启动画面由首页延续约 0.8 秒。返回前台或恢复页面状态时跳过这段展示。Android 12 及以上的系统启动画面和 Android 8 及以上的自适应图标共用 [Kepler 矢量标志](app/src/main/res/drawable-v21/kepler_mark.xml)，旧版桌面图标使用 [Kepler 位图](Pics/kepler-logo.png)。
- [示例页面基类](app/src/main/java/com/voctex/core/ui/DemoActivity.java) 使用 AppCompat 和 `OnBackPressedDispatcher` 处理返回操作。联系人示例使用 Activity Result API 申请权限。
- [依赖配置](settings.gradle) 使用 Google Maven 与 Maven Central，Gradle 插件另使用 Gradle Plugin Portal。
- 「更多功能」的轮播组件由 Maven Central 提供，在 [app/build.gradle](app/build.gradle) 中声明为 `io.github.voctex:banner:2.1.0`。该版本要求 Android 7.0（API 24）及以上。[FeatureMenuFragment](app/src/main/java/com/voctex/feature/examples/menu/FeatureMenuFragment.java) 使用 `schedule(2000, 4500)` 启动轮播，页面暂停时调用 `stop()`，并支持内置 `BannerTransition` 切换动效及自定义 `IBannerIndicator`（跟手胶囊、数字角标、默认圆点）实时切换。

## 相关文章与联系

[日间与夜间主题切换](http://blog.csdn.net/chen_xi_hao/article/details/74066757) · [Material Design 抽屉导航](http://blog.csdn.net/chen_xi_hao/article/details/73801136) · [FloatingActionButton 的隐藏与恢复](http://blog.csdn.net/chen_xi_hao/article/details/74347023)
