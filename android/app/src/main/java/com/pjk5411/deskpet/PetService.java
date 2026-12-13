package com.pjk5411.deskpet;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 다른 앱 위에 펫을 띄워 걷고 자고 먹고 매달리게 하는 포그라운드 서비스.
 */
public class PetService extends Service {

    public static final String ACTION_START = "com.pjk5411.deskpet.action.START";
    public static final String ACTION_STOP = "com.pjk5411.deskpet.action.STOP";
    public static final String ACTION_REFRESH = "com.pjk5411.deskpet.action.REFRESH";

    private static final String CHANNEL = "deskpet";
    private static final int NOTI_ID = 71;

    private static final int M_IDLE = 0;
    private static final int M_WALK = 1;
    private static final int M_SLEEP = 2;
    private static final int M_REST = 3;
    private static final int M_HAPPY = 4;
    private static final int M_EAT = 5;
    private static final int M_DRAG = 6;

    private WindowManager wm;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private final Map<String, Pet> pets = new LinkedHashMap<>();
    private final Map<String, Bitmap> bitmaps = new HashMap<>();

    private float density;
    private int screenW, screenH;
    private int petPx;
    private int groundY;
    private long lastTick;
    private boolean ticking;

    private TextView bubbleView;
    private WindowManager.LayoutParams bubbleLp;
    private final Runnable hideBubbleR = () -> hideBubble();

    private LinearLayout menuView;
    private WindowManager.LayoutParams menuLp;
    private Pet menuPet;
    private final Runnable hideMenuR = () -> hideMenu();

    /* =========================================================
       생명주기
       ========================================================= */
    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        density = getResources().getDisplayMetrics().density;
        measureScreen();
        petPx = Math.round(Prefs.sizeDp(this) * density);
        groundY = groundY(petPx);
        createChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_START : intent.getAction();

        if (ACTION_STOP.equals(action)) {
            stopSelf();
            return START_NOT_STICKY;
        }

        if (ACTION_REFRESH.equals(action) && !ticking) {
            stopSelf();
            return START_NOT_STICKY;
        }

        if (!Settings.canDrawOverlays(this)) {
            startForegroundSafely();
            Toast.makeText(this, "‘다른 앱 위에 표시’를 먼저 허용해 주세요.", Toast.LENGTH_LONG).show();
            stopSelf();
            return START_NOT_STICKY;
        }

        startForegroundSafely();
        Prefs.setRunning(this, true);
        syncPets();
        if (!ticking) {
            ticking = true;
            lastTick = 0;
            h.post(tick);
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        hideBubble();
        hideMenu();
        for (Pet p : new ArrayList<>(pets.values())) removePetView(p);
        pets.clear();
        clearBitmaps();
        Prefs.setRunning(this, false);
        ticking = false;
        super.onDestroy();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        measureScreen();
        groundY = groundY(petPx);
        for (Pet p : pets.values()) {
            p.x = clamp(p.x, 0, Math.max(0, screenW - p.size));
            p.y = groundY;
            p.lp.x = Math.round(p.x);
            p.lp.y = Math.round(p.y);
            safeUpdate(p);
        }
        hideMenu();
        hideBubble();
    }

    /* =========================================================
       화면 크기 / 좌표
       ========================================================= */
    private void measureScreen() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Rect b = wm.getCurrentWindowMetrics().getBounds();
                screenW = b.width();
                screenH = b.height();
            } else {
                DisplayMetrics dm = new DisplayMetrics();
                wm.getDefaultDisplay().getRealMetrics(dm);
                screenW = dm.widthPixels;
                screenH = dm.heightPixels;
            }
        } catch (Exception e) {
            DisplayMetrics dm = getResources().getDisplayMetrics();
            screenW = dm.widthPixels;
            screenH = dm.heightPixels;
        }
        if (screenW <= 0) screenW = 1080;
        if (screenH <= 0) screenH = 1920;
    }

    private int groundY(int size) {
        return Math.max(dp(90), screenH - size - dp(34));
    }

    private int dp(float v) { return Math.round(v * density); }

    private float clamp(float v, float a, float b) { return v < a ? a : (v > b ? b : v); }

    /* =========================================================
       펫 관리
       ========================================================= */
    private void syncPets() {
        int want = Math.round(Prefs.sizeDp(this) * density);
        if (want != petPx) {
            petPx = want;
            groundY = groundY(petPx);
            clearBitmaps();
            for (Pet p : pets.values()) {
                p.size = petPx;
                p.lp.width = petPx;
                p.lp.height = petPx;
                p.pose = null;
                setPose(p, poseForMode(p));
                p.x = clamp(p.x, 0, Math.max(0, screenW - petPx));
                p.y = groundY;
                safeUpdate(p);
            }
        }

        List<String> enabled = Prefs.enabledIds(this);
        for (String id : new ArrayList<>(pets.keySet())) {
            if (!enabled.contains(id)) {
                Pet p = pets.remove(id);
                if (p != null) removePetView(p);
            }
        }
        for (String id : enabled) {
            if (!pets.containsKey(id)) addPet(id);
        }

        hideMenu();
        updateNotification();

        if (pets.isEmpty()) {
            stopSelf();
        }
    }

    private void addPet(String id) {
        String[] meta = PetData.byId(id);
        Pet p = new Pet();
        p.id = id;
        p.name = meta[1];
        p.size = petPx;

        FrameLayout root = new FrameLayout(this);
        ImageView img = new ImageView(this);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(img, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        p.root = root;
        p.img = img;

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                p.size, p.size,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;

        int maxX = Math.max(0, screenW - p.size);
        p.x = rnd.nextInt(maxX + 1);
        p.y = groundY;
        lp.x = Math.round(p.x);
        lp.y = Math.round(p.y);
        p.lp = lp;

        p.facing = rnd.nextBoolean() ? 1 : -1;
        p.mode = M_IDLE;
        p.nextDecision = SystemClock.uptimeMillis() + rnd.nextInt(3000);
        p.lastInteract = SystemClock.uptimeMillis();
        p.phase = rnd.nextFloat() * 6.28f;

        setPose(p, "idle");
        attachTouch(p);

        try {
            wm.addView(root, lp);
        } catch (Exception e) {
            return;
        }
        pets.put(id, p);
    }

    private void removePetView(Pet p) {
        try {
            if (p.root != null && p.root.getWindowToken() != null) wm.removeView(p.root);
        } catch (Exception ignored) { }
        if (menuPet == p) hideMenu();
    }

    private void clearBitmaps() {
        for (Bitmap b : bitmaps.values()) {
            try { b.recycle(); } catch (Exception ignored) { }
        }
        bitmaps.clear();
    }

    /* =========================================================
       포즈
       ========================================================= */
    private String poseForMode(Pet p) {
        switch (p.mode) {
            case M_WALK: return "idle";
            case M_SLEEP: return "sleep";
            case M_REST: return "rest";
            case M_HAPPY: return "jump";
            case M_EAT: return "eat";
            case M_DRAG: return "drag";
            default: return "idle";
        }
    }

    private void setPose(Pet p, String pose) {
        if (pose.equals(p.pose)) return;
        p.pose = pose;
        Bitmap b = sprite(p.id, pose, p.size);
        if (b == null) b = sprite(p.id, "idle", p.size);
        if (b != null) {
            p.img.setImageBitmap(b);
        }
    }

    private Bitmap sprite(String id, String pose, int size) {
        String key = id + "_" + pose + "_" + size;
        Bitmap cached = bitmaps.get(key);
        if (cached != null && !cached.isRecycled()) return cached;
        Bitmap out = null;
        try {
            InputStream is = getAssets().open("pets/" + id + "_" + pose + ".png");
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap src = BitmapFactory.decodeStream(is, null, o);
            is.close();
            if (src != null) {
                out = Bitmap.createScaledBitmap(src, size, size, true);
                if (out != src) src.recycle();
            }
        } catch (Exception e) {
            out = null;
        }
        if (out != null) bitmaps.put(key, out);
        return out;
    }

    /* =========================================================
       터치 (드래그 · 쓰다듬기 · 두 번 탭 · 길게 누르기)
       ========================================================= */
    private void attachTouch(final Pet p) {
        final int slop = ViewConfiguration.get(this).getScaledTouchSlop();
        p.root.setOnTouchListener(new View.OnTouchListener() {
            float downRawX, downRawY;
            int downLpX, downLpY;
            boolean drag;
            boolean longFired;
            Runnable longPress;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: {
                        downRawX = e.getRawX();
                        downRawY = e.getRawY();
                        downLpX = p.lp.x;
                        downLpY = p.lp.y;
                        drag = false;
                        longFired = false;
                        p.lastInteract = SystemClock.uptimeMillis();
                        longPress = () -> {
                            if (!drag) {
                                longFired = true;
                                p.lastTap = 0;
                                if (p.singleTap != null) h.removeCallbacks(p.singleTap);
                                showMenu(p);
                            }
                        };
                        h.postDelayed(longPress, 460);
                        return true;
                    }
                    case MotionEvent.ACTION_MOVE: {
                        float dx = e.getRawX() - downRawX;
                        float dy = e.getRawY() - downRawY;
                        if (!drag && (Math.abs(dx) > slop || Math.abs(dy) > slop)) {
                            drag = true;
                            if (longPress != null) h.removeCallbacks(longPress);
                            if (p.singleTap != null) h.removeCallbacks(p.singleTap);
                            hideBubble();
                            if (menuPet == p) hideMenu();
                            p.mode = M_DRAG;
                            p.dragging = true;
                            p.modeEnd = 0;
                            p.img.setScaleY(1f);
                            p.img.setRotation(0f);
                            setPose(p, "drag");
                        }
                        if (drag) {
                            p.lp.x = Math.round(clamp(downLpX + dx, -p.size * 0.25f, screenW - p.size * 0.75f));
                            p.lp.y = Math.round(clamp(downLpY + dy, 0, screenH - p.size * 0.5f));
                            p.x = p.lp.x;
                            p.y = p.lp.y;
                            safeUpdate(p);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL: {
                        if (longPress != null) h.removeCallbacks(longPress);
                        boolean wasDrag = drag;
                        drag = false;
                        p.dragging = false;
                        if (wasDrag) {
                            land(p);
                        } else if (e.getActionMasked() == MotionEvent.ACTION_UP && !longFired) {
                            onTap(p);
                        }
                        return true;
                    }
                }
                return false;
            }
        });
    }

    private void land(Pet p) {
        p.mode = M_IDLE;
        p.y = groundY;
        p.lp.y = Math.round(p.y);
        p.lp.x = Math.round(clamp(p.x, 0, Math.max(0, screenW - p.size)));
        p.x = p.lp.x;
        safeUpdate(p);
        setPose(p, "idle");
        p.img.setScaleY(1f);
        p.img.setRotation(0f);
        p.img.setScaleX(p.facing >= 0 ? 1f : -1f);
        p.lastInteract = SystemClock.uptimeMillis();
        p.nextDecision = p.lastInteract + 900;
    }

    private void onTap(final Pet p) {
        long now = SystemClock.uptimeMillis();
        if (now - p.lastTap < 330) {
            p.lastTap = 0;
            if (p.singleTap != null) h.removeCallbacks(p.singleTap);
            showMenu(p);
            return;
        }
        p.lastTap = now;
        p.singleTap = () -> petIt(p);
        h.postDelayed(p.singleTap, 340);
    }

    private void petIt(Pet p) {
        long now = SystemClock.uptimeMillis();
        p.lastInteract = now;
        p.mode = M_HAPPY;
        p.modeEnd = now + 1700;
        setPose(p, "jump");
        p.img.setScaleY(1f);
        p.img.setRotation(0f);
        showBubble(p, phrase());
    }

    /* =========================================================
       말풍선 / 퀵 메뉴
       ========================================================= */
    private String phrase() {
        List<String> list = Prefs.phrases(this);
        if (list.isEmpty()) return "로희야 사랑해!";
        return list.get(rnd.nextInt(list.size()));
    }

    private void showBubble(Pet p, String text) {
        hideBubble();
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(13.5f);
        t.setTextColor(0xFF3A2E2A);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(14), dp(9), dp(14), dp(9));
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xF8FFFFFF);
        g.setCornerRadius(dp(16));
        g.setStroke(dp(2), 0x55FF9EC4);
        t.setBackground(g);
        t.setElevation(dp(6f));

        int w = Math.min(screenW - dp(20), dp(248));
        bubbleLp = new WindowManager.LayoutParams(
                w, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
        bubbleLp.gravity = Gravity.TOP | Gravity.START;
        bubbleLp.x = Math.round(clamp(p.lp.x + p.size / 2f - w / 2f, dp(8), Math.max(dp(8), screenW - w - dp(8))));
        bubbleLp.y = Math.max(dp(30), p.lp.y - dp(76));

        try {
            wm.addView(t, bubbleLp);
            bubbleView = t;
        } catch (Exception e) {
            bubbleView = null;
            return;
        }
        h.removeCallbacks(hideBubbleR);
        h.postDelayed(hideBubbleR, 2900);
    }

    private void hideBubble() {
        h.removeCallbacks(hideBubbleR);
        if (bubbleView != null) {
            try {
                if (bubbleView.getWindowToken() != null) wm.removeView(bubbleView);
            } catch (Exception ignored) { }
            bubbleView = null;
        }
    }

    private void showMenu(Pet p) {
        if (menuPet == p && menuView != null) {
            hideMenu();
            return;
        }
        hideMenu();
        hideBubble();

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFBFFFFFF);
        g.setCornerRadius(dp(20));
        g.setStroke(dp(2), 0x33FF9EC4);
        row.setBackground(g);
        row.setElevation(dp(8f));
        row.setPadding(dp(6), dp(6), dp(6), dp(6));

        row.addView(menuButton("🍡", v -> doEat(p)));
        row.addView(menuButton(p.mode == M_SLEEP ? "☀️" : "💤", v -> toggleSleep(p)));
        row.addView(menuButton("❌", v -> hidePet(p)));

        int w = dp(3 * 46 + 12 + 4);
        menuLp = new WindowManager.LayoutParams(
                w, dp(58),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        menuLp.gravity = Gravity.TOP | Gravity.START;
        menuLp.x = Math.round(clamp(p.lp.x + p.size / 2f - w / 2f, dp(6), Math.max(dp(6), screenW - w - dp(6))));
        menuLp.y = Math.max(dp(8), p.lp.y - dp(66));

        try {
            wm.addView(row, menuLp);
            menuView = row;
            menuPet = p;
        } catch (Exception e) {
            menuView = null;
            menuPet = null;
            return;
        }
        h.removeCallbacks(hideMenuR);
        h.postDelayed(hideMenuR, 6000);
    }

    private View menuButton(String emoji, View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(emoji);
        t.setTextSize(20f);
        t.setGravity(Gravity.CENTER);
        t.setClickable(true);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFFFFF1F6);
        g.setCornerRadius(dp(14));
        t.setBackground(g);
        t.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(46), dp(46));
        lp.leftMargin = dp(4);
        lp.rightMargin = dp(4);
        t.setLayoutParams(lp);
        return t;
    }

    private void hideMenu() {
        h.removeCallbacks(hideMenuR);
        if (menuView != null) {
            try {
                if (menuView.getWindowToken() != null) wm.removeView(menuView);
            } catch (Exception ignored) { }
            menuView = null;
        }
        menuPet = null;
    }

    /* =========================================================
       메뉴 동작
       ========================================================= */
    private void doEat(Pet p) {
        hideMenu();
        long now = SystemClock.uptimeMillis();
        p.lastInteract = now;
        p.mode = M_EAT;
        p.modeEnd = now + 3000;
        setPose(p, "eat");
        p.img.setScaleY(1f);
        p.img.setRotation(0f);
        String[] lines = {"냠냠~ 맛있다!", "우물우물… 또 줘!", "간식 최고야!"};
        showBubble(p, lines[rnd.nextInt(lines.length)]);
    }

    private void toggleSleep(Pet p) {
        hideMenu();
        long now = SystemClock.uptimeMillis();
        p.lastInteract = now;
        if (p.mode == M_SLEEP) {
            p.mode = M_IDLE;
            p.nextDecision = now + 1200;
            setPose(p, "idle");
            showBubble(p, "잘 잤어~");
        } else {
            p.mode = M_SLEEP;
            p.modeEnd = now + 25000;
            setPose(p, "sleep");
        }
    }

    private void hidePet(Pet p) {
        hideMenu();
        hideBubble();
        Prefs.setEnabled(this, p.id, false);
        Pet gone = pets.remove(p.id);
        if (gone != null) removePetView(gone);
        updateNotification();
        if (pets.isEmpty()) stopSelf();
    }

    /* =========================================================
       움직임 루프
       ========================================================= */
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            long now = SystemClock.uptimeMillis();
            float dt = lastTick == 0 ? 0f : (now - lastTick) / 1000f;
            lastTick = now;
            if (dt > 0.2f) dt = 0.2f;
            for (Pet p : new ArrayList<>(pets.values())) {
                try {
                    step(p, now, dt);
                } catch (Exception ignored) { }
            }
            h.postDelayed(this, 20);
        }
    };

    private void step(Pet p, long now, float dt) {
        if (p.dragging) return;

        switch (p.mode) {
            case M_WALK: {
                float speed = dp(46);
                float dir = p.targetX >= p.x ? 1f : -1f;
                p.facing = dir >= 0 ? 1 : -1;
                p.x += dir * speed * dt;
                if ((dir > 0 && p.x >= p.targetX) || (dir < 0 && p.x <= p.targetX)) {
                    p.x = p.targetX;
                    p.mode = M_IDLE;
                    p.nextDecision = now + 700 + rnd.nextInt(1800);
                }
                float s = (float) Math.sin(now / 85.0 + p.phase);
                p.img.setScaleY(1f + 0.05f * Math.abs(s));
                p.img.setRotation(p.facing * 2.4f * s);
                break;
            }
            case M_SLEEP: {
                float b = (float) Math.sin(now / 620.0 + p.phase);
                p.img.setScaleY(1f + 0.025f * b);
                p.img.setRotation(0f);
                if (p.modeEnd > 0 && now >= p.modeEnd) {
                    p.mode = M_IDLE;
                    p.nextDecision = now + 800 + rnd.nextInt(1500);
                    setPose(p, "idle");
                }
                break;
            }
            case M_REST:
            case M_HAPPY:
            case M_EAT: {
                p.img.setScaleY(1f);
                p.img.setRotation(0f);
                if (now >= p.modeEnd) {
                    p.mode = M_IDLE;
                    p.nextDecision = now + 1000 + rnd.nextInt(1600);
                    setPose(p, "idle");
                }
                break;
            }
            case M_DRAG:
                return;
            default: {
                p.img.setScaleY(1f);
                p.img.setRotation(0f);
                if (now >= p.nextDecision) decide(p, now);
                break;
            }
        }
        apply(p);
    }

    private void decide(Pet p, long now) {
        p.nextDecision = now + 2200 + rnd.nextInt(3200);

        if (now - p.lastInteract > 40000) {
            p.mode = M_SLEEP;
            p.modeEnd = now + 9000 + rnd.nextInt(7000);
            setPose(p, "sleep");
            return;
        }

        double r = rnd.nextDouble();
        int maxX = Math.max(0, screenW - p.size);
        if (r < 0.62) {
            float target;
            if (rnd.nextDouble() < 0.55) target = p.x + (rnd.nextFloat() * 2f - 1f) * dp(190);
            else target = rnd.nextFloat() * maxX;
            target = clamp(target, 0, maxX);
            if (Math.abs(target - p.x) < dp(40)) {
                target = clamp(p.x + (p.x < maxX / 2f ? dp(130) : -dp(130)), 0, maxX);
            }
            p.targetX = target;
            p.mode = M_WALK;
            setPose(p, "idle");
        } else if (r < 0.77) {
            p.mode = M_REST;
            p.modeEnd = now + 2600 + rnd.nextInt(3000);
            setPose(p, "rest");
        } else {
            p.mode = M_IDLE;
            if (rnd.nextDouble() < 0.3) showBubble(p, phrase());
        }
    }

    private void apply(Pet p) {
        int nx = Math.round(clamp(p.x, 0, Math.max(0, screenW - p.size)));
        int ny = Math.round(p.y);
        if (p.lp.x != nx || p.lp.y != ny) {
            p.lp.x = nx;
            p.lp.y = ny;
            safeUpdate(p);
        }
        float sx = p.facing >= 0 ? 1f : -1f;
        if (p.img.getScaleX() != sx) p.img.setScaleX(sx);
    }

    private void safeUpdate(Pet p) {
        try {
            wm.updateViewLayout(p.root, p.lp);
        } catch (Exception ignored) { }
    }

    /* =========================================================
       알림
       ========================================================= */
    private void createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, getString(R.string.noti_channel),
                NotificationManager.IMPORTANCE_LOW);
        ch.setShowBadge(false);
        ch.setSound(null, null);
        nm.createNotificationChannel(ch);
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent stop = new Intent(this, PetService.class).setAction(ACTION_STOP);
        PendingIntent psi = PendingIntent.getService(this, 1, stop,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        int count = pets.size();
        StringBuilder names = new StringBuilder();
        for (Pet p : pets.values()) {
            if (names.length() > 0) names.append(", ");
            names.append(p.name);
        }

        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            b = new Notification.Builder(this, CHANNEL);
        } else {
            b = new Notification.Builder(this);
        }
        b.setSmallIcon(R.drawable.ic_stat_pet)
                .setContentTitle(getString(R.string.noti_title))
                .setContentText(count + "마리가 놀고 있어요 · " + names)
                .setContentIntent(pi)
                .setOngoing(true)
                .setPriority(Notification.PRIORITY_LOW)
                .setShowWhen(false)
                .addAction(0, getString(R.string.noti_stop), psi);
        return b.build();
    }

    private void startForegroundSafely() {
        Notification n = buildNotification();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTI_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTI_ID, n);
            }
        } catch (Exception e) {
            try {
                startForeground(NOTI_ID, n);
            } catch (Exception ignored) { }
        }
    }

    private void updateNotification() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(NOTI_ID, buildNotification());
        } catch (Exception ignored) { }
    }

    /* =========================================================
       펫 하나
       ========================================================= */
    private static class Pet {
        String id;
        String name;
        FrameLayout root;
        ImageView img;
        WindowManager.LayoutParams lp;
        int size;
        float x, y;
        float targetX;
        int facing = 1;
        int mode = M_IDLE;
        String pose;
        long modeEnd;
        long nextDecision;
        long lastInteract;
        long lastTap;
        boolean dragging;
        float phase;
        Runnable singleTap;
    }
}
