// السيرفر: المفاتيح بتفضل هنا ومش بتوصل للمتصفح
const PRE = process.env.QF_ENV === "prelive";
const AUTH = PRE ? "https://prelive-oauth2.quran.foundation" : "https://oauth2.quran.foundation";
const API = PRE ? "https://apis-prelive.quran.foundation" : "https://apis.quran.foundation";
let cache = { token: null, until: 0 };

async function getToken() {
  if (cache.token && Date.now() < cache.until) return cache.token;
  const basic = Buffer.from(`${process.env.QF_CLIENT_ID}:${process.env.QF_CLIENT_SECRET}`).toString("base64");
  for (const scope of ["content", "content.quran.read content.audio.read content.metadata.read"]) {
    const r = await fetch(`${AUTH}/oauth2/token`, {
      method: "POST",
      headers: { Authorization: `Basic ${basic}`, "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams({ grant_type: "client_credentials", scope }),
    });
    if (r.ok) {
      const d = await r.json();
      cache = { token: d.access_token, until: Date.now() + (d.expires_in - 60) * 1000 };
      return cache.token;
    }
  }
  throw new Error("token");
}

// الطلبات المسموحة بس
function buildPath({ type, id, page, chapter, key }) {
  // صفحة من المصحف (٦٠٤ صفحة)
  if (type === "page") {
    const p = Number(id);
    if (!(p >= 1 && p <= 604)) return null;
    return `verses/by_page/${p}?fields=text_uthmani&per_page=all`;
  }
  // كلمات الصفحة بخط المصحف (QCF V2): كود كل كلمة ورقم سطرها
  if (type === "pagewords") {
    const p = Number(id);
    if (!(p >= 1 && p <= 604)) return null;
    return `verses/by_page/${p}?words=true&mushaf=1&per_page=50&word_fields=code_v1,code_v2,text_qpc_hafs,line_number,page_number&fields=juz_number,hizb_number,verse_key`;
  }
  // آية بمفتاحها، عشان نعرف رقم صفحتها
  if (type === "key") {
    const k = String(id || "");
    if (!/^\d{1,3}:\d{1,3}$/.test(k)) return null;
    return `verses/by_key/${k}?fields=text_uthmani,page_number`;
  }
  const n = Number(id), p = Number(page) || 1, c = Number(chapter);
  const fields = "fields=text_uthmani";
  if (type === "chapters") return "chapters?language=ar";
  if (type === "reciters") return "resources/chapter_reciters?language=ar";
  if (type === "basmala") return `verses/by_key/1:1?${fields}`;
  if (type === "verses" && n >= 1 && n <= 114) return `verses/by_chapter/${n}?${fields}&per_page=50&page=${p}`;
  if (type === "audio" && n >= 1 && c >= 1 && c <= 114) return `chapter_recitations/${n}/${c}`;
  // تلاوة آية واحدة بمفتاحها (سورة:آية) عشان التشغيل يبدأ من الآية اللي في أعلى الصفحة
  if (type === "ayat") {
    const k = String(key || "");
    if (n >= 1 && n <= 114 && /^\d{1,3}:\d{1,3}$/.test(k)) return `recitations/${n}/by_ayah/${k}`;
    return null;
  }
  return null;
}

module.exports = async (req, res) => {
  // التفسير الميسر من مجموعة بيانات مفتوحة (مرآة jsDelivr لتفاسير Quran.com)
  if (req.query.type === "tafsir") {
    const s = Number(req.query.id), a = Number(req.query.chapter);
    if (!(s >= 1 && s <= 114 && a >= 1)) return res.status(400).json({ error: "bad request" });
    try {
      const r = await fetch(`https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/ar-tafsir-muyassar/${s}/${a}.json`);
      if (!r.ok) return res.status(r.status).json({ error: "tafsir" });
      const d = await r.json();
      res.setHeader("Cache-Control", "s-maxage=86400");
      return res.status(200).json({ tafsir: d.text || "", source: "التفسير الميسر" });
    } catch {
      return res.status(500).json({ error: "server" });
    }
  }
  const path = buildPath(req.query);
  if (!path) return res.status(400).json({ error: "bad request" });
  try {
    const r = await fetch(`${API}/content/api/v4/${path}`, {
      headers: { "x-auth-token": await getToken(), "x-client-id": process.env.QF_CLIENT_ID },
    });
    if (r.status === 401) cache = { token: null, until: 0 };
    if (r.ok) res.setHeader("Cache-Control", "s-maxage=3600");
    let data = await r.json();
    // الملف بيرجع ملف صوت واحد للسورة، والصفحة مستنية ليستة
    if (req.query.type === "audio" && data && data.audio_file) data = { audio_files: [data.audio_file] };
    res.status(r.status).json(data);
  } catch (e) {
    res.status(500).json({ error: "server" });
  }
};
