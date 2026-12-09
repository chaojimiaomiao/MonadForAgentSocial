package com.example.autoclickhelper.bili;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** B站图文发布，独立流程，不影响 AutoClicker 原有逻辑 */
public class BiliPublisher {

    private static final String PKG = "tv.danmaku.bili";
    private static final long TAP_GAP   = 1000;   // 选图连点间隔（每次点击间隔1秒，避免选中动画没完成导致漏选）
    private static final long PAGE_WAIT = 12000;  // 编辑页/发布页加载等待
    private static final float TAB_X = 0.846f, TAB_Y = 0.130f;   // "照片"tab
    private static final float NEXT_X = 0.870f, NEXT_Y = 0.075f; // 右上"下一步"
    private static final float DECL_X = 0.50f, DECL_Y = 0.52f;       // 发布页"创作声明"那一行
    private static final float RADIO_X = 0.093f, RADIO_Y = 0.388f;   // 弹窗第一个单选框"内容无需标注"
    private static final float DONE_X = 0.870f, DONE_Y = 0.280f;     // 弹窗右上角"确定"
    private static final float BRIEF_X = 0.50f, BRIEF_Y = 0.58f;    // 发布页"简介"那一行
    private static final float CONFIRM_X = 0.870f, CONFIRM_Y = 0.280f; // 简介弹窗右上角"确认"

    private final AccessibilityService svc;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final int w, h;

    public BiliPublisher(AccessibilityService svc) {
        this.svc = svc;
        DisplayMetrics dm = svc.getResources().getDisplayMetrics();
        w = dm.widthPixels;
        h = dm.heightPixels;
    }

    public void start() {
        Intent it = svc.getPackageManager().getLaunchIntentForPackage(PKG);
        if (it == null) return;                       // 没装B站
        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        svc.startActivity(it);
        handler.postDelayed(this::step1, 5000);       // 等首页出来
    }

    private void step1() {                            // 第1步：底部红加号
        clickAt(563, 2273);
        handler.postDelayed(this::step2, 2500);
    }

    private void step2() {                            // 第2步：点"照片"tab
        if (!clickExact("照片")) clickAt(TAB_X * w, TAB_Y * h);
        handler.postDelayed(this::step3, 2000);
    }

    private void step3() {                            // 第3步：前5个白色加号
        List<float[]> pts = new ArrayList<>();
        pts.add(new float[]{296, 496});
        pts.add(new float[]{668, 489});
        pts.add(new float[]{1016, 477});
        pts.add(new float[]{290, 850});
        pts.add(new float[]{656, 824});
        clickSeq(pts, 0);
    }

    private void clickSeq(List<float[]> pts, int i) {
        if (i >= pts.size()) {
            handler.postDelayed(this::step35, 2000);
            return;
        }
        clickAt(pts.get(i)[0], pts.get(i)[1]);
        handler.postDelayed(() -> clickSeq(pts, i + 1), TAP_GAP);
    }

    private void step35() {                           // 第3.5步：去编辑（有就点，没有跳过）
        clickExact("去编辑");
        handler.postDelayed(this::step4, PAGE_WAIT);
    }

    private void step4() {                            // 第4步：右上"下一步"
        if (!clickExact("下一步")) clickAt(NEXT_X * w, NEXT_Y * h);
        handler.postDelayed(this::step45, PAGE_WAIT);
    }

    private void step45() {                           // 第4.5步：点发布页的"创作声明"，弹出选择框
        if (!clickContains("创作声明")) clickAt(DECL_X * w, DECL_Y * h);
        handler.postDelayed(this::step46, 2000);
    }

    private void step46() {                           // 选择"内容无需标注"
        if (!isCheckedByText("内容无需标注") && !clickContains("内容无需标注")) {
            clickAt(442, 1116);        // 节点找不到时按坐标兜底
        }
        handler.postDelayed(this::step47, 1200);
    }

    private void step47() {                           // 弹窗右上角"确定"
        if (!clickExact("确定")) clickAt(DONE_X * w, DONE_Y * h);
        handler.postDelayed(this::step48, 1500);
    }

    private void step48() {                           // 点"简介"这一行，焦点自动进入详情框
        if (!clickExact("简介")) clickAt(442, 1400);
        handler.postDelayed(this::step49, 1500);
    }

    private void step49() {                           // 把剪贴板内容填进详情框，再点弹窗右上"确认"
        fillClipboard();
        handler.postDelayed(() -> {
            if (!clickExact("确认")) clickAt(CONFIRM_X * w, CONFIRM_Y * h);
            handler.postDelayed(this::step5, 1500);   // 之后才填 SP 标题、发布
        }, 1500);
    }

    private void step5() {                            // 第5步：填标题，再点发布
        fillTitle();
        handler.postDelayed(() -> {
            if (!clickExact("发布")) clickAt(900, 2350);
        }, 3500);
    }

    /** 从 SP 取 rundown_title 填进发布页标题输入框（与企业公众号取同一来源） */
    private void fillTitle() {
        Toast.makeText(svc, "填写标题", Toast.LENGTH_SHORT).show();
        // 先点击标题输入框激活它
        clickAt(157, 723);
        handler.postDelayed(() -> {
            AccessibilityNodeInfo root = svc.getRootInActiveWindow();
            if (root == null) {
                Toast.makeText(svc, "root空", Toast.LENGTH_SHORT).show();
                return;
            }
            String title = svc.getSharedPreferences("AutoClickHelper", Context.MODE_PRIVATE)
                    .getString("rundown_title", "AI每日速览: " + getCurrentDate());

            List<AccessibilityNodeInfo> allNodes = new ArrayList<>();
            collectAllNodes(root, allNodes);
            AccessibilityNodeInfo target = null;
            for (AccessibilityNodeInfo node : allNodes) {
                if (!node.isEditable()) continue;
                Rect r = new Rect();
                node.getBoundsInScreen(r);
                if (r.width() <= 0 || r.height() <= 0) continue;
                if (node.isFocused()) {           // 优先当前获得焦点的输入框
                    target = node;
                    break;
                }
                if (target == null && r.top < h * 0.6f) {
                    target = node;                // 否则取页面上半部的第一个可编辑框（标题框）
                }
            }
            if (target != null) {
                // 只写入 SP 里的标题，不读取、不粘贴剪贴板
                Bundle arguments = new Bundle();
                arguments.putCharSequence(
                        AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, title);
                target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments);
                target.performAction(AccessibilityNodeInfo.ACTION_CLEAR_FOCUS);
            }
            root.recycle();
            // 收起键盘
            InputMethodManager imm = (InputMethodManager)
                    svc.getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.toggleSoftInput(InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
        }, 1500);
    }

    /** 取剪贴板文本填进当前焦点的输入框（简介弹窗） */
    private void fillClipboard() {
        ClipboardManager cm = (ClipboardManager) svc.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip() == null) return;
        ClipData clip = cm.getPrimaryClip();
        if (clip.getItemCount() == 0) return;
        CharSequence text = clip.getItemAt(0).coerceToText(svc);
        if (text == null || text.length() == 0) return;

        AccessibilityNodeInfo root = svc.getRootInActiveWindow();
        if (root == null) return;
        try {
            List<AccessibilityNodeInfo> all = new ArrayList<>();
            collectAllNodes(root, all);
            AccessibilityNodeInfo target = null;
            for (AccessibilityNodeInfo n : all) {
                if (!n.isEditable()) continue;
                if (n.isFocused()) { target = n; break; }   // 焦点所在的详情框
                if (target == null) target = n;             // 弹窗里通常只有一个输入框
            }
            if (target != null) {
                Bundle arguments = new Bundle();
                arguments.putCharSequence(
                        AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
                target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments);
            }
        } finally {
            root.recycle();
        }
    }

    private void collectAllNodes(AccessibilityNodeInfo root, List<AccessibilityNodeInfo> result) {
        if (root == null) return;
        result.add(root);
        for (int i = 0; i < root.getChildCount(); i++) {
            collectAllNodes(root.getChild(i), result);
        }
    }

    // ---------- 工具 ----------
    private void clickAt(float x, float y) {
        Path p = new Path();
        p.moveTo(x, y);
        GestureDescription g = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(p, 0, 100))
                .build();
        svc.dispatchGesture(g, null, null);
    }

    /** 精确匹配文字再点，避免"发布"误命中"发布视频"标题 */
    private boolean clickExact(String text) {
        AccessibilityNodeInfo root = svc.getRootInActiveWindow();
        if (root == null) return false;
        try {
            for (AccessibilityNodeInfo n : root.findAccessibilityNodeInfosByText(text)) {
                CharSequence t = n.getText();
                if (t == null || !t.toString().trim().equals(text)) continue;
                Rect r = new Rect();
                n.getBoundsInScreen(r);
                if (r.width() > 0 && r.height() > 0) {
                    clickAt(r.centerX(), r.centerY());
                    return true;
                }
            }
            return false;
        } finally {
            root.recycle();
        }
    }

    /** 文字包含匹配再点，兼容"创作声明（必填）"这类带后缀的文案 */
    private boolean clickContains(String text) {
        AccessibilityNodeInfo root = svc.getRootInActiveWindow();
        if (root == null) return false;
        try {
            for (AccessibilityNodeInfo n : root.findAccessibilityNodeInfosByText(text)) {
                CharSequence t = n.getText();
                if (t == null || !t.toString().contains(text)) continue;
                Rect r = new Rect();
                n.getBoundsInScreen(r);
                if (r.width() > 0 && r.height() > 0) {
                    clickAt(r.centerX(), r.centerY());
                    return true;
                }
            }
            return false;
        } finally {
            root.recycle();
        }
    }

    /** 判断"内容无需标注"这一行是否已被选中，已选就不再点，避免被点掉 */
    private boolean isCheckedByText(String text) {
        AccessibilityNodeInfo root = svc.getRootInActiveWindow();
        if (root == null) return false;
        try {
            for (AccessibilityNodeInfo n : root.findAccessibilityNodeInfosByText(text)) {
                CharSequence t = n.getText();
                if (t == null || !t.toString().trim().equals(text)) continue;
                AccessibilityNodeInfo cur = n;
                for (int i = 0; i < 4 && cur != null; i++) {   // 向上找可勾选的节点
                    if (cur.isCheckable()) return cur.isChecked();
                    cur = cur.getParent();
                }
                return false;
            }
            return false;
        } finally {
            root.recycle();
        }
    }

    private String getCurrentDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("M.d", Locale.getDefault());
        return sdf.format(new Date());
    }
}