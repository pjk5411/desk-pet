package com.pjk5411.deskpet;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 앱 전체에서 함께 쓰는 설정값 (SharedPreferences). */
public final class Prefs {

    private static final String FILE = "deskpet";

    private Prefs() { }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /* ---------- 소환 중인 펫 ---------- */

    public static boolean isEnabled(Context c, String id) {
        return sp(c).getBoolean("pet." + id, true);
    }

    public static void setEnabled(Context c, String id, boolean on) {
        sp(c).edit().putBoolean("pet." + id, on).apply();
    }

    public static List<String> enabledIds(Context c) {
        List<String> out = new ArrayList<>();
        for (String[] p : PetData.PETS) {
            if (isEnabled(c, p[0])) out.add(p[0]);
        }
        return out;
    }

    /* ---------- 크기 ---------- */

    /** 0 = 작게, 1 = 보통, 2 = 크게 */
    public static int sizeLevel(Context c) {
        return sp(c).getInt("size", 1);
    }

    public static void setSizeLevel(Context c, int level) {
        sp(c).edit().putInt("size", Math.max(0, Math.min(2, level))).apply();
    }

    public static float sizeDp(Context c) {
        switch (sizeLevel(c)) {
            case 0: return 74f;
            case 2: return 158f;
            default: return 112f;
        }
    }

    /* ---------- 말풍선 대사 ---------- */

    public static List<String> phrases(Context c) {
        String raw = sp(c).getString("phrases", "");
        List<String> out = new ArrayList<>();
        if (raw != null && raw.length() > 0) {
            for (String line : raw.split("\n")) {
                String s = line.trim();
                if (s.length() > 0) out.add(s);
            }
        }
        if (out.isEmpty()) out.addAll(Arrays.asList(PetData.DEFAULT_PHRASES));
        return out;
    }

    public static void setPhrases(Context c, List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (String s : list) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(s.replace("\n", " "));
        }
        sp(c).edit().putString("phrases", sb.toString()).apply();
    }

    /* ---------- 서비스 상태 ---------- */

    public static boolean isRunning(Context c) {
        return sp(c).getBoolean("running", false);
    }

    public static void setRunning(Context c, boolean on) {
        sp(c).edit().putBoolean("running", on).apply();
    }
}
