package com.mhmdalau.mushaf.wird;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Adhkar (morning/evening remembrance) settings and content.
 * Settings live in the same "wird_prefs" file as the wird module.
 *
 * Content: well-known non-Quran adhkar (Hisn al-Muslim wording, written
 * without diacritics). REVIEW THE TEXT BEFORE RELEASE like any religious
 * content. Quranic adhkar (Ayat al-Kursi, al-Ikhlas, al-Mu'awwidhatayn) are
 * referenced, not copied: the notification points the reader to the app so
 * the Quran text stays from its original source with zero manual copying.
 *
 * Each item: {text, countLabel}. countLabel "" means no count shown.
 */
public final class AdhkarStore {

    public static final int SLOT_MORNING = 0;
    public static final int SLOT_EVENING = 1;
    public static final int DEFAULT_MORNING_HOUR = 7;
    public static final int DEFAULT_EVENING_HOUR = 17;

    private static final String KEY_ENABLED = "adhkar_enabled";
    private static final String KEY_M_HOUR = "adhkar_morning_hour";
    private static final String KEY_M_MIN = "adhkar_morning_minute";
    private static final String KEY_E_HOUR = "adhkar_evening_hour";
    private static final String KEY_E_MIN = "adhkar_evening_minute";
    private static final String KEY_M_IDX = "adhkar_morning_idx";
    private static final String KEY_E_IDX = "adhkar_evening_idx";

    private static final String SAYYID_AL_ISTIGHFAR =
            "اللهم أنت ربي لا إله إلا أنت، خلقتني وأنا عبدك، وأنا على عهدك ووعدك ما استطعت، "
            + "أعوذ بك من شر ما صنعت، أبوء لك بنعمتك علي، وأبوء بذنبي فاغفر لي فإنه لا يغفر الذنوب إلا أنت";
    private static final String RADITU =
            "رضيت بالله ربا، وبالإسلام دينا، وبمحمد صلى الله عليه وسلم نبيا";
    private static final String BISMILLAH_LA_YADURR =
            "بسم الله الذي لا يضر مع اسمه شيء في الأرض ولا في السماء وهو السميع العليم";
    private static final String AL_AFU_WAL_AFIYA =
            "اللهم إني أسألك العفو والعافية في الدنيا والآخرة، اللهم إني أسألك العفو والعافية في ديني ودنياي وأهلي ومالي، "
            + "اللهم استر عوراتي وآمن روعاتي، اللهم احفظني من بين يدي ومن خلفي وعن يميني وعن شمالي ومن فوقي، "
            + "وأعوذ بعظمتك أن أغتال من تحتي";
    private static final String YA_HAYYU_YA_QAYYUM =
            "يا حي يا قيوم برحمتك أستغيث، أصلح لي شأني كله ولا تكلني إلى نفسي طرفية عين";
    private static final String QURAN_REF_MORNING =
            "ومن أذكار الصباح: آية الكرسي، والإخلاص والمعوذتان ثلاث مرات. اقرأها من التطبيق";
    private static final String QURAN_REF_EVENING =
            "ومن أذكار المساء: آية الكرسي، والإخلاص والمعوذتان ثلاث مرات. اقرأها من التطبيق";

    private static final String[][] MORNING = {
            {"أصبحنا وأصبح الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير", "مرة واحدة"},
            {"اللهم بك أصبحنا، وبك أمسينا، وبك نحيا، وبك نموت، وإليك النشور", "مرة واحدة"},
            {SAYYID_AL_ISTIGHFAR, "مرة واحدة (سيد الاستغفار)"},
            {RADITU, "٣ مرات"},
            {BISMILLAH_LA_YADURR, "٣ مرات"},
            {AL_AFU_WAL_AFIYA, "مرة واحدة"},
            {YA_HAYYU_YA_QAYYUM, "مرة واحدة"},
            {QURAN_REF_MORNING, ""},
    };

    private static final String[][] EVENING = {
            {"أمسينا وأمسى الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير", "مرة واحدة"},
            {"اللهم بك أمسينا، وبك أصبحنا، وبك نحيا، وبك نموت، وإليك المصير", "مرة واحدة"},
            {SAYYID_AL_ISTIGHFAR, "مرة واحدة (سيد الاستغفار)"},
            {RADITU, "٣ مرات"},
            {BISMILLAH_LA_YADURR, "٣ مرات"},
            {AL_AFU_WAL_AFIYA, "مرة واحدة"},
            {"أعوذ بكلمات الله التامات من شر ما خلق", "٣ مرات"},
            {YA_HAYYU_YA_QAYYUM, "مرة واحدة"},
            {QURAN_REF_EVENING, ""},
    };

    private final SharedPreferences p;

    public AdhkarStore(Context c) {
        p = c.getApplicationContext().getSharedPreferences(WirdStore.PREFS, Context.MODE_PRIVATE);
    }

    public boolean enabled() {
        return p.getBoolean(KEY_ENABLED, true);
    }

    public void setEnabled(boolean enabled) {
        p.edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    public int morningHour() {
        return p.getInt(KEY_M_HOUR, DEFAULT_MORNING_HOUR);
    }

    public int morningMinute() {
        return p.getInt(KEY_M_MIN, 0);
    }

    public int eveningHour() {
        return p.getInt(KEY_E_HOUR, DEFAULT_EVENING_HOUR);
    }

    public int eveningMinute() {
        return p.getInt(KEY_E_MIN, 0);
    }

    public void setTimes(int morningHour, int morningMinute, int eveningHour, int eveningMinute) {
        p.edit().putInt(KEY_M_HOUR, clamp(morningHour, 23))
                .putInt(KEY_M_MIN, clamp(morningMinute, 59))
                .putInt(KEY_E_HOUR, clamp(eveningHour, 23))
                .putInt(KEY_E_MIN, clamp(eveningMinute, 59))
                .apply();
    }

    private static int clamp(int v, int max) {
        return Math.max(0, Math.min(v, max));
    }

    public int hour(int slot) {
        return slot == SLOT_MORNING ? morningHour() : eveningHour();
    }

    public int minute(int slot) {
        return slot == SLOT_MORNING ? morningMinute() : eveningMinute();
    }

    /** Next item in the rotation for this slot; advances the stored index. */
    public String[] nextItem(int slot) {
        String[][] set = slot == SLOT_MORNING ? MORNING : EVENING;
        String key = slot == SLOT_MORNING ? KEY_M_IDX : KEY_E_IDX;
        int idx = p.getInt(key, 0);
        p.edit().putInt(key, (idx + 1) % set.length).apply();
        return set[idx % set.length];
    }

    public String toJson() {
        try {
            JSONObject o = new JSONObject();
            o.put("enabled", enabled());
            o.put("morningHour", morningHour());
            o.put("morningMinute", morningMinute());
            o.put("eveningHour", eveningHour());
            o.put("eveningMinute", eveningMinute());
            o.put("morningCount", MORNING.length);
            o.put("eveningCount", EVENING.length);
            return o.toString();
        } catch (JSONException e) {
            return "{}";
        }
    }
}
