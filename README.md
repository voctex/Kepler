# Kepler

Kepler 是一个用 Java 编写的 Android UI 示例应用，基于 AndroidX 和 Material Components。你可以在同一个应用里对比自定义控件与 Material 组件的实现，查看主题切换、滑动分页、列表布局和动画效果。

第一次运行时，打开 **推荐 → 进入Toolbar界面**，左右滑动即可对比线性列表、双列网格和瀑布流。想看自定义绘制，可以直接切到 **分类**。

<p>
  <img src="Pics/gif/kpl1.gif" width="30%" alt="Kepler 早期版本演示一">
  <img src="Pics/gif/kpl2.gif" width="30%" alt="Kepler 早期版本演示二">
  <img src="Pics/gif/kpl3.gif" width="30%" alt="Kepler 早期版本演示三">
</p>

以上动图录自早期版本，当前菜单见[示例导航](#示例导航)。

## 快速运行

1. 安装 JDK 17，在 Android Studio 的 SDK Manager 中安装 Android SDK Platform 37 和 Build Tools 36.0.0。
2. 用 Android Studio 打开仓库根目录，使用项目自带的 Gradle Wrapper，将 Gradle JDK 设为 17。
3. 等待同步完成，选择 `app` 模块的 `keplerDebug` 变体，在模拟器或已连接的设备上运行。

也可以在仓库根目录使用命令行。确保 `JAVA_HOME` 指向 JDK 17，并通过 `ANDROID_HOME` 或本地 `local.properties` 中的 `sdk.dir` 指定 Android SDK 路径。

```bash
# macOS 可用此命令选择 JDK 17
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"

# 构建 Debug APK，无需连接设备
./gradlew :app:assembleKeplerDebug

# 安装到已启动的模拟器或已连接的设备
./gradlew :app:installKeplerDebug
```

Windows 下将 `./gradlew` 换成 `.\gradlew.bat`。Debug APK 位于 `app/build/outputs/apk/kepler/debug/app-kepler-debug.apk`，安装后打开 **Kepler** 即可。

## 示例导航

[MainActivity](app/src/main/java/com/voctex/MainActivity.java) 使用 `FragmentTabHost` 管理底部四个标签页，用 `DrawerLayout` 和 `NavigationView` 实现侧边抽屉。默认打开「推荐」（Recommend），下表按页面中的菜单顺序排列。

| 推荐页菜单 | 可以观察到的效果 | 源码入口 |
| --- | --- | --- |
| 切换主题 | 切换日间与夜间模式，保存选择并重建页面 | [FirstFragment](app/src/main/java/com/voctex/fragment/FirstFragment.java) |
| SlideTabView的展示 | 在四个页面间滑动，查看自定义标签与 ViewPager 的联动 | [SlideTabUIA](app/src/main/java/com/voctex/activity/SlideTabUIA.java) · [自定义控件](app/src/main/java/com/voctex/view/slidetab) |
| LoadingView的展示 | 先显示加载动画，约 6 秒后切换到空数据提示 | [DataActivity](app/src/main/java/com/voctex/activity/DataActivity.java) · [LoadOperate](app/src/main/java/com/voctex/tools/LoadOperate.java) |
| 进入Toolbar界面 | 切换三种 RecyclerView 布局，查看 TabLayout 与 ViewPager 联动及 Palette 取色 | [TabLayoutUIA](app/src/main/java/com/voctex/ui/tablayout/view/TabLayoutUIA.java) · [分页实现](app/src/main/java/com/voctex/ui/tablayout/view) |
| 进入CollapsingToolbar界面 | 上下滚动，观察工具栏折叠与展开 | [CollapsingToolbarUIA](app/src/main/java/com/voctex/ui/tablayout/view/CollapsingToolbarUIA.java) |
| 进入联系人界面 | 演示读取联系人权限申请，列表使用模拟数据。点击悬浮按钮可触发 Snackbar | [ContactActivity](app/src/main/java/com/voctex/contacts/ContactActivity.java) |
| 进入动画界面 | 查看图片旋转动画 | [AnimationActivity](app/src/main/java/com/voctex/activity/AnimationActivity.java) |

「分类」（Classify）在 [SecondFragment](app/src/main/java/com/voctex/fragment/SecondFragment.java) 中启动 [CircleWaveView](app/src/main/java/com/voctex/view/CircleWaveView.java) 和 [BestArcView](app/src/main/java/com/voctex/view/BestArcView.java)。「搜索」和「个人」目前是空白占位页。[RxJava 示例](app/src/main/java/com/voctex/rx/uia/RxJavaActivity.java) 保留在源码中，首页未提供入口。

**首页轮播只显示占位图？** [FirstFragment](app/src/main/java/com/voctex/fragment/FirstFragment.java) 使用 Glide 4 加载早期的 HTTP 图片链接。图片失效或明文请求受限时，可将 `imgs` 数组替换为可访问的 HTTPS 图片地址。

## 构建与测试

项目使用 [Gradle 9.9.4](gradle/wrapper/gradle-wrapper.properties) 和 [Android Gradle Plugin 9.5.3](build.gradle)。[应用模块](app/build.gradle) 的 `minSdk` 为 15，`compileSdk` 和 `targetSdk` 均为 37。

| 任务 | 命令 |
| --- | --- |
| 运行本地单元测试和 Robolectric 测试（API 35） | `./gradlew :app:testKeplerDebugUnitTest` |
| 使用额外安装的 JDK 21 测试 API 35 和 37 | `./gradlew :app:testKeplerDebugUnitTest -ProbolectricJdk=21` |
| 构建 AndroidX Test 测试 APK | `./gradlew :app:assembleKeplerDebugAndroidTest` |
| 在模拟器或设备上运行仪器测试 | `./gradlew :app:connectedKeplerDebugAndroidTest` |
| 构建未签名的 Release APK | `./gradlew :app:assembleKeplerRelease` |

[LaunchTest](app/src/test/java/com/voctex/LaunchTest.java) 覆盖启动与页面重建、中文夜间模式、底部导航和两种滑动分页。指定 `robolectricJdk` 只影响测试进程，应用仍由 JDK 17 编译。[设备测试](app/src/androidTest/java/com/voctex/ApplicationTest.java) 当前校验应用包名 `com.voctex`。

## 开发与维护

- **添加首页示例**时，在 [arrays.xml](app/src/main/res/values/arrays.xml) 的 `first_recycler_list` 末尾追加标题，并在 [FirstFragment.onItemClick](app/src/main/java/com/voctex/fragment/FirstFragment.java) 中处理对应位置。菜单按下标分发，调整顺序时需同步更新。新增 Activity 还需在 [AndroidManifest.xml](app/src/main/AndroidManifest.xml) 中注册。
- **查找布局**时，除 [res](app/src/main/res) 外，也要查看 [res-others](app/src/main/res-others) 下的 `tabhost`、`rx`、`contacts` 和 `slidetab`。这些目录都由应用模块的 `sourceSets` 加载。
- 应用使用系统**启动主题**，启动后直接进入首页。Android 12 及以上使用 [Kepler 矢量标志](app/src/main/res/drawable-v21/kepler_mark.xml)，旧系统使用等比居中的位图。[页面基类](app/src/main/java/com/voctex/base) 提供了基于 FragmentationX 的 Activity 和 Fragment 侧滑返回实现。
- **依赖解析**无需 Jetifier。[settings.gradle](settings.gradle) 将阿里云 JCenter 镜像限定在 `me.yokeyword` 和 `pub.devrel` 两个依赖组，用于解析 FragmentationX 和 EasyPermissions。

<details>
<summary>重建本地轮播库 VtBanner</summary>

仓库已包含 [banner-1.0.7-androidx.aar](app/libs/aars/banner-1.0.7-androidx.aar)，正常构建无需重建。如需修改轮播库，可按以下步骤生成 AndroidX 版本。

1. 取用 [VtBanner 对应提交的源码](https://github.com/voctex/VtBanner/tree/d9da353b899c4357a9ca859586b8a0f262dea558/banner/src/main)，使用与 Kepler 相同版本的 Gradle 和 Android Gradle Plugin，应用 `com.android.library` 插件。
2. 将清单的 `package` 移至模块的 `namespace`（`com.voctex.banner`），设置 `compileSdk 37` 和 `minSdk 15`。
3. 将 `ContextCompat` 改为 `androidx.core.content.ContextCompat`，将 `ViewPager` 和 `PagerAdapter` 改为 `androidx.viewpager.widget` 下的类。
4. 添加 `androidx.core:core:1.10.1` 和 `androidx.viewpager:viewpager:1.0.0`，运行轮播库模块的 `assembleRelease`，将生成的 AAR 按上述文件名放入 `app/libs/aars/`。

</details>

## 相关文章与联系

[日间与夜间主题切换](http://blog.csdn.net/chen_xi_hao/article/details/74066757) · [Material Design 抽屉导航](http://blog.csdn.net/chen_xi_hao/article/details/73801136) · [FloatingActionButton 的隐藏与恢复](http://blog.csdn.net/chen_xi_hao/article/details/74347023)

QQ 361561789 · [voctex@163.com](mailto:voctex@163.com)（邮箱较少查看）
