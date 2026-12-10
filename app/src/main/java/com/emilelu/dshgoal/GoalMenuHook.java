package com.emilelu.dshgoal;

import java.io.File;
import java.io.FileWriter;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * 往 DSH 聊天输入框的「+」/「/」菜单里加一条「目标」。
 *
 * <p>依据 DSH-Android 源码 Composer.kt：菜单由一串
 * {@code PrimitivesKt.MenuItem(label, onSelect, icon, description, ...)} 调用组成，
 * 都发生在同一个 {@code DMenu} composable 里。
 *
 * <p>做法：hook {@code MenuItem}，当它渲染到「自动化任务」这一项（菜单最后一项）时，
 * 在 after 阶段用**同一个 Composer** 再渲染一次我们自己的项。用 label 判断而不是计数，
 * 这样菜单排序变了也不会错位。
 *
 * <p>每一步都写 marker 文件，便于在真机上确认走到了哪一步；全部包 try/catch，
 * 模块出问题只留日志，不拖垮 App。
 */
public final class GoalMenuHook implements IXposedHookLoadPackage {

    private static final String TAG = "DshGoal: ";
    private static final String PKG = "io.github.jackwener.dsh";
    private static final String PKT = "io.github.jackwener.dsh.core.designsystem.PrimitivesKt";
    private static final String F0 = "kotlin.jvm.functions.Function0";

    /** 触发插入的锚点项（菜单最后一项）。 */
    private static final String ANCHOR_LABEL = "自动化任务";
    /** 我们自己的项。 */
    private static final String GOAL_LABEL = "目标";
    private static final String GOAL_DESC = "设置或查看本次会话的长期目标";
    /** R.drawable.dsw_goal_outline —— App 资源里已存在。 */
    private static final int GOAL_ICON = 0x7f07009c;

    private static ClassLoader loader;
    /** 每个 Composer 只插一次，避免重组时重复。 */
    private static final java.util.Map<Object, Boolean> INSERTED =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    /** 最近一次 composition 的 ComposerState（由 DMenu lambda 捕获）。 */
    private static volatile Object composerState;
    private static boolean invokingOurselves;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!PKG.equals(lpparam.packageName)) return;
        loader = lpparam.classLoader;
        marker("loaded into " + lpparam.packageName);
        try {
            hookMenuItem();
        } catch (Throwable t) {
            marker("MenuItem hook failed: " + t);
        }
        try {
            hookDMenu();
        } catch (Throwable t) {
            marker("DMenu hook failed: " + t);
        }
    }

    private void hookMenuItem() throws Exception {
        Class<?> pkt = Class.forName(PKT, false, loader);
        Method[] methods = pkt.getDeclaredMethods();
        for (Method m : methods) {
            if (!"MenuItem".equals(m.getName())) continue;
            if (m.getParameterTypes().length != 11) continue;
            marker("hooking MenuItem " + m.getParameterTypes()[0] + " …");
            XposedBridge.hookMethod(m, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam p) {
                    if (invokingOurselves) return;
                    try {
                        Object label = p.args[0];
                        if (!ANCHOR_LABEL.equals(String.valueOf(label))) return;
                        Object composer = p.args[8];
                        if (composer == null) {
                            marker("composer null; skip");
                            return;
                        }
                        if (INSERTED.containsKey(composer)) return;
                        INSERTED.put(composer, Boolean.TRUE);
                        invokingOurselves = true;
                        marker("inserting goal item");
                        XposedHelpers.callStaticMethod(pkt, "MenuItem",
                                GOAL_LABEL,
                                goalAction(),
                                Integer.valueOf(GOAL_ICON),
                                GOAL_DESC,
                                Boolean.FALSE, Boolean.FALSE, Boolean.FALSE,
                                null,
                                composer,
                                0,
                                0xf0);
                        marker("inserted");
                    } catch (Throwable t) {
                        marker("insert failed: " + t);
                    } finally {
                        invokingOurselves = false;
                    }
                }
            });
            return;
        }
        marker("MenuItem(int) not found");
    }

    /** DMenu 的第一个参数就是 ComposerState，存下来给点击用。 */
    private void hookDMenu() throws Exception {
        Class<?> ck = Class.forName("io.github.jackwener.dsh.feature.conversation.ComposerKt", false, loader);
        for (Method m : ck.getDeclaredMethods()) {
            if (!m.getName().startsWith("Composer$lambda")) continue;
            Class<?>[] ps = m.getParameterTypes();
            if (ps.length < 2) continue;
            if (!ps[0].getName().endsWith("ComposerState")) continue;
            XposedBridge.hookMethod(m, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam p) {
                    if (p.args[0] != null) composerState = p.args[0];
                }
            });
            marker("hooked DMenu lambda for state: " + m.getName());
            return;
        }
        marker("DMenu lambda not found");
    }

    /** 点击「目标」：调用 ComposerState.setText("/goal ")。 */
    private Object goalAction() throws Exception {
        Class<?> f0 = Class.forName(F0, false, loader);
        return Proxy.newProxyInstance(loader, new Class<?>[]{f0}, (proxy, method, args) -> {
            if ("invoke".equals(method.getName())) {
                try {
                    Object state = composerState;
                    if (state != null) {
                        XposedHelpers.callMethod(state, "setText", "/goal ");
                        marker("set draft to /goal");
                    } else {
                        marker("click: state not captured yet");
                    }
                } catch (Throwable t) {
                    marker("setText failed: " + t);
                }
                return unit();
            }
            return null;
        });
    }

    /**
     * ComposerState 是 MenuItem 的兄弟参数，这里通过栈拿不到；
     * 先返回 null（点击只记录日志），等确认插入成功后再接上。
     */
    private Object lastComposerState() {
        return null;
    }

    /** kotlin.Unit.INSTANCE —— 模块编译时没有 Kotlin stdlib，只能反射拿。 */
    private Object unit() {
        try {
            Class<?> u = Class.forName("kotlin.Unit", false, loader);
            return u.getField("INSTANCE").get(null);
        } catch (Throwable t) {
            return null;
        }
    }

    static void marker(String line) {
        try {
            File dir = new File("/data/data/io.github.jackwener.dsh/cache");
            dir.mkdirs();
            FileWriter w = new FileWriter(new File(dir, "dshgoal_hook.log"), true);
            w.write(System.currentTimeMillis() + " " + line + "\n");
            w.close();
        } catch (Throwable ignored) {
        }
    }
}
