# AI 开发说明（给 AI 助手看的工程约定）

这个文件是给 AI 助手（DeepSeek / 豆包 / Kimi / ChatGPT / Claude 等）看的工程说明书；把云构建 App 里「复制 AI 提示词」得到的内容整段发给 AI 即可，它会自动带上本文件。

## 工程

- 应用名：我的应用
- 包名：com.example.myapp
- 类型：Android 原生 Java（`android.app.Activity`，没有 AndroidX / AppCompat / Material 依赖）
- 模块：只有 `:app`（模块路径 `app/`）
- compileSdk 34 · minSdk 24 · targetSdk 34
- 构建：GitHub Actions 的 `android.yml` 跑 `assembleDebug`，无需本地编译环境

## 目录

```
settings.gradle / build.gradle / gradle.properties      工程配置（一般不用改）
gradlew / gradle/wrapper/                              Gradle 8.7 包装器（禁止改）
app/build.gradle                                      app 模块配置（尽量不改）
app/src/main/AndroidManifest.xml                      清单：组件、权限、主题
app/src/main/java/com/example/myapp/   Java 源码（MainActivity 等）
app/src/main/res/layout/                              界面布局 XML
app/src/main/res/values/                              strings / colors / themes
app/src/main/res/drawable/                            图标与背景（XML 或 png）
需求.md                                              用户的需求
```

## 硬性约定

1. 只用 Android SDK 自带的 `android.*`、`java.*` API；不要引入 AndroidX、Material、第三方库。
2. Java 8 语法：不用 `var`、`record`、文本块；lambda 可以用，但匿名内部类最稳。
3. 不要改 `gradlew`、`gradle/wrapper/`、`settings.gradle` 里的仓库配置；不要改 `applicationId`（除非需求明确要求）。
4. 所有回调、解析、IO 都包 try/catch，判空，不能闪退。
5. 界面用中文；需要图标时写成 vector drawable（`res/drawable/*.xml`）。
6. 新增界面要记得在 `AndroidManifest.xml` 里注册 `<activity>`。
7. 要改/新增的文件都要给出完整内容，不要只给片段。

## 回复格式（App 会自动解析写回工程）

```
### 文件: app/src/main/java/com/example/myapp/MainActivity.java
```java
…完整代码…
```
```

- 每个文件一个 `### 文件: 相对路径` 小标题，紧跟一个代码块；
- 路径是工程根目录的相对路径（例如 `app/src/main/res/layout/activity_main.xml`）；
- 只列需要新增或修改的文件，未列出的文件保持不变；
- 代码块外的解释文字可写可不写，App 会忽略。

## 当前需求

【错误摘要】[36;1m# 云端兜底：① 同一 values 目录里重复定义的资源只留一处（防 Duplicate resources）② 漏定义的 @color/@string/@draw… 关键报错（3 条）：   · [36;1m# 云端兜底：① 同一 values 目录里重复定义的资源只留一处（防 Duplicate resources）② 漏定义的 @color/@string/@drawable/@layout 自动在 main/res 补占位（出问题也会继续，不拦构建）[0m   · > Task :app:writeDebugSigningConfigVersions   · Starting process 'Gradle build daemon'. Working directory: /home/runner/.gradle/daemon/9.9.4 Command: /usr/lib/jvm/temurin-17-jdk-amd64/bin/java --add-opens=java.base/java.lang=ALL-UNNAMED --add-opens=java.base/java.lan… 怎么处理：JDK 版本不匹配：Java 版本选 17（默认），或让 AI 去掉高版本 Java 语法。 ———— 日志末尾（已去掉时间戳和堆栈噪声，完整日志共 96436 字符）———— [36;1myes | "${ANDROID_HOME:-/usr/local/lib/android/sdk}/cmdline-tools/latest/bin/sdkmanager" --licenses >/dev/null 2>&1 || true[0m [36;1mset +e[0m [36;1m$GRADLE_CMD "$TASK_ARG" --stacktrace --no-daemon --console=plain 2>&1 | tee /tmp/gradle.log[0m [36;1mRC=${PIPESTATUS[0]}[0m [36;1mset -e[0m [36;1mecho "gradle exit code: $RC"[0m [36;1mexit $RC[0m shell: /usr/bin/bash --noprofile --norc -e -o pipefail {0} env: JAVA_HOME: /opt/hostedtoolcache/Java_Temurin-Hotspot_jdk/17.0.21-2/x64 JAVA_HOME_17_X64: /opt/hostedtoolcache/Java_Temurin-Hotspot_jdk/17.0.21-2/x64 GRADLE_ACTION_ID: gradle/actions/setup-gradle GRADLE_USER_HOME: /home/runner/.gradle GRADLE_BUILD_ACTION_SETUP_COMPLETED: true GRADLE_BUILD_ACTION_CACHE_RESTORED: true DEVELOCITY_INJECTION_INIT_SCRIPT_NAME: gradle-actions.inject-develocity.init.gradle DEVELOCITY_INJECTION_CUSTOM_VALUE: gradle-actions GITHUB_DEPENDENCY_GRAPH_ENABLED: false MODULE: TASK: assembleDebug Gradle task: assembleDebug yes: standard output: Broken pipe To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/8.7/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation. Daemon will be stopped at the end of the build > Task :app:preBuild UP-TO-DATE > Task :app:preDebugBuild UP-TO-DATE > Task :app:mergeDebugNativeDebugMetadata NO-SOURCE > Task :app:javaPreCompileDebug FROM-CACHE > Task :app:checkDebugAarMetadata > Task :app:generateDebugResValues FROM-CACHE > Task :app:mapDebugSourceSetPaths > Task :app:generateDebugResources > Task :app:createDebugCompatibleScreenManifests > Task :app:extractDeepLinksDebug FROM-CACHE > Task :app:processDebugMainManifest > Task :app:mergeDebugResources > Task :app:processDebugManifest > Task :app:mergeDebugShaders > Task :app:compileDebugShaders NO-SOURCE > Task :app:generateDebugAssets UP-TO-DATE > Task :app:mergeDebugAssets > Task :app:compressDebugAssets FROM-CACHE > Task :app:processDebugManifestForPackage > Task :app:desugarDebugFileDependencies FROM-CACHE > Task :app:processDebugJavaRes NO-SOURCE > Task :app:mergeDebugStartupProfile > Task :app:checkDebugDuplicateClasses > Task :app:mergeDebugJniLibFolders > Task :app:mergeExtDexDebug FROM-CACHE > Task :app:mergeLibDexDebug FROM-CACHE > Task :app:mergeDebugNativeLibs NO-SOURCE > Task :app:stripDebugDebugSymbols NO-SOURCE > Task :app:mergeDebugJavaResource > Task :app:processDebugResources > Task :app:validateSigningDebug > Task :app:compileDebugJavaWithJavac Note: Some input files use or override a deprecated API. Note: Recompile with -Xlint:deprecation for details. > Task :app:dexBuilderDebug > Task :app:mergeDebugGlobalSynthetics FROM-CACHE > Task :app:writeDebugAppMetadata > Task :app:writeDebugSigningConfigVersions > Task :app:mergeProjectDexDebug > Task :app:packageDebug > Task :app:createDebugApkListingFileRedirect > Task :app:assembleDebug BUILD SUCCESSFUL in 14s 31 actionable tasks: 23 executed, 8 from cache gradle exit code: 0 [36;1mset -e[0m [36;1mrm -rf /tmp/artifacts && mkdir -p /tmp/artifacts[0m [36;1m# 1) 标准 Gradle 输出：**/build/outputs/apk/**/*.apk[0m [36;1mfind . -type f -path "*/build/outputs/apk/*" -name "*.apk" -exec cp --parents {} /tmp/artifacts/ \; 2>/dev/null || true[0m [36;1m# 2) 自定义产物路径（文件或目录），例如自写 build.sh 的输出[0m [36;1mif [ -n "$EXTRA_PATH" ] && [ -e "$EXTRA_PATH" ]; then[0m [36
