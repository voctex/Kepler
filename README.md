# Kepler
这是我拿来展示一些新功能所搭建的项目

## 构建

项目使用 Gradle 9.9.4、Android Gradle Plugin 9.5.3 和 JDK 17。请安装 Android SDK Platform 37.0 和 Build Tools 36.0.0。应用最低支持 API 15，编译和目标 API 均为 37（Android 17）。

Android Studio 使用项目的 Gradle Wrapper，Gradle JDK 选择 JDK 17。macOS 上安装 JDK 17 后可运行以下命令。

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
./gradlew :app:assembleKeplerDebug :app:testKeplerDebugUnitTest :app:assembleKeplerRelease
```

启动页使用系统启动主题，直接进入首页。Android 12 及以上使用 [Kepler 矢量标志](app/src/main/res/drawable-v21/kepler_mark.xml)，旧系统使用同一标志的等比居中位图。

JDK 17 默认运行 Robolectric API 35 启动测试。若另装了 JDK 21，可运行 `./gradlew :app:testKeplerDebugUnitTest -ProbolectricJdk=21` 同时测试 API 35 和 37。仅测试进程使用该版本，应用仍由 JDK 17 编译。

Release APK 未签名。运行 `./gradlew :app:assembleKeplerDebugAndroidTest` 可构建 AndroidX Test 测试包，连接设备后用 `./gradlew :app:connectedKeplerDebugAndroidTest` 执行。

## AndroidX 依赖

项目使用 AndroidX、Material Components 和 Glide 4，无需 Jetifier。FragmentationX 和 EasyPermissions 可以从限定依赖组的阿里云 JCenter 镜像解析。

本地轮播库 [banner-1.0.7-androidx.aar](app/libs/aars/banner-1.0.7-androidx.aar) 基于 [VtBanner 源码](https://github.com/voctex/VtBanner/tree/d9da353b899c4357a9ca859586b8a0f262dea558/banner/src/main) 构建。重建时使用项目相同版本的 Android Library 插件和 Gradle，将清单的 package 移至 namespace（`com.voctex.banner`），设置 compileSdk 37、minSdk 15。将 ContextCompat 改为 `androidx.core.content.ContextCompat`，将 ViewPager、PagerAdapter 改用 `androidx.viewpager.widget` 下的类。添加 `androidx.core:core:1.10.1` 和 `androidx.viewpager:viewpager:1.0.0` 依赖后运行 `assembleRelease`。

## 功能

这个项目主要框架采用了FragmentTabHost作为底部导航

在该项目中，我自定义了不少view，可以给大家作为参考，有一些前期做的可能写得不是很规范。
引入 FragmentationX 框架，实现侧滑结束Activity或者Fragment界面的效果。

![Image text](./Pics/gif/kpl1.gif?raw=true)
![Image text](./Pics/gif/kpl2.gif?raw=true)
![Image text](./Pics/gif/kpl3.gif?raw=true)


在第一个片段中
- [有一个切换日间/夜间主题的功能][1]
- 自定义banner显示图片
- 有一个自定义加载转圈的写法
- 有一个针对Rxjava的写法进行显示的写法
- 有一个针对6.0以上运行时权限的写法
- 自定义一个类似TabLayout的SlideTabView

以上是之前的内容，主界面采用CoordinatorLayout和DrawerLayout，
NavigationView等一系列[Material-Design实现抽屉式侧滑][2]，


- AppBarLayout+Toolbar+CollapsingToolbarLayout 实现Toolbar伸缩效果
- AppBarLayout+TabLayout+Toolbar 实现滑动隐藏显示Toolbar
- [FloatingActionButton的显示隐藏以及解决sdk25以上只隐藏不显示的问题][3]
- RecyclerView的线性流、网格流、瀑布流展示
- Palette颜色提取效果

因为不知道怎么在mac电脑上录制gif图片，所以没办法上传截图，后面补上

#### 联系方式：
- QQ：361561789
- email：voctex@163.com(邮箱很少登录)

---------------

[1]: http://blog.csdn.net/chen_xi_hao/article/details/74066757
[2]: http://blog.csdn.net/chen_xi_hao/article/details/73801136
[3]: http://blog.csdn.net/chen_xi_hao/article/details/74347023
