# DSH 目标菜单注入（LSPosed 模块）

把 `/goal` 加进 DSH-Android 聊天输入框的 `/` 菜单，并在输入框上方显示当前目标状态条。

## 背景

DSH-Android 的 `/` 菜单是 App 内一张**写死的** Compose 列表（权限 / 会话模式 / 模型 / 新会话 / 轨迹 / 自动化任务），
不读引擎的 `commands/list`，也不把未知斜杠命令转发给 `commands/execute`。
所以纯插件做不出菜单项 —— 只能 hook App。

引擎侧已经有兜底：直接发 `/goal xxx` 会被 `agent/pre-step` 拦下并执行。这个模块只是把它"做进 UI"。

## 原理

- 入口 `assets/xposed_init` → `com.emilelu.dshgoal.DshGoalHook`
- `IXposedHookLoadPackage` 只对 `io.github.jackwener.dsh` 生效
- 在 `Application.attach` 后延迟注入，hook 输入框的菜单数据源

## 构建

需要 JDK 17 + Android SDK（platform-34 / build-tools 34）。

```bash
./gradlew assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

没装 Gradle 也可以直接用脚本（本仓库自带的 `build.sh` 走 aapt2 + javac + d8 + apksigner）：

```bash
SDK=~/dshbuild/sdk JAVA_HOME=~/dshbuild/jdk-17.0.13+11/Contents/Home ./build.sh
```

## 安装

1. LSPosed 里启用本模块，作用域勾选 **DSH**
2. 强制停止 DSH 再打开
3. 输入框里打 `/`，菜单应多出「目标」一项

## 状态

`hook` 目标：`io.github.jackwener.dsh.feature.conversation.ComposerKt`。
如果 App 版本变了导致类名/方法签名变化，需要重新定位（见 `docs/find-hook.md`）。
