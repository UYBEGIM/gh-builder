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

【错误摘要】Gradle 任务失败：:app:compileDebugJavaWithJavac 原因：Execution failed for task ':app:compileDebugJavaWithJavac'. · > Compilation failed; see the compiler error output for details. 关键报错（14 条）：   · [36;1m# 云端兜底：① 同一 values 目录里重复定义的资源只留一处（防 Duplicate resources）② 漏定义的 @color/@string/@drawable/@layout 自动在 main/res 补占位（出问题也会继续，不拦构建）[0m   · /home/runner/work/gh-builder/gh-builder/app/src/main/java/com/example/myapp/MainActivity.java:83: error: cannot find symbol   · /home/runner/work/gh-builder/gh-builder/app/src/main/java/com/example/myapp/MainActivity.java:84: error: cannot find symbol   · /home/runner/work/gh-builder/gh-builder/app/src/main/java/com/example/myapp/MainActivity.java:85: error: cannot find symbol   · /home/runner/work/gh-builder/gh-builder/app/src/main/java/com/example/myapp/MainActivity.java:87: error: cannot find symbol   · /home/runner/work/gh-builder/gh-builder/app/src/main/java/com/example/myapp/MainActivity.java:475: error: cannot find symbol   · /home/runner/work/gh-builder/gh-builder/app/src/main/java/com/example/myapp/WeatherApi.java:285: error: cannot find symbol   · /home/runner/work/gh-builder/gh-builder/app/src/main/java/com/example/myapp/WeatherApi.java:288: error: cannot find symbol   · /home/runner/work/gh-builder/gh-builder/app/src/main/java/com/example/myapp/WeatherApi.java:291: error: cannot find symbol   · /home/runner/work/gh-builder/gh-builder/app/src/main/java/com/example/myapp/WeatherApi.java:294: error: cannot find symbol   … 还有 4 条 怎么处理：Java 代码编译不过：AI 写的代码和工程其它文件对不上（找不到类/方法/R.id 等）。点「✦ AI 自动修复并重新构建」，AI 会看着这段报错直接改文件再自动重跑。 ———— 日志末尾（已去掉时间戳和堆栈噪声，完整日志共 93377 字符）———— [36;1m  'KSBhcyBmOgogICAgICAgICAgICAgICAgZi53cml0ZSgnPD94bWwgdmVyc2lvbj0iMS4wIiBlbmNvZGluZz0idXRmLTgiPz5cbjxzaGFwZSB4bWxuczphbmRyb2lkPSJodHRwOi8vc2NoZW1hcy5hbmRyb2lkLmNvbS9hcGsvcmVzL2FuZHJvaWQiIGFuZHJvaWQ6c2hh' \[0m [36;1m  'cGU9InJlY3RhbmdsZSI+XG4gICAgPHNvbGlkIGFuZHJvaWQ6Y29sb3I9IiNGRkJEQkRCRCIvPlxuICAgIDxjb3JuZXJzIGFuZHJvaWQ6cmFkaXVzPSI0ZHAiLz5cbjwvc2hhcGU+XG4nKQogICAgICAgICAgICBwcmludCgiICArIGRyYXdhYmxlLyIgKyBubSkKICAg' \[0m [36;1m  'ICAgICBleGNlcHQgRXhjZXB0aW9uIGFzIGU6CiAgICAgICAgICAgIHByaW50KCJ3cml0ZSBkcmF3YWJsZSBmYWlsZWQ6IiwgZSkKICAgIGZvciBubSBpbiBzb3J0ZWQobmVlZFsibGF5b3V0Il0pOgogICAgICAgIGQgPSBvcy5wYXRoLmpvaW4ob3V0X3JkLCAibGF5' \[0m [36;1m  'b3V0IikKICAgICAgICBwID0gb3MucGF0aC5qb2luKGQsICIlcy54bWwiICUgbm0pCiAgICAgICAgaWYgb3MucGF0aC5leGlzdHMocCk6CiAgICAgICAgICAgIGNvbnRpbnVlCiAgICAgICAgdHJ5OgogICAgICAgICAgICBvcy5tYWtlZGlycyhkLCBleGlzdF9vaz1U' \[0m [36;1m  'cnVlKQogICAgICAgICAgICB3aXRoIG9wZW4ocCwgInciLCBlbmNvZGluZz0idXRmLTgiKSBhcyBmOgogICAgICAgICAgICAgICAgZi53cml0ZSgnPD94bWwgdmVyc2lvbj0iMS4wIiBlbmNvZGluZz0idXRmLTgiPz5cbjxMaW5lYXJMYXlvdXQgeG1sbnM6YW5kcm9p' \[0m [36;1m  'ZD0iaHR0cDovL3NjaGVtYXMuYW5kcm9pZC5jb20vYXBrL3Jlcy9hbmRyb2lkIiBhbmRyb2lkOmxheW91dF93aWR0aD0ibWF0Y2hfcGFyZW50IiBhbmRyb2lkOmxheW91dF9oZWlnaHQ9IndyYXBfY29udGVudCIgYW5kcm9pZDpvcmllbnRhdGlvbj0idmVydGljYWwi' \[0m [36;1m  'Lz5cbicpCiAgICAgICAgICAgIHByaW50KCIgICsgbGF5b3V0LyIgKyBubSkKICAgICAgICBleGNlcHQgRXhjZXB0aW9uIGFzIGU6CiAgICAgICAgICAgIHByaW50KCJ3cml0ZSBsYXlvdXQgZmFpbGVkOiIsIGUpCgp0cnk6CiAgICBtYWluKCkKZXhjZXB0IEV4Y2Vw' \[0m [36;1m  'dGlvbiBhcyBlOgogICAgcHJpbnQoIkFuZHJvaWQgcmVzb3VyY2UgcHJlLWNoZWNrIHNraXBwZWQ6IiwgZSkK' | base64 -d > /tmp/gh_rescheck.py[0m [36;1mpython3 /tmp/gh_rescheck.py || true[0m shell: /usr/bin/bash --noprofile --norc -e -o pipefail {0} env: JAVA_HOME: /opt/hostedtoolcache/Java_Temurin-Hotspot_jdk/17.0.21-2/x64 JAVA_HOME_17_X64: /opt/hostedtoolcache/Java_Temurin-Hotspot_jdk/17.0.21-2/x64 GRADLE_ACTION_ID: gradle/actions/setup-gradle GRADLE_USER_HOME: /home/runner/.gradle GRADLE_BUILD_ACTION_SETUP_COMPLETED: true GRADLE_BUILD_ACTION_CACHE_RESTORED: true DEVELOCITY_INJECTION_INIT_SCRIPT_NAME: gradle-actions.inject-develocity.init.gradle DEVELOCITY_INJECTION_CUSTOM_VALUE: gradle-actions GITHUB_DEPENDENCY_GRAPH_ENABLED: false Android resource pre-check OK: no missing @color/@string/@drawable/@layout. [36;1mset -e[0m [36;1m# 没有 Gradle 工程文件时跳过 Gradle（例如自写 bui
