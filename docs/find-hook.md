# 定位 hook 点（App 升级后用）

模块靠类名反射找工作：`io.github.jackwener.dsh.feature.conversation.ComposerKt`。
App 改版时这个类可能改名，用下面的步骤重新定位。

## 1. 拉 APK 出来

```bash
adb shell pm path io.github.jackwener.dsh
adb pull /data/app/.../base.apk dsh.apk
```

## 2. 找 Composer

```bash
# 方法一：字符串（快）
unzip -p dsh.apk 'classes*.dex' | strings | grep -i "ComposerKt"

# 方法二：dexdump（需 build-tools）
$ANDROID_HOME/build-tools/34.0.0/dexdump -f dsh.apk 2>/dev/null | grep -i composer | head
```

## 3. 找菜单数据

在 `ComposerKt` 里找持有 `List<...>` 且元素带 String 字段的方法。典型特征是：

- 方法名含 `Menu` / `Commands` / `Slash`
- 常量池里有 `menu_commands`、`cmd_permission_desc` 这类资源键
- 列表元素有 2~4 个 String 字段（title / description / icon）

## 4. 更稳的备选点

如果 Compose 内部 hook 不稳，改 hook 这两个之一：

- `io.github.jackwener.dsh.feature.conversation.ConversationController` 的 send 方法：
  在文本以 `/` 开头且不在命令表里时，把文案改写成 `/goal ...` 再交出去
- 或者干脆不碰 UI，只在 App 的 `send` 里拦一条自定义 slash，转发给引擎的 `commands/execute`

## 5. 验证 hook 是否生效

```bash
adb logcat -s LSPosed DshGoal
```

日志里应出现 `DshGoal: loaded into io.github.jackwener.dsh` 与 `menu item type: ...`。
