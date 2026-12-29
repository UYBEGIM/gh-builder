# 我的个人主页

这个工程是用云构建 App 的「项目工坊」在手机上生成的，可以直接交给 GitHub Actions 编译：

- 默认分支源码放在构建仓库的 `build-src` 分支；
- 构建任务 `assembleDebug`，产物在 `app/build/outputs/apk/debug/`；
- 纯 Java + Android SDK 自带 API，没有 AndroidX 依赖，编译快。
