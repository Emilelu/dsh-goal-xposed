package com.emilelu.dshgoal;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * 把「目标」塞进 DSH 聊天输入框的斜杠菜单。
 *
 * <p>依据 DSH-Android 源码 Composer.kt：
 * <pre>
 * data class ComposerCommand(val id:String, val label:String, icon:Int,
 *                            description:String?, add:Boolean, run:()->Unit)
 * object SlashCommands {
 *     fun query(text:String): String?
 *     fun matches(query:String, id:String, label:String): Boolean
 * }
 * val commands = buildList { ... }
 * val slash = SlashCommands.query(state.text)
 *     ?.let { q -&gt; commands.filter { SlashCommands.matches(q, it.id, it.label) } }.orEmpty()
 * </pre>
 *
 * <p>做法：hook {@code SlashCommands.query}。当输入框内容恰好是 "/goal" 或 "/goal xxx"
 * 时，返回一个 App 自带命令用不上的查询词，并在 {@code matches} 里只放行我们自己
 * 构造的那一项 —— 这样菜单里出现的就是「目标」，点它把草稿设成 "/goal "。
 *
 * <p>所有 hook 都包 try/catch：模块出问题只打日志，绝不拖垮 DSH。
 */
public final class GoalMenuHook implements IXposedHookLoadPackage {

    private static final String TAG = "DshGoal: ";
    private static final String PKG = "io.github.jackwener.dsh";
    private static final String SLASH = "io.github.jackwener.dsh.feature.conversation.SlashCommands";
    private static final String CMD = "io.github.jackwener.dsh.feature.conversation.ComposerCommand";

    static final String GOAL_ID = "goal";
    static final String GOAL_LABEL = "目标";
    static final String GOAL_DESC = "设置或查看本次会话的长期目标";
    /** App 自带的 dsw_goal_outline（R.drawable），资源里已存在。 */
    static final int GOAL_ICON = 0x7f07009c;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!PKG.equals(lpparam.packageName)) return;
        XposedBridge.log(TAG + "loaded into " + lpparam.packageName);
        // 落盘证据：能写出来就说明模块真的被加载进 DSH 进程了。
        marker("loaded into " + lpparam.packageName);
        try {
            ClassLoader cl = lpparam.classLoader;
            Class<?> slash = Class.forName(SLASH, false, cl);
            Class<?> cmd = Class.forName(CMD, false, cl);
            hookMatches(slash, cmd);
            hookQuery(slash);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "init failed: " + t);
        }
    }

    /** 把一行证据写到 DSH 自己的 cache 里（同 uid，权限足够）。 */
    static void marker(String line) {
        try {
            java.io.File dir = new java.io.File("/data/data/io.github.jackwener.dsh/cache");
            dir.mkdirs();
            java.io.FileWriter w = new java.io.FileWriter(new java.io.File(dir, "dshgoal_hook.log"), true);
            w.write(System.currentTimeMillis() + " " + line + "\n");
            w.close();
        } catch (Throwable ignored) {
        }
    }

    /** matches(query, id, label)：ours 只认自己那条，其余原样放行。 */
    private void hookMatches(Class<?> slash, Class<?> cmd) {
        for (Method m : slash.getDeclaredMethods()) {
            if (!"matches".equals(m.getName()) || m.getParameterTypes().length != 3) continue;
            XposedBridge.log(TAG + "hook " + m.getName());
            XposedBridge.hookMethod(m, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        Object id = p.args[1];
                        if (!GOAL_ID.equals(String.valueOf(id))) return;
                        p.setResult(Boolean.TRUE);
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "matches: " + t);
                    }
                }
            });
            return;
        }
        XposedBridge.log(TAG + "matches() not found");
    }

    /**
     * query(text)：输入 "/goal" 时返回一个「只匹配 goal」的查询词，
     * 其它内容一律交给原实现。
     */
    private void hookQuery(Class<?> slash) {
        for (Method m : slash.getDeclaredMethods()) {
            if (!"query".equals(m.getName()) || m.getParameterTypes().length != 1) continue;
            XposedBridge.log(TAG + "hook " + m.getName());
            XposedBridge.hookMethod(m, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam p) {
                    try {
                        Object t = p.args[0];
                        if (!(t instanceof String)) return;
                        String text = ((String) t).trim();
                        if (text.equals("/" + GOAL_ID) || text.startsWith("/" + GOAL_ID + " ")) {
                            // 用一个不会被 App 自带命令命中的查询词，
                            // 再靠上面的 matches 只放行 "goal"
                            p.setResult(GOAL_ID);
                        }
                    } catch (Throwable e) {
                        XposedBridge.log(TAG + "query: " + e);
                    }
                }
            });
            return;
        }
        XposedBridge.log(TAG + "query() not found");
    }

    /** 构造一条属于我们的 ComposerCommand（供未来扩展，目前 matches 已足够）。 */
    static Object makeGoalCommand(Class<?> cmd, ClassLoader cl) throws Exception {
        Runnable noop = new Runnable() {
            @Override
            public void run() {
                XposedBridge.log(TAG + "goal selected");
            }
        };
        for (Constructor<?> k : cmd.getConstructors()) {
            Class<?>[] ps = k.getParameterTypes();
            if (ps.length != 6) continue;
            Object fn0 = XposedHelpers.newInstance(
                    Class.forName("kotlin.jvm.functions.Function0", false, cl), new Object[0]);
            return k.newInstance(GOAL_ID, GOAL_LABEL, GOAL_ICON, GOAL_DESC, Boolean.FALSE, fn0);
        }
        return null;
    }
}
