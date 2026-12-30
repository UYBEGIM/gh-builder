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

做一个天气展示 App，显示当前天气和未来几天
