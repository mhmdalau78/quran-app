package com.mhmdalau.mushaf;

import android.content.Context;
import android.content.SharedPreferences;

/** إعدادات إشعارات الصلاة، محفوظة على الجهاز. */
public final class Prefs {

    public static final String FILE = "mushaf_prayer";
    public static final int N = 5;
    public static final String[] NAMES = {"fajr", "dhuhr", "asr", "maghrib", "isha"};
    public static final String[] NAMES_AR = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};

    // المدن: الاسم، خط العرض، خط الطول
    public static final String[][] CITIES = {
            {"alex", "الإسكندرية", "31.2001", "29.9187"},
            {"cairo", "القاهرة", "30.0444", "31.2357"},
            {"giza", "الجيزة", "30.0131", "31.2089"},
            {"tanta", "طنطا", "30.7865", "31.0004"},
            {"mansoura", "المنصورة", "31.0409", "31.3785"},
            {"asyut", "أسيوط", "27.1809", "31.1837"},
            {"aswan", "أسوان", "24.0889", "32.8998"},
            {"hurghada", "الغردقة", "27.2579", "33.8116"}
    };

    // طرق الحساب: الاسم، زاوية الفجر، زاوية العشاء (0 = دقايق بعد المغرب)
    public static final String[][] METHODS = {
            {"egas", "الهيئة المصرية العامة للمساحة", "19.5", "17.5"},
            {"mwl", "رابطة العالم الإسلامي", "18", "17"},
            {"umm", "أم القرى (مكة)", "18.5", "90"}
    };

    // المؤذنين: المعرف، الاسم اللي بيظهر في الإعدادات
    public static final String[][] MUEZZINS = {
            {"mecca", "الحرم المكي"},
            {"egypt", "مصري — عبد الناصر حَرَّك"},
            {"qatar", "قطر — الدوحة"},
            {"madinah", "المدينة — مسجد قباء"},
            {"fouad", "المؤذن فؤاد"},
            {"default", "الافتراضي"}
    };

    private Prefs() {}

    public static SharedPreferences get(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static boolean enabled(Context c) { return get(c).getBoolean("enabled", false); }
    public static void setEnabled(Context c, boolean v) { get(c).edit().putBoolean("enabled", v).apply(); }

    public static boolean adhan(Context c) { return get(c).getBoolean("adhan", true); }
    public static void setAdhan(Context c, boolean v) { get(c).edit().putBoolean("adhan", v).apply(); }

    public static boolean prayerOn(Context c, int i) { return get(c).getBoolean("on_" + i, true); }
    public static void setPrayerOn(Context c, int i, boolean v) { get(c).edit().putBoolean("on_" + i, v).apply(); }

    public static String city(Context c) { return get(c).getString("city", "alex"); }
    public static void setCity(Context c, String v) { get(c).edit().putString("city", v).apply(); }

    public static String method(Context c) { return get(c).getString("method", "egas"); }
    public static void setMethod(Context c, String v) { get(c).edit().putString("method", v).apply(); }

    public static String muezzin(Context c) { return get(c).getString("muezzin", "default"); }
    public static void setMuezzin(Context c, String v) { get(c).edit().putString("muezzin", v).apply(); }

    /** ملف صوت الأذان المختار جوه التطبيق. */
    public static int rawFor(Context c) {
        String id = muezzin(c);
        if ("mecca".equals(id)) return R.raw.adhan_mecca;
        if ("egypt".equals(id)) return R.raw.adhan_egypt;
        if ("qatar".equals(id)) return R.raw.adhan_qatar;
        if ("madinah".equals(id)) return R.raw.adhan_madinah;
        if ("fouad".equals(id)) return R.raw.adhan_fouad;
        return R.raw.adhan;
    }

    public static String[] cityRow(Context c) {
        String id = city(c);
        for (String[] row : CITIES) if (row[0].equals(id)) return row;
        return CITIES[0];
    }

    public static String[] methodRow(Context c) {
        String id = method(c);
        for (String[] row : METHODS) if (row[0].equals(id)) return row;
        return METHODS[0];
    }

    /** يظبط زوايا الحساب حسب الطريقة المختارة. */
    public static void applyMethod(Context c) {
        String[] m = methodRow(c);
        PrayerTimes.fajrAngle = Double.parseDouble(m[2]);
        PrayerTimes.ishaAngle = Double.parseDouble(m[3]);
    }

    public static double lat(Context c) { return Double.parseDouble(cityRow(c)[2]); }
    public static double lon(Context c) { return Double.parseDouble(cityRow(c)[3]); }
}
