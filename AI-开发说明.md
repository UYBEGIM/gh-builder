# AI 开发说明（给 AI 助手看的工程约定）

这个文件是给 AI 助手（DeepSeek / 豆包 / Kimi / ChatGPT / Claude 等）看的工程说明书；把云构建 App 里「复制 AI 提示词」得到的内容整段发给 AI 即可，它会自动带上本文件。

## 工程

- 应用名：死了吗
- 包名：com.alive.checkin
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
app/src/main/java/com/alive/checkin/   Java 源码（MainActivity 等）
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
### 文件: app/src/main/java/com/alive/checkin/MainActivity.java
```java
…完整代码…
```
```

- 每个文件一个 `### 文件: 相对路径` 小标题，紧跟一个代码块；
- 路径是工程根目录的相对路径（例如 `app/src/main/res/layout/activity_main.xml`）；
- 只列需要新增或修改的文件，未列出的文件保持不变；
- 代码块外的解释文字可写可不写，App 会忽略。

## 当前需求

一款「活着打卡」应用：用户每天点一下「我还活着」，用来告诉亲友自己一切正常。

核心功能：1) 首页一个超大打卡按钮，点击即记录本次打卡时间，返回首页时，首页会显示距离上次打卡已经过去多久，并实时刷新计时；2) 打卡记录以列表展示历史，支持补卡和备注；3) 设置紧急联系人（姓名+手机号，可多个）与超时阈值（如 24/48/72 小时）；4) 超过阈值未打卡，则由系统发送预警短信给紧急联系人，并弹出本地提醒通知；5) 可导出打卡记录为文本，支持清空重置。

界面：单色深色主题，底部三个 Tab（打卡 / 记录 / 设置），大字号、大按钮，适老化设计，操作尽量三步内完成。

系统能力：AlarmManager + BroadcastReceiver 定时检查是否超时，用 WorkManager 兜底执行；NotificationManager 发送提醒通知，需通知权限；SmsManager 发送短信，需 SEND_SMS 权限；使用原生 SQLite/Room 保存打卡与联系人数据；使用 SharedPreferences 保存阈值配置；处理开机广播与省电白名单提示，确保定时任务可以触发。全部数据保存在本地，无需联网，也无需注册账号。
