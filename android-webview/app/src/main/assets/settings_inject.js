/* صفحة الإعدادات — تُحقن جوه التطبيق لو الصفحة نفسها مافيهاش الإعدادات.
   نفس التصميم ونفس المنطق اللي في الموقع. */
(function () {
  if (!window.MushafNative) return;
  if (document.getElementById("setBtn")) return; // الصفحة عندها إعداداتها
  var header = document.querySelector("header.top");
  if (!header) return;

  var css = ''
    + '#setBtn{position:relative;margin-inline-start:6px;background:var(--card);color:var(--ink);border:1px solid var(--line);border-radius:999px;padding:6px 11px;font-family:Tajawal,sans-serif;font-size:1rem;line-height:1;cursor:pointer}'
    + '#setPage{position:fixed;inset:0;z-index:95;background:var(--bg);display:none;flex-direction:column;overflow-y:auto;-webkit-overflow-scrolling:touch;font-family:Tajawal,sans-serif;direction:rtl;padding:calc(12px + env(safe-area-inset-top,0px)) 14px calc(24px + env(safe-area-inset-bottom,0px))}'
    + '#setPage.open{display:flex}'
    + '.set-head{display:flex;align-items:center;justify-content:space-between;gap:10px;margin-bottom:14px}'
    + '.set-head h2{font-size:1.15rem;margin:0;color:var(--green)}'
    + '.set-close{background:var(--card);color:var(--ink);border:1px solid var(--line);border-radius:999px;padding:8px 16px;font-family:inherit;font-size:.9rem;cursor:pointer}'
    + '.set-card{background:var(--card);border:1px solid var(--line);border-radius:14px;padding:4px 14px;margin-bottom:12px}'
    + '.set-row{display:flex;align-items:center;justify-content:space-between;gap:10px;padding:11px 0;border-bottom:1px solid var(--line)}'
    + '.set-row:last-child{border-bottom:0}'
    + '.set-row .t{font-size:.97rem;color:var(--ink)}'
    + '.set-row .s{font-size:.78rem;color:var(--gold);margin-top:2px}'
    + '.set-row .s.bad{color:#d06a4f}.set-row .s.ok{color:var(--green)}'
    + '.sw{position:relative;width:46px;height:26px;border-radius:999px;background:var(--line);border:0;cursor:pointer;flex:0 0 auto;transition:background .18s}'
    + '.sw::after{content:"";position:absolute;top:3px;inset-inline-start:3px;width:20px;height:20px;border-radius:50%;background:var(--card);transition:inset-inline-start .18s}'
    + '.sw.on{background:var(--green)}.sw.on::after{inset-inline-start:23px}'
    + '.set-col{padding:11px 0;border-bottom:1px solid var(--line)}.set-col:last-child{border-bottom:0}'
    + '.set-sel{width:100%;box-sizing:border-box;margin-top:8px;background:var(--bg2);color:var(--ink);border:1px solid var(--line);border-radius:10px;padding:10px 12px;font-family:inherit;font-size:.92rem}'
    + '.set-btn{background:var(--green);color:var(--card);border:0;border-radius:10px;padding:8px 14px;font-family:inherit;font-size:.85rem;cursor:pointer}'
    + '.set-btn.ghost{background:transparent;color:var(--green);border:1px solid var(--line)}'
    + '.set-note{font-size:.82rem;line-height:1.8;color:var(--ink);opacity:.85;background:var(--bg2);border:1px solid var(--line);border-radius:12px;padding:11px 13px;margin-bottom:12px}'
    + '.set-credit{font-size:.7rem;opacity:.55;text-align:center;margin-top:4px}'
    + 'details.set-credit{background:var(--bg2);border:1px solid var(--line);border-radius:12px;padding:10px 13px;text-align:start;line-height:1.9}'
    + 'details.set-credit summary{cursor:pointer;text-align:center;opacity:.9}'
    + 'details.set-credit[open] summary{margin-bottom:6px}';

  var st = document.createElement("style");
  st.textContent = css;
  document.head.appendChild(st);

  var btn = document.createElement("button");
  btn.id = "setBtn";
  btn.type = "button";
  btn.setAttribute("aria-label", "الإعدادات");
  btn.textContent = "⚙";
  header.appendChild(btn);

  var page = document.createElement("div");
  page.id = "setPage";
  page.setAttribute("role", "dialog");
  page.innerHTML = '<div class="set-head"><h2>الإعدادات</h2><button class="set-close" id="setClose" type="button">رجوع</button></div><div id="setBody"></div>';
  document.body.appendChild(page);

  var body = page.querySelector("#setBody");
  btn.onclick = function () { page.classList.add("open"); render(); };
  page.querySelector("#setClose").onclick = function () { page.classList.remove("open"); };

  function esc(t) { return String(t).replace(/[&<>"]/g, function (c) { return ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" })[c]; }); }
  function settings() { try { return JSON.parse(MushafNative.settings()); } catch (e) { return null; } }
  function status() { try { return JSON.parse(MushafNative.status()); } catch (e) { return {}; } }

  function save() {
    var s = settings(); if (!s) return;
    var prayers = [].map.call(body.querySelectorAll("[data-prayer]"), function (b) { return b.classList.contains("on"); });
    MushafNative.save(JSON.stringify({
      enabled: body.querySelector("#swOn").classList.contains("on"),
      adhan: body.querySelector("#swAdhan").classList.contains("on"),
      city: body.querySelector("#selCity").value,
      method: body.querySelector("#selMethod").value,
      muezzin: body.querySelector("#selMuezzin").value,
      prayers: prayers
    }));
    paint(status());
  }

  function paint(s) {
    function set(id, ok, okT, badT) {
      var el = body.querySelector(id); if (!el) return;
      el.textContent = ok ? okT : badT;
      el.className = "s " + (ok ? "ok" : "bad");
    }
    set("#stNotif", s.notif, "مسموح", "مش مسموح — دوس السماح");
    set("#stExact", s.exact, "مسموح", "مش مسموح — المنبه ممكن يتأخر");
    set("#stBatt", s.battery, "غير مقيدة", "مقيدة — ممكن تأخر الإشعار");
  }

  function render() {
    var s = settings(); if (!s) return;
    var rows = s.names.map(function (n, i) {
      return '<div class="set-row"><div><div class="t">' + esc(n) + '</div><div class="s">' + esc(s.times[i]) + '</div></div>'
        + '<button class="sw ' + (s.prayers[i] ? "on" : "") + '" data-prayer="' + i + '"></button></div>';
    }).join("");

    body.innerHTML =
      '<div class="set-card">'
      + '<div class="set-row"><div><div class="t">إشعارات الصلاة</div><div class="s">تنبيه بوقت كل صلاة</div></div><button class="sw ' + (s.enabled ? "on" : "") + '" id="swOn"></button></div>'
      + '<div class="set-row"><div><div class="t">الصوت</div><div class="s">أذان كامل، أو إشعار صامت</div></div><button class="sw ' + (s.adhan ? "on" : "") + '" id="swAdhan"></button></div>'
      + '</div>'
      + '<div class="set-card">' + rows + '</div>'
      + '<div class="set-card"><div class="set-col"><div class="t">المؤذن</div><div class="s">صوت الأذان — اختار المؤذن اللي يعجبك</div><select class="set-sel" id="selMuezzin">'
      + (s.muezzins || []).map(function (m) { return '<option value="' + esc(m.id) + '"' + (m.id === s.muezzin ? " selected" : "") + '>' + esc(m.name) + '</option>'; }).join("")
      + '</select></div></div>'
      + '<div class="set-card">'
      + '<div class="set-col"><div class="t">المدينة</div><select class="set-sel" id="selCity">'
      + s.cities.map(function (c) { return '<option value="' + esc(c.id) + '"' + (c.id === s.city ? " selected" : "") + '>' + esc(c.name) + '</option>'; }).join("")
      + '</select></div>'
      + '<div class="set-col"><div class="t">طريقة الحساب</div><select class="set-sel" id="selMethod">'
      + s.methods.map(function (m) { return '<option value="' + esc(m.id) + '"' + (m.id === s.method ? " selected" : "") + '>' + esc(m.name) + '</option>'; }).join("")
      + '</select></div>'
      + '</div>'
      + '<div class="set-card">'
      + '<div class="set-row"><div><div class="t">إذن الإشعارات</div><div class="s" id="stNotif"></div></div><button class="set-btn" id="btnNotif">السماح</button></div>'
      + '<div class="set-row"><div><div class="t">المنبهات الدقيقة</div><div class="s" id="stExact"></div></div><button class="set-btn" id="btnExact">السماح</button></div>'
      + '<div class="set-row"><div><div class="t">البطارية</div><div class="s" id="stBatt"></div></div><button class="set-btn" id="btnBatt">فتح</button></div>'
      + '</div>'
      + '<div class="set-note">علشان الإشعار يجي في وقته بالظبط، خلي التطبيق شغال من غير قيود البطارية: من زرار «البطارية» فوق، أو من إعدادات الموبايل ← البطارية ← التطبيق ← غير مقيد. كمان لازم إذن الإشعارات والمنبهات الدقيقة يكونوا مسموحين.</div>'
      + '<div class="set-card"><div class="set-row"><div><div class="t">تجربة الأذان</div><div class="s">بيشغّل المؤذن المختار دلوقتي</div></div><button class="set-btn ghost" id="btnTest">تشغيل</button></div></div>'
      + '<details class="set-credit"><summary>مصادر الأذان ورخصه</summary>'
      + '<div>الحرم المكي — Seyfula Islam، رخصة CC BY 3.0، ويكيميديا كومنز</div>'
      + '<div>عبد الناصر حَرَّك (مصر) — أرشيف الإنترنت، علامة الملكية العامة 1.0</div>'
      + '<div>قطر — الدوحة — أرشيف الإنترنت، علامة الملكية العامة 1.0</div>'
      + '<div>المدينة — مسجد قباء (عبدالمجيد السريحي) — أرشيف الإنترنت، علامة الملكية العامة 1.0</div>'
      + '<div>المؤذن فؤاد — أرشيف الإنترنت، علامة الملكية العامة 1.0</div>'
      + '<div>الافتراضي — Aaqib Azeez، رخصة CC0، ويكيميديا كومنز</div>'
      + '</details>';

    [].forEach.call(body.querySelectorAll(".sw"), function (b) {
      b.onclick = function () { b.classList.toggle("on"); save(); };
    });
    body.querySelector("#selCity").onchange = save;
    body.querySelector("#selMethod").onchange = save;
    body.querySelector("#selMuezzin").onchange = save;
    body.querySelector("#btnNotif").onclick = function () { MushafNative.askNotifications(); setTimeout(function () { paint(status()); }, 900); };
    body.querySelector("#btnExact").onclick = function () { MushafNative.openExactAlarm(); setTimeout(function () { paint(status()); }, 900); };
    body.querySelector("#btnBatt").onclick = function () { MushafNative.openBattery(); setTimeout(function () { paint(status()); }, 900); };
    body.querySelector("#btnTest").onclick = function () { MushafNative.testAdhan(); };
    paint(status());
  }

  window.mushafSettingsChanged = function () { if (page.classList.contains("open")) render(); };
})();
