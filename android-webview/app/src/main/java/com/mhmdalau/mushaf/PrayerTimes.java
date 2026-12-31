package com.mhmdalau.mushaf;

/**
 * حساب مواقيت الصلاة على الجهاز من غير إنترنت.
 * طريقة الحساب: الهيئة المصرية العامة للمساحة (الفجر 19.5، العشاء 17.5)، والعصر على مذهب الشافعي.
 */
public final class PrayerTimes {

    public static final int FAJR = 0, DHUHR = 1, ASR = 2, MAGHRIB = 3, ISHA = 4;

    private static final double D2R = Math.PI / 180.0;
    private static final double R2D = 180.0 / Math.PI;

    // زوايا الهيئة المصرية
    public static double fajrAngle = 19.5;
    public static double ishaAngle = 17.5;
    public static double asrFactor = 1.0; // شافعي

    private PrayerTimes() {}

    private static double fixAngle(double a) { return a - 360.0 * Math.floor(a / 360.0); }
    private static double fixHour(double a) { return a - 24.0 * Math.floor(a / 24.0); }
    private static double dsin(double d) { return Math.sin(d * D2R); }
    private static double dcos(double d) { return Math.cos(d * D2R); }
    private static double dtan(double d) { return Math.tan(d * D2R); }
    private static double darcsin(double x) { return Math.asin(x) * R2D; }
    private static double darccos(double x) { return Math.acos(x) * R2D; }
    private static double darctan2(double y, double x) { return Math.atan2(y, x) * R2D; }
    private static double darccot(double x) { return Math.atan(1.0 / x) * R2D; }

    private static double julian(int year, int month, int day) {
        int y = year, m = month;
        if (m <= 2) { y -= 1; m += 12; }
        double a = Math.floor(y / 100.0);
        double b = 2 - a + Math.floor(a / 4.0);
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + day + b - 1524.5;
    }

    /** [الميل، معادلة الزمن] */
    private static double[] sunPosition(double jd) {
        double D = jd - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * D);
        double q = fixAngle(280.459 + 0.98564736 * D);
        double L = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g));
        double e = 23.439 - 0.00000036 * D;
        double RA = fixHour(darctan2(dcos(e) * dsin(L), dcos(L)) / 15.0);
        double eqt = q / 15.0 - RA;
        double decl = darcsin(dsin(e) * dsin(L));
        return new double[]{decl, eqt};
    }

    private static double midDay(double jd, double t) {
        double eqt = sunPosition(jd + t)[1];
        return fixHour(12.0 - eqt);
    }

    private static double sunAngleTime(double jd, double lat, double angle, double t, boolean beforeNoon) {
        double decl = sunPosition(jd + t)[0];
        double noon = midDay(jd, t);
        double cosv = (-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat));
        if (cosv > 1.0 || cosv < -1.0) return Double.NaN; // مفيش وقت في اليوم ده (خطوط عرض عالية)
        double t2 = darccos(cosv) / 15.0;
        return noon + (beforeNoon ? -t2 : t2);
    }

    private static double asrTime(double jd, double lat, double factor, double t) {
        double decl = sunPosition(jd + t)[0];
        double angle = -darccot(factor + dtan(Math.abs(lat - decl)));
        return sunAngleTime(jd, lat, angle, t, false);
    }

    /**
     * بترجع خمس مواقيت بالساعات المحلية العشرية [فجر، ظهر، عصر، مغرب، عشاء]
     * lat, lon بالدرجات (شرق موجب)، tz فرق التوقيت بالساعات عن UTC.
     */
    public static double[] dayTimes(double lat, double lon, double tz, int year, int month, int day) {
        double jd = julian(year, month, day) - lon / (15.0 * 24.0);
        double[] out = new double[5];
        double[] seeds = {5.0 / 24.0, 12.0 / 24.0, 13.0 / 24.0, 18.0 / 24.0, 18.0 / 24.0};
        for (int pass = 0; pass < 2; pass++) {
            out[FAJR] = sunAngleTime(jd, lat, fajrAngle, seeds[0], true);
            out[DHUHR] = midDay(jd, seeds[1]);
            out[ASR] = asrTime(jd, lat, asrFactor, seeds[2]);
            out[MAGHRIB] = sunAngleTime(jd, lat, 0.833, seeds[3], false);
            if (ishaAngle > 24) {
                // بعض الطرق بتحسب العشاء دقايق بعد المغرب (أم القرى ٩٠ دقيقة)
                out[ISHA] = out[MAGHRIB] + ishaAngle / 60.0;
            } else {
                out[ISHA] = sunAngleTime(jd, lat, ishaAngle, seeds[4], false);
            }
            for (int i = 0; i < 5; i++) if (!Double.isNaN(out[i])) seeds[i] = out[i] / 24.0;
        }
        for (int i = 0; i < 5; i++) out[i] = fixHour(out[i] + tz - lon / 15.0);
        return out;
    }

    public static String hhmm(double hours) {
        if (Double.isNaN(hours)) return "--:--";
        int total = (int) Math.round(hours * 60.0);
        total = ((total % 1440) + 1440) % 1440;
        int h = total / 60, m = total % 60;
        return String.format(java.util.Locale.US, "%02d:%02d", h, m);
    }
}
