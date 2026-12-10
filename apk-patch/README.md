# apk-patch：把「目标」做进 DSH-Android 的 `/` 菜单

> 为什么不是 Xposed 模块：这台设备上 **Zygisk 不注入 DSH 进程**
> （进程里连 `zygisk/arm64-v8a.so` 映射都没有，而日历等普通应用有 6 处；
>  把 DSH 从 KernelSU allowlist 移除并 `ksud soft-reboot` 后仍为 0）。
> 没有 Zygisk 就没有 LSPosed，模块再正确也没有机会执行。
> 所以改用「重打包 APK」：本目录是那套补丁。

## 前置

- 反编译出来的 `dshsm/` 目录（`apktool d -f -o dshsm base.apk`）
- JDK 17 + Android SDK build-tools 34（`apktool b` 与 `zipalign`/`apksigner`）

## 一条命令

```bash
python3 patch.py dshsm          # 注入 ComposerKt + 拷三个类到 classes4
apktool b dshsm -o dsh-patched.apk
zipalign -f -p 4 dsh-patched.apk dsh-aligned.apk
apksigner sign --ks release.keystore --out dsh-signed.apk dsh-aligned.apk
adb install -r dsh-signed.apk   # 数据不丢（本机实测可跨签名覆盖）
```

## 三条硬约束（都踩过）

1. **classes3 不能加字符串**。它已有 66021 条字符串，超过 `const-string` 的 16 位索引；
   一旦新增字面量，apktool 会报 `Unsigned short value out of range: 65539`。
   因此文案与回调类全部放 `classes4.dex`，`classes3` 只加类型/字段引用。
2. **range 调用只能用 v0..v15**。`MenuItem` 是 `invoke-static/range {v4..v14}`；
   `.locals 17` 下 `p13` 映射成 v30，必须先 `move-object/from16 v12, p13`。
3. **`<meta-data>` 必须在 `<application>` 内部**（这条是给 Xposed 模块的，一并记下）。

## 注入结果

- 菜单新增一项：标题「目标」，描述「设置或查看本次会话的长期目标」，图标复用 `dsw_goal_outline`
- 点击后：`ComposerState.text = "/goal "` 并把焦点请求 +1（弹出键盘）
- 随后的执行由引擎侧 `dsh-goal-dsh` 插件的 `agent/pre-step` 兜底完成
