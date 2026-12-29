# 云构建示例 · BuildDemo

一个「拿起来就能在云构建里编出 APK」的完整 Android 示例工程。
它刻意把真实项目里常见的东西都放进来：多模块、多渠道、深浅色、多语言、列表与本地存储、单元测试、R8 混淆、release 签名。

- 包名：`com.kiram.builddemo`
- 语言：Java 17（不引 Kotlin 插件，编译更快；也可以自己改成 Kotlin）
- minSdk 24 / targetSdk 34 / compileSdk 34
- Gradle 8.7（自带 wrapper）+ Android Gradle Plugin 8.5.2

## 功能清单

| 模块 | 内容 |
| --- | --- |
| `:core`（Android Library） | 纯 Java 业务逻辑：`TaskItem`（任务模型 + 文本序列化）、`TaskRepository`（增 / 删 / 改完成状态 / 统计 / 持久化抽象）、`TipProvider`（今日提示下标）、`BuildInfo`（版本号）。不依赖 Android API，可直接在 JVM 上跑单元测试 |
| `:app`（Application） | 底部三个标签：首页 / 任务 / 设置 |
| 首页 | 应用信息卡（版本、包名、渠道、构建类型、Free/Pro、`core` 库版本）、今日提示卡（可「换一条」）、任务进度卡（总数 / 已完成 / 待完成 / 进度条） |
| 任务页 | 输入添加、勾选完成、点标题看详情、长按或详情里删除；数据存在 SharedPreferences，杀进程不丢；带空列表提示 |
| 设置页 | 主题三选一（跟随系统 / 浅色 / 深色，立即生效并记住）；构建信息；恢复示例任务；清空全部任务（都有确认框）；关于 |
| 主题 | Material 3 `DayNight`，`values/` 浅色 + `values-night/` 深色两套品牌色 |
| 多语言 | 默认中文 + `values-en` 英文 |
| 渠道 | `free` / `pro` 两个 productFlavor（包名、版本名、应用名、`BuildConfig.PREMIUM` 不同） |
| 构建类型 | `debug`（包名加 `.debug` 后缀，可与正式包共存）、`release`（R8 混淆 + 资源压缩 + 示例 keystore 签名） |
| 测试 | `core` 模块 7 个 JUnit 用例：增删改查、持久化重载、特殊字符转义、坏数据容错、示例数据只在空列表时写入、提示下标循环 |

## 目录结构

```
BuildDemo/
├── README.md                     # 本文件
├── settings.gradle               # 声明插件仓库、依赖仓库、包含 :app 和 :core
├── build.gradle                  # 顶层：只声明 AGP 8.5.2
├── gradle.properties             # 内存、并行、AndroidX、非传递 R 类
├── gradlew / gradlew.bat         # Gradle wrapper 启动脚本
├── gradle/wrapper/               # wrapper 的 jar 与参数（Gradle 8.7）
├── .gitignore
├── keystore/demo-release.jks     # 示例 release 签名（口令 demobuild，别名 demokey）——仅供演示！
├── core/
│   ├── build.gradle
│   ├── consumer-rules.pro
│   └── src/
│       ├── main/AndroidManifest.xml
│       ├── main/java/com/kiram/builddemo/core/   # BuildInfo / TaskItem / TaskRepository / TipProvider
│       └── test/java/com/kiram/builddemo/core/   # TaskRepositoryTest / TipProviderTest
└── app/
    ├── build.gradle
    ├── proguard-rules.pro
    └── src/
        ├── main/AndroidManifest.xml
        ├── main/java/com/kiram/builddemo/        # DemoApp / ThemePrefs / MainActivity
        ├── main/java/com/kiram/builddemo/ui/     # HomeFragment / TasksFragment / TaskAdapter / SettingsFragment
        ├── main/res/                             # layout / menu / drawable / values / values-night / values-en / mipmap
        └── pro/res/                              # pro 渠道覆盖 app_name
```

## 构建变体（4 个）

| 变体 | Gradle 任务 | APK 文件名 | applicationId | 版本名 | 签名 | 混淆 |
| --- | --- | --- | --- | --- | --- | --- |
| freeDebug | `assembleFreeDebug` | `app-free-debug.apk` | `com.kiram.builddemo.debug` | `1.0.0-free-debug` | debug | 否 |
| proDebug | `assembleProDebug` | `app-pro-debug.apk` | `com.kiram.builddemo.pro.debug` | `1.0.0-pro-debug` | debug | 否 |
| freeRelease | `assembleFreeRelease` | `app-free-release.apk` | `com.kiram.builddemo` | `1.0.0-free` | 示例 keystore | 是 |
| proRelease | `assembleProRelease` | `app-pro-release.apk` | `com.kiram.builddemo.pro` | `1.0.0-pro` | 示例 keystore | 是 |

- `assembleDebug` 会同时出 freeDebug + proDebug 两个 APK；`assembleRelease` 出两个 release APK；`assembleFreeDebug` 只出 free 的 debug 包。
- release 包用示例 keystore 签名，所以每次在 Actions 上重新构建出来的 release 包签名一致，可以直接覆盖安装升级；debug 包用的是 runner 临时生成的 debug 签名，**每次运行签名都不同，不能覆盖安装**（要先卸载旧的）。
- 想只出一个包、又能覆盖升级：用 `assembleFreeRelease` 或 `assembleProRelease`。

## 在「云构建」App 里构建

1. 把 `gh-builder-sample-android.zip` 保存到手机（不用解压）。
2. 打开云构建 → 底部「构建」→ 类型选「Android」。
3. 点「选择源码 zip」选这个 zip。
4. 参数保持默认即可：源码分支 `build-src`、Gradle 模块留空、Gradle 任务 `assembleDebug`、JDK 版本 `17`、其余留空。
5. 点「上传并开始构建」，等进度条走完。
6. 成功后到产物区下载 `android-apk`，解压后能看到 `app-free-debug.apk` 和 `app-pro-debug.apk`，点 APK 即可安装。

想跑单元测试：把「Gradle 任务」改成 `test`（或 `testFreeDebugUnitTest`），`build` 等价于「编译 + 跑测试 + 出包」。

## 在电脑上本地构建（可选）

需要 JDK 17 + Android SDK（platform 34、build-tools 34.0.0），并设置 `ANDROID_HOME`：

```bash
./gradlew assembleDebug        # 出两个 debug APK
./gradlew assembleFreeRelease  # 出一个 release APK（R8 + 示例签名）
./gradlew test                 # 跑 :core 的单元测试
```

产物位置：`app/build/outputs/apk/<渠道>/<类型>/app-<渠道>-<类型>.apk`。

## 改造成自己的 App 时改哪里

| 想改什么 | 改哪里 |
| --- | --- |
| 包名 | `app/build.gradle` 的 `namespace`、`applicationId`，以及 `app/src/main/java` 下的包路径（可用 Android Studio 的 Refactor → Rename） |
| 应用名 | `app/src/main/res/values/strings.xml` 的 `app_name`（英文在 `values-en`，pro 渠道在 `app/src/pro/res`） |
| 版本号 | `app/build.gradle` 的 `versionCode`（每次发版 +1）和 `versionName` |
| 渠道 / 包名后缀 | `app/build.gradle` 的 `productFlavors` |
| 启动图标 | `app/src/main/res/mipmap-*`、`drawable/ic_launcher_foreground.xml`、`values/colors.xml` 里的 `ic_launcher_bg` |
| 签名 | `app/build.gradle` 的 `signingConfigs.release`（换成自己的 keystore，口令别写进公开仓库） |
| 加权限 | `app/src/main/AndroidManifest.xml` 的 `<uses-permission>` |
| 加依赖 | `app/build.gradle` 的 `dependencies`（Google Maven / Maven Central 上的库都能自动下载） |
| 只用单模块 | 删掉 `settings.gradle` 里的 `include ':core'`、删掉 `dependencies` 里的 `project(':core')` 即可 |

## 注意

- `keystore/demo-release.jks` 是公开的示例签名（口令 `demobuild`），**只能用来演示**；换成自己的 App 时一定要换成你自己的 keystore，别让别人能用示例私钥给你的包签名。
- 不要把 `local.properties`、`build/`、`.gradle/` 打进源码 zip；`ANDROID_HOME` 由 GitHub Actions 的 runner 提供，不需要本地配置。
