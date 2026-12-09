package com.example.autoclickhelper.xhs;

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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 小红书图文发布，独立流程，不影响原有逻辑 */
public class XhsPublisher {

    private static final String PKG = "com.xingin.xhs";
    private static final long TAP_GAP = 1000;    // 选图连点间隔，避免选中动画未完成导致漏选
    private static final long PAGE_WAIT = 3000; // 页面加载等待

    private static final float PLUS_X = 0.50f, PLUS_Y = 0.98f;   // 首页底部红色加号
    private static final float ALBUM_X = 0.50f, ALBUM_Y = 0.600f; // 弹窗"从相册选择"
    private static final float NEXT_X = 0.833f, NEXT_Y = 0.963f;  // 选图页右下角"下一步(5)"
    private static final float EDIT_NEXT_X = 0.840f, EDIT_NEXT_Y = 0.964f; // 编辑页右下角"下一步"
    private static final float PUBLISH_X = 0.656f, PUBLISH_Y = 0.963f;     // 发布页"发布笔记"
    private static final float TITLE_X = 0.300f, TITLE_Y = 0.276f;        // 发布页"添加标题"兜底坐标
    private static final float BODY_X = 0.300f, BODY_Y = 0.314f;          // 发布页"添加正文"兜底坐标

    private final AccessibilityService svc;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final int w, h;

    public XhsPublisher(AccessibilityService svc) {
        this.svc = svc;
        DisplayMetrics dm = svc.getResources().getDisplayMetrics();
        w = dm.widthPixels;
        h = dm.heightPixels;
    }

    public void start() {
        Intent it = svc.getPackageManager().getLaunchIntentForPackage(PKG);
        if (it == null) return;                       // 没装小红书
        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        svc.startActivity(it);
        handler.postDelayed(this::step1, 5000);       // 等首页出来
    }

    private void step1() {                            // 第1步：底部红色加号
        clickAt(550, 2276);
        handler.postDelayed(this::step1_5, 2500);     // 等底部弹窗弹出
    }

    private void step1_5() {                          // 第1.5步：弹窗里点"从相册选择"
        if (!clickExact("从相册选择") && !clickContains("从相册选择")) {
            clickAt(ALBUM_X * w, ALBUM_Y * h);
        }
        handler.postDelayed(this::step2, 4000);       // 等相册页加载
    }

    private void step2() {                            // 第2步：勾选相册前五张图
        List<float[]> pts = new ArrayList<>();
        pts.add(new float[]{326, 447});
        pts.add(new float[]{684, 447});
        pts.add(new float[]{1000, 447});
        pts.add(new float[]{314, 800});
        pts.add(new float[]{660, 800});
        clickSeq(pts, 0);
    }

    private void clickSeq(List<float[]> pts, int i) {
        if (i >= pts.size()) {
            handler.postDelayed(this::step3, 2000);
            return;
        }
        clickAt(pts.get(i)[0], pts.get(i)[1]);
        handler.postDelayed(() -> clickSeq(pts, i + 1), TAP_GAP);
    }

    private void step3() {                            // 第3步：右下角"下一步(5)"
        if (!clickContains("下一步")) clickAt(816, 2238);
        handler.postDelayed(this::step4, PAGE_WAIT);
    }

    private void step4() {                            // 第4步：编辑页右下角"下一步"
        if (!hasText("发布笔记")) {                    // 已经是发布页就交给 step5
            if (!clickExact("下一步") && !clickContains("下一步")) {
                clickAt(EDIT_NEXT_X * w, EDIT_NEXT_Y * h);
            }
        }
        handler.postDelayed(this::step5, PAGE_WAIT);
    }

    private void step5() {                            // 第5步：发布页先填标题
        clickHint("添加标题", TITLE_X * w, TITLE_Y * h);
        handler.postDelayed(this::step5_1, 1500);
    }

    private void step5_1() {                          // 标题从 SP 取（与贴图号/B站同一来源）
        String title = svc.getSharedPreferences("AutoClickHelper", Context.MODE_PRIVATE)
                .getString("rundown_title", "AI每日速览: " + getCurrentDate());
        fillFocusedEditable(title);
        handler.postDelayed(this::step5_2, 1500);
    }

    private void step5_2() {                          // 点"添加正文"
        clickHint("添加正文", 377, 900);
        handler.postDelayed(this::step5_3, 1500);
    }

    private void step5_3() {                          // 正文用剪贴板内容粘贴
        fillFocusedEditable(readClipboard() + " #猫姬评级AI晚报 #AI圈每日爆炸新闻 #猫姬Agents");
        handler.postDelayed(this::step5_4, 1500);
    }

    private void step5_4() {                          // 收起输入法
        //hideKeyboard();
        handler.postDelayed(this::step5_5, 1500);
    }

    private void step5_5() {                          // 发布页"发布笔记"
        if (!clickExact("发布") && !clickContains("发布")) {
            clickAt(970, 196);
        }
    }

    /** 按 hint 文字定位输入框并点击，找不到时点兜底坐标 */
    private void clickHint(String hint, float fx, float fy) {
        AccessibilityNodeInfo root = svc.getRootInActiveWindow();
        if (root != null) {
            try {
                for (AccessibilityNodeInfo n : root.findAccessibilityNodeInfosByText(hint)) {
                    CharSequence t = n.getText();
                    CharSequence d = n.getContentDescription();
                    boolean match = (t != null && t.toString().contains(hint))
                            || (d != null && d.toString().contains(hint));
                    if (!match) continue;
                    Rect r = new Rect();
                    n.getBoundsInScreen(r);
                    if (r.width() > 0 && r.height() > 0) {
                        clickAt(r.centerX(), r.centerY());
                        return;
                    }
                }
            } finally {
                root.recycle();
            }
        }
        clickAt(fx, fy);
    }

    /** 把文字写进当前聚焦的可编辑框，没有聚焦时取页面上半部第一个 */
    private void fillFocusedEditable(String text) {
        if (text == null || text.length() == 0) return;
        AccessibilityNodeInfo root = svc.getRootInActiveWindow();
        if (root == null) return;
        try {
            List<AccessibilityNodeInfo> all = new ArrayList<>();
            collectAllNodes(root, all);
            AccessibilityNodeInfo target = null;
            for (AccessibilityNodeInfo n : all) {
                if (!n.isEditable()) continue;
                Rect r = new Rect();
                n.getBoundsInScreen(r);
                if (r.width() <= 0 || r.height() <= 0) continue;
                if (n.isFocused()) {         // 刚点过的输入框
                    target = n;
                    break;
                }
                if (target == null) target = n;
            }
            if (target != null) {
                Bundle args = new Bundle();
                args.putCharSequence(
                        AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
                target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
            }
        } finally {
            root.recycle();
        }
    }

    private String readClipboard() {
        ClipboardManager cm = (ClipboardManager) svc.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip() == null) return null;
        ClipData clip = cm.getPrimaryClip();
        if (clip.getItemCount() == 0) return null;
        CharSequence text = clip.getItemAt(0).coerceToText(svc);
        return text == null ? null : text.toString();
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager)
                svc.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.toggleSoftInput(InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
    }

    private String getCurrentDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("M.d", Locale.getDefault());
        return sdf.format(new Date());
    }

    // ---------- 工具 ----------
    private void collectAllNodes(AccessibilityNodeInfo root, List<AccessibilityNodeInfo> result) {
        if (root == null) return;
        result.add(root);
        for (int i = 0; i < root.getChildCount(); i++) {
            collectAllNodes(root.getChild(i), result);
        }
    }

    private void clickAt(float x, float y) {
        Path p = new Path();
        p.moveTo(x, y);
        GestureDescription g = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(p, 0, 100))
                .build();
        svc.dispatchGesture(g, null, null);
    }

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

    /** 当前页面是否存在包含该文字的节点 */
    private boolean hasText(String text) {
        AccessibilityNodeInfo root = svc.getRootInActiveWindow();
        if (root == null) return false;
        try {
            for (AccessibilityNodeInfo n : root.findAccessibilityNodeInfosByText(text)) {
                CharSequence t = n.getText();
                if (t != null && t.toString().contains(text)) return true;
            }
            return false;
        } finally {
            root.recycle();
        }
    }

    /** 文字包含匹配再点，兼容"下一步(5)"这类带计数的文案 */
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
}
