package hu.reelstop;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;
import android.widget.Toast;

public class BlockerService extends AccessibilityService {
    private final Gate gate = new Gate();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable scan = this::scanNow;
    private boolean scanPending = false;
    private long lastBlock = 0;
    private int repeats = 0;
    private String current = "";

    private View cover;
    private int coverTop, coverBottom;

    private void showCover(Rules.Snapshot s) {
        int h = getResources().getDisplayMetrics().heightPixels;
        int top = s.actionBarBottom > 0 && s.actionBarBottom < h / 4 ? s.actionBarBottom : (int) (h * 0.11);
        int bottom = s.tabBarTop > h / 2 ? s.tabBarTop : (int) (h * 0.89);
        if (cover != null && top == coverTop && bottom == coverBottom) return;

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, bottom - top,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.OPAQUE);
        lp.gravity = Gravity.TOP;
        lp.y = top;
        WindowManager wm = getSystemService(WindowManager.class);
        if (cover == null) {
            TextView t = new TextView(this);
            t.setText("ReelStop\n\nA feed el van rejtve.");
            t.setTextSize(18);
            t.setGravity(Gravity.CENTER);
            t.setBackgroundColor(Color.BLACK);
            t.setTextColor(Color.GRAY);
            t.setClickable(true);
            cover = t;
            wm.addView(cover, lp);
        } else {
            wm.updateViewLayout(cover, lp);
        }
        coverTop = top;
        coverBottom = bottom;
    }

    private void hideCover() {
        if (cover == null) return;
        getSystemService(WindowManager.class).removeView(cover);
        cover = null;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        handler.removeCallbacks(scan);
        hideCover();
        return false;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getPackageName() == null) return;
        String pkg = e.getPackageName().toString();
        long now = SystemClock.uptimeMillis();

        if (e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            // Billentyűzet és rendszerfelület nem számít appváltásnak.
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root != null && root.getPackageName() != null) {
                current = root.getPackageName().toString();
                gate.onForeground(current, now);
                if (!current.equals(Rules.IG) && !current.equals(getPackageName())) hideCover();
            }
        }
        if (!pkg.equals(current) || !Rules.isWatched(pkg)) return;

        if (e.getEventType() == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            AccessibilityNodeInfo src = e.getSource();
            if (src != null) {
                Rect r = new Rect();
                src.getBoundsInScreen(r);
                int h = getResources().getDisplayMetrics().heightPixels;
                if (r.height() > h * 0.75 && gate.onPagerScroll(e.getFromIndex(), e.getScrollDeltaY(), now)) {
                    block(pkg, null);
                    return;
                }
            }
        }
        // Legfeljebb 150 ms-onként olvassuk végig a képernyőt.
        if (!scanPending) {
            scanPending = true;
            handler.postDelayed(scan, 150);
        }
    }

    private void scanNow() {
        scanPending = false;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || root.getPackageName() == null) return;
        String pkg = root.getPackageName().toString();
        if (pkg.equals(getPackageName())) return; // a saját takarónk
        if (!pkg.equals(Rules.IG)) hideCover();
        if (!Rules.isWatched(pkg)) return;

        Rules.Snapshot s = new Rules.Snapshot();
        collect(root, s, new int[]{0}, getResources().getDisplayMetrics().heightPixels);
        Rules.Screen screen = Rules.classify(pkg, s);

        SharedPreferences p = getSharedPreferences("app", MODE_PRIVATE);
        if (p.getBoolean("diag", false)) {
            // Csak azonosítók: üzenetek szövege nem kerül a naplóba.
            String line = pkg + " " + screen + " " + s.ids + " sel=" + s.selected + "\n";
            String log = p.getString("log", "");
            if (!log.contains(line)) {
                log = log + line;
                if (log.length() > 20000) log = log.substring(log.length() - 20000);
                p.edit().putString("log", log).apply();
            }
        }

        if (Rules.hideFeed(pkg, s)) {
            showCover(s);
            // Amíg takarunk, rendszeresen ellenőrizzük, hogy még a feeden vagyunk-e.
            if (!scanPending) {
                scanPending = true;
                handler.postDelayed(scan, 500);
            }
        } else {
            hideCover();
        }

        if (gate.onScreen(pkg, screen, s.url, SystemClock.uptimeMillis())) block(pkg, root);
    }

    private void collect(AccessibilityNodeInfo n, Rules.Snapshot s, int[] count, int height) {
        if (n == null || count[0]++ > 1500 || !n.isVisibleToUser()) return;
        String id = n.getViewIdResourceName();
        if (id != null) {
            String shortId = id.substring(id.indexOf('/') + 1);
            s.ids.add(shortId);
            if ((shortId.equals("url_bar") || shortId.equals("location_bar_edit_text"))
                    && n.getText() != null && !n.isFocused()) {
                s.url = n.getText().toString();
            }
        }
        Rect r = new Rect();
        n.getBoundsInScreen(r);
        if (id != null) {
            if (id.endsWith("/feed_tab") || id.endsWith("/search_tab")) {
                boolean sel = n.isSelected();
                for (int i = 0; i < n.getChildCount(); i++) {
                    AccessibilityNodeInfo c = n.getChild(i);
                    if (c != null && c.isSelected()) sel = true;
                }
                if (sel) s.selected.add(id.substring(id.indexOf('/') + 1));
            }
            if (id.endsWith("/tab_bar")) s.tabBarTop = r.top;
            if (id.endsWith("/action_bar_container")) s.actionBarBottom = r.bottom;
            if (id.endsWith("/action_bar_search_edit_text") && n.isFocused()) s.searching = true;
        }
        for (CharSequence c : new CharSequence[]{n.getText(), n.getContentDescription()}) {
            if (c == null || c.length() > 60) continue;
            String label = c.toString().trim().toLowerCase();
            s.labels.add(label);
            if (r.top < height * 0.15) s.topLabels.add(label);
        }
        for (int i = 0; i < n.getChildCount(); i++) collect(n.getChild(i), s, count, height);
    }

    private void block(String pkg, AccessibilityNodeInfo root) {
        long now = SystemClock.uptimeMillis();
        if (now - lastBlock < 900) return;
        repeats = now - lastBlock < 3000 ? repeats + 1 : 0;
        lastBlock = now;

        if (repeats >= 3) {
            performGlobalAction(GLOBAL_ACTION_HOME);
            repeats = 0;
        } else if (!(Rules.isTikTok(pkg) && root != null && openInbox(root))) {
            performGlobalAction(GLOBAL_ACTION_BACK);
        }
        Toast.makeText(this, "ReelStop: letiltva", Toast.LENGTH_SHORT).show();
    }

    /** TikTok főoldalról az üzenetekhez ugrunk, hogy a küldött videók elérhetők maradjanak. */
    private boolean openInbox(AccessibilityNodeInfo root) {
        for (String name : new String[]{"Inbox", "Beérkezett", "Üzenetek"}) {
            for (AccessibilityNodeInfo n : root.findAccessibilityNodeInfosByText(name)) {
                for (AccessibilityNodeInfo c = n; c != null; c = c.getParent()) {
                    if (c.isClickable()) return c.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                }
            }
        }
        return false;
    }

    @Override
    public void onInterrupt() { }
}
