package com.pjk5411.deskpet;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {

    private static final int COL_BG = 0xFFFFF7F0;
    private static final int COL_INK = 0xFF3A2E2A;
    private static final int COL_SUB = 0xFF8A7A72;
    private static final int COL_PINK = 0xFFFF9EC4;
    private static final int COL_PINK_SOFT = 0xFFFFE7F0;
    private static final int COL_MINT = 0xFF57C99A;
    private static final int COL_GREY_SOFT = 0xFFF1EDE9;

    private TextView permOverlayState;
    private TextView permNotiState;
    private TextView summonBtn;
    private TextView summonHint;
    private LinearLayout phraseList;
    private EditText phraseInput;
    private LinearLayout sizeRow;
    private final Map<String, Switch> switches = new HashMap<>();
    private boolean syncing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(buildUi());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshState();
    }

    /* =========================================================
       화면 만들기
       ========================================================= */
    private View buildUi() {
        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(COL_BG);
        sc.setFillViewport(true);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int p = dp(18);
        col.setPadding(p, dp(26), p, dp(40));
        sc.addView(col, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = label("🐾 로희랑 아빠의 데스크펫", 24, COL_INK, true);
        col.addView(title);
        TextView sub = label("폰 홈 화면과 다른 앱 위에 펫이 진짜로 떠서 걸어 다녀요.", 13.5f, COL_SUB, false);
        sub.setPadding(0, dp(6), 0, dp(18));
        col.addView(sub);

        /* ---- 1. 권한 ---- */
        LinearLayout perm = newCard(col, "1. 권한 먼저 챙기기");
        permOverlayState = label("", 14, COL_INK, true);
        perm.addView(permOverlayState);
        perm.addView(pillRow(
                pill("다른 앱 위에 표시 설정 열기", COL_PINK_SOFT, 0xFFD65C8E, v -> openOverlaySettings()),
                pill("배터리 최적화 해제", COL_GREY_SOFT, COL_INK, v -> openBatterySettings())));
        permNotiState = label("", 12.5f, COL_SUB, false);
        permNotiState.setPadding(0, dp(10), 0, 0);
        perm.addView(permNotiState);

        /* ---- 2. 소환 ---- */
        LinearLayout summon = newCard(col, "2. 펫 소환하기");
        summonBtn = pill("펫 소환하기 (켜기)", COL_PINK, Color.WHITE, v -> onSummonClick());
        summonBtn.setTextSize(18);
        summonBtn.setPadding(dp(18), dp(16), dp(18), dp(16));
        summon.addView(summonBtn, fullWidth(dp(10)));
        summonHint = label("", 12.5f, COL_SUB, false);
        summon.addView(summonHint);

        /* ---- 3. 펫 고르기 ---- */
        LinearLayout choose = newCard(col, "3. 같이 살릴 펫 고르기");
        for (final String[] pet : PetData.PETS) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(9), 0, dp(9));

            TextView emo = label(pet[3], 22, COL_INK, false);
            row.addView(emo, new LinearLayout.LayoutParams(dp(36), ViewGroup.LayoutParams.WRAP_CONTENT));

            LinearLayout names = new LinearLayout(this);
            names.setOrientation(LinearLayout.VERTICAL);
            names.addView(label(pet[1], 15, COL_INK, true));
            names.addView(label(pet[2], 12, COL_SUB, false));
            row.addView(names, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            final Switch sw = new Switch(this);
            sw.setChecked(Prefs.isEnabled(this, pet[0]));
            sw.setOnCheckedChangeListener((btn, checked) -> {
                if (syncing) return;
                Prefs.setEnabled(MainActivity.this, pet[0], checked);
                pushRefresh();
                refreshState();
            });
            row.addView(sw);
            switches.put(pet[0], sw);
            choose.addView(row);
        }

        /* ---- 4. 크기 ---- */
        LinearLayout sizeCard = newCard(col, "4. 펫 크기");
        sizeRow = new LinearLayout(this);
        sizeRow.setOrientation(LinearLayout.HORIZONTAL);
        sizeCard.addView(sizeRow);
        rebuildSizeRow();

        /* ---- 5. 말풍선 대사 ---- */
        LinearLayout talk = newCard(col, "5. 말풍선 대사");
        talk.addView(label("펫을 쓰다듬으면 여기 적은 말을 랜덤으로 해요.", 12.5f, COL_SUB, false));
        LinearLayout addRow = new LinearLayout(this);
        addRow.setOrientation(LinearLayout.HORIZONTAL);
        addRow.setPadding(0, dp(10), 0, dp(6));
        phraseInput = new EditText(this);
        phraseInput.setHint("예: 로희야 오늘도 최고!");
        phraseInput.setTextSize(14);
        phraseInput.setInputType(InputType.TYPE_CLASS_TEXT);
        phraseInput.setBackground(round(COL_GREY_SOFT, 12));
        phraseInput.setPadding(dp(12), dp(8), dp(12), dp(8));
        addRow.addView(phraseInput, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView addBtn = pill("추가", COL_PINK, Color.WHITE, v -> onAddPhrase());
        LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        addLp.leftMargin = dp(8);
        addRow.addView(addBtn, addLp);
        talk.addView(addRow);

        phraseList = new LinearLayout(this);
        phraseList.setOrientation(LinearLayout.VERTICAL);
        talk.addView(phraseList);
        rebuildPhraseList();

        /* ---- 안내 ---- */
        TextView tip = label("· 알림을 끄지 않아도 펫은 계속 놀아요. 알림은 ‘펫 쉬게 하기’ 버튼이에요.\n"
                + "· 펫을 한 번 톡 누르면 쓰다듬기, 꾹 누르거나 두 번 톡 누르면 간식·재우기 메뉴가 떠요.\n"
                + "· 손가락으로 집어서 다른 위치로 옮길 수 있어요.", 12, COL_SUB, false);
        tip.setLineSpacing(dp(4), 1f);
        tip.setPadding(dp(2), dp(6), dp(2), 0);
        col.addView(tip);

        return sc;
    }

    private LinearLayout newCard(LinearLayout col, String title) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(round(Color.WHITE, 20));
        card.setPadding(dp(16), dp(15), dp(16), dp(16));
        card.setElevation(dp(2));
        card.addView(label(title, 13f, COL_SUB, true));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        col.addView(card, lp);
        return card;
    }

    private LinearLayout pillRow(View... views) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(10), 0, 0);
        for (int i = 0; i < views.length; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.leftMargin = dp(8);
            row.addView(views[i], lp);
        }
        return row;
    }

    private LinearLayout.LayoutParams fullWidth(int topMargin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = topMargin;
        return lp;
    }

    private void rebuildSizeRow() {
        sizeRow.removeAllViews();
        String[] names = {"작게", "보통", "크게"};
        int now = Prefs.sizeLevel(this);
        for (int i = 0; i < names.length; i++) {
            final int level = i;
            boolean on = i == now;
            TextView b = pill(names[i], on ? COL_PINK : COL_GREY_SOFT, on ? Color.WHITE : COL_INK, v -> {
                Prefs.setSizeLevel(MainActivity.this, level);
                rebuildSizeRow();
                pushRefresh();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(8);
            sizeRow.addView(b, lp);
        }
    }

    private void rebuildPhraseList() {
        phraseList.removeAllViews();
        final List<String> list = Prefs.phrases(this);
        for (int i = 0; i < list.size(); i++) {
            final String text = list.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(round(COL_PINK_SOFT, 12));
            row.setPadding(dp(12), dp(8), dp(8), dp(8));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(6);
            phraseList.addView(row, rlp);

            TextView t = label("“" + text + "”", 13.5f, COL_INK, false);
            row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView del = label("✕", 15, COL_SUB, true);
            del.setPadding(dp(10), dp(2), dp(10), dp(2));
            del.setOnClickListener(v -> {
                List<String> cur = Prefs.phrases(MainActivity.this);
                cur.remove(text);
                Prefs.setPhrases(MainActivity.this, cur);
                rebuildPhraseList();
            });
            row.addView(del);
        }
    }

    /* =========================================================
       동작
       ========================================================= */
    private void onAddPhrase() {
        String s = phraseInput.getText().toString().trim();
        if (s.length() == 0) {
            toast("하고 싶은 말을 적어 주세요 :)");
            return;
        }
        List<String> cur = Prefs.phrases(this);
        cur.add(s);
        Prefs.setPhrases(this, cur);
        phraseInput.setText("");
        rebuildPhraseList();
        toast("대사를 추가했어요!");
    }

    private void onSummonClick() {
        if (!Settings.canDrawOverlays(this)) {
            toast("먼저 ‘다른 앱 위에 표시’를 허용해 주세요!");
            openOverlaySettings();
            return;
        }
        if (Prefs.isRunning(this)) {
            Intent stop = new Intent(this, PetService.class).setAction(PetService.ACTION_STOP);
            startService(stop);
            Prefs.setRunning(this, false);
            refreshState();
            return;
        }
        askNotificationIfNeeded();
        Intent start = new Intent(this, PetService.class).setAction(PetService.ACTION_START);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(start);
        else startService(start);
        summonHint.postDelayed(this::refreshState, 600);
    }

    private void pushRefresh() {
        if (!Prefs.isRunning(this)) return;
        Intent i = new Intent(this, PetService.class).setAction(PetService.ACTION_REFRESH);
        startService(i);
    }

    private void openOverlaySettings() {
        try {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
            } catch (Exception e2) {
                toast("설정 > 앱 > 특수 권한에서 직접 허용해 주세요.");
            }
        }
    }

    private void openBatterySettings() {
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            } catch (Exception e2) {
                toast("설정 > 배터리 > 최적화에서 직접 해제해 주세요.");
            }
        }
    }

    private boolean hasNotiPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true;
        return checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    private void askNotificationIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotiPermission()) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1002);
        }
    }

    private void refreshState() {
        boolean overlay = Settings.canDrawOverlays(this);
        boolean noti = hasNotiPermission();
        boolean running = Prefs.isRunning(this);

        syncing = true;
        for (Map.Entry<String, Switch> e : switches.entrySet()) {
            boolean on = Prefs.isEnabled(this, e.getKey());
            if (e.getValue().isChecked() != on) e.getValue().setChecked(on);
        }
        syncing = false;

        if (permOverlayState != null) {
            permOverlayState.setText(overlay ? "다른 앱 위에 표시: 허용됨 ✅" : "다른 앱 위에 표시: 아직 허용 안 됨 ⚠️");
            permOverlayState.setTextColor(overlay ? COL_MINT : 0xFFD65C8E);
        }
        if (permNotiState != null) {
            permNotiState.setText(noti ? "알림: 허용됨 (끄기 버튼이 알림에 있어요)"
                    : "알림: 허용 안 됨 — 소환할 때 한 번만 물어볼게요");
        }
        if (summonBtn != null) {
            if (running) {
                summonBtn.setText("펫 쉬게 하기 (끄기)");
                summonBtn.setBackground(round(0xFFEFE9E4, 14));
                summonBtn.setTextColor(COL_INK);
                summonHint.setText("지금 " + Prefs.enabledIds(this).size() + "마리가 다른 앱 위에서 놀고 있어요. 🐾");
            } else {
                summonBtn.setText("펫 소환하기 (켜기)");
                summonBtn.setBackground(round(COL_PINK, 14));
                summonBtn.setTextColor(Color.WHITE);
                summonHint.setText("소환하면 알림창에 ‘펫 쉬게 하기’ 버튼이 생겨요.");
            }
        }
    }

    /* =========================================================
       잔심부름
       ========================================================= */
    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView label(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private GradientDrawable round(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private TextView pill(String text, int bg, int fg, View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(14f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(fg);
        t.setGravity(Gravity.CENTER);
        t.setBackground(round(bg, 14));
        t.setPadding(dp(14), dp(11), dp(14), dp(11));
        t.setClickable(true);
        t.setOnClickListener(l);
        return t;
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
