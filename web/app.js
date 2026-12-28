// Учёт смен — web version for iPhone (and any phone). No frameworks, works offline.
'use strict';

const APP_VERSION = '1.1.0';
const KEY = 'ucetsmen.data';
const DAY = 864e5;

// ---------------------------------------------------------------- helpers
const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => Array.from(r.querySelectorAll(s));
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const pad = (n) => String(n).padStart(2, '0');
const epochDay = (d) => Math.floor(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()) / DAY);
const fromED = (n) => { const u = new Date(n * DAY); return new Date(u.getUTCFullYear(), u.getUTCMonth(), u.getUTCDate()); };
const dayOf = (ms) => epochDay(new Date(ms));
const todayED = () => epochDay(new Date());
const weekStartED = (ed) => ed - ((fromED(ed).getDay() + 6) % 7);
const clock = (ms) => { const d = new Date(ms); return pad(d.getHours()) + ':' + pad(d.getMinutes()); };
const minToTime = (m) => pad(Math.floor(m / 60) % 24) + ':' + pad(m % 60);
const timeToMin = (t) => { const [h, m] = String(t || '0:0').split(':').map(Number); return (h || 0) * 60 + (m || 0); };
const edToISO = (ed) => { const d = fromED(ed); return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`; };
const isoToED = (s) => { const [y, m, d] = s.split('-').map(Number); return epochDay(new Date(y, m - 1, d)); };
const startOfED = (ed) => fromED(ed).getTime();

// ---------------------------------------------------------------- data
const DEF = () => ({
  v: 1,
  profile: { name: '', surname: '', position: 'CREW', workStartDay: null },
  settings: { lang: '', goalHours: 140, normHours: 8, reminderHours: 12, tutorialDone: false, promotionShown: true, planRemindMin: 60, reportDark: false, stillWorkingOk: 0 },
  shifts: [], plans: [],
});
let D = load();
function load() {
  const d = DEF();
  try {
    const j = JSON.parse(localStorage.getItem(KEY) || 'null');
    if (j) return { ...d, ...j, profile: { ...d.profile, ...j.profile }, settings: { ...d.settings, ...j.settings }, shifts: j.shifts || [], plans: j.plans || [] };
  } catch (e) { /* corrupt -> start fresh */ }
  return d;
}
function save() { try { localStorage.setItem(KEY, JSON.stringify(D)); } catch (e) { toast('⚠ ' + e.message); } }
function setSettings(p) { Object.assign(D.settings, p); save(); }

const S = () => STR[D.settings.lang || 'ru'];
const rateOf = (p) => POS[p]?.rate ?? POS.CREW.rate;
const posName = (p, lang) => POS[p]?.[lang || D.settings.lang || 'ru'] ?? '';
const dur = (min) => { const s = S(); min = Math.max(0, Math.round(min)); return `${Math.floor(min / 60)} ${s.h} ${pad(min % 60)} ${s.m}`; };
const hm = (min) => `${Math.floor(min / 60)}:${pad(Math.round(min) % 60)}`;
const money = (v) => (Math.round(v * 100) / 100).toFixed(2).replace('.', ',');
const dayMonth = (ed) => { const d = fromED(ed); return `${d.getDate()} ${S().monthsGen[d.getMonth()]}`; };
const wd = (ed) => S().weekShort[(fromED(ed).getDay() + 6) % 7];
const fullDate = (ed) => `${S().weekFull[(fromED(ed).getDay() + 6) % 7]}, ${dayMonth(ed)}`;
const relDay = (ed) => (ed === todayED() ? S().today : ed === todayED() + 1 ? S().tomorrow : `${wd(ed)}, ${dayMonth(ed)}`);

const current = () => D.shifts.find((s) => s.end == null) || null;
const shDur = (sh, now = Date.now()) => Math.max(0, (sh.end ?? now) - sh.start);
const shEarn = (sh, now = Date.now()) => shDur(sh, now) / 36e5 * sh.rate;
const shDay = (sh) => dayOf(sh.start);
const newId = () => { let id = Date.now(); while (D.shifts.some((s) => s.id === id) || D.plans.some((p) => p.id === id)) id++; return id; };
const planDur = (p) => (p.endMin > p.startMin ? p.endMin - p.startMin : p.endMin + 1440 - p.startMin);
const planStart = (p) => startOfED(p.day) + p.startMin * 6e4;
const planOn = (ed) => D.plans.find((p) => p.day === ed) || null;
const upcomingPlans = (now = Date.now()) => D.plans.filter((p) => planStart(p) + planDur(p) * 6e4 > now).sort((a, b) => planStart(a) - planStart(b));
const minutesByDay = (now = Date.now()) => { const m = {}; D.shifts.forEach((s) => { const k = shDay(s); m[k] = (m[k] || 0) + shDur(s, now) / 6e4; }); return m; };
const planRange = (p) => minToTime(p.startMin) + '–' + minToTime(p.endMin);

function startShift(at = Date.now(), manual = false) {
  if (current()) return;
  D.shifts.push({ id: newId(), start: at, end: null, note: '', manual, rate: rateOf(D.profile.position) });
  save();
}
function endShift() { const c = current(); if (!c) return; c.end = Math.max(Date.now(), c.start); save(); }
function upsertShift(sh) { const i = D.shifts.findIndex((s) => s.id === sh.id); if (i >= 0) D.shifts[i] = sh; else D.shifts.push(sh); save(); }
function deleteShift(id) { D.shifts = D.shifts.filter((s) => s.id !== id); save(); }
function savePlan(p) { D.plans = D.plans.filter((x) => x.id !== p.id && x.day !== p.day).concat(p); save(); }
function deletePlan(id) { D.plans = D.plans.filter((p) => p.id !== id); save(); }

function checkPromotion() {
  const p = D.profile;
  if (p.position !== 'HELPER' || p.workStartDay == null) return;
  const d = fromED(p.workStartDay); d.setMonth(d.getMonth() + 3);
  if (epochDay(d) <= todayED()) { p.position = 'CREW'; D.settings.promotionShown = false; const c = current(); if (c) c.rate = rateOf('CREW'); save(); }
}
const promoDay = (startED) => { const d = fromED(startED); d.setMonth(d.getMonth() + 3); return epochDay(d); };

// ---------------------------------------------------------------- icons (same shapes as the Android app)
const IC = {
  timer: '<circle cx="12" cy="13" r="8"/><path d="M12 9v4l2 2M10 2h4"/>',
  chart: '<path d="M4 20V10M10 20V4M16 20v-8M22 20H2"/>',
  list: '<path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>',
  cal: '<path d="M4 7a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2zM16 3v4M8 3v4M4 11h16"/>',
  gear: '<circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M4.9 4.9 7 7M17 17l2.1 2.1M2 12h3M19 12h3M4.9 19.1 7 17M17 7l2.1-2.1"/>',
  pen: '<path d="M4 20h4L19 9l-4-4L4 16v4z"/>', plus: '<path d="M12 5v14M5 12h14"/>', left: '<path d="M15 18l-6-6 6-6"/>', right: '<path d="M9 18l6-6-6-6"/>',
  check: '<path d="M5 12l5 5 9-10"/>', info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 7.5v.5"/>', export: '<path d="M12 3v12M7 10l5 5 5-5M5 21h14"/>',
  share: '<circle cx="6" cy="12" r="3"/><circle cx="18" cy="6" r="3"/><circle cx="18" cy="18" r="3"/><path d="M8.7 10.7l6.6-3.4M8.7 13.3l6.6 3.4"/>',
  copy: '<path d="M9 9h11v11H9zM15 9V4H4v11h5"/>', face: '<path d="M4 8V6a2 2 0 0 1 2-2h2M4 16v2a2 2 0 0 0 2 2h2M16 4h2a2 2 0 0 1 2 2v2M16 20h2a2 2 0 0 0 2-2v-2M9 10v.01M15 10v.01M9.5 15a3.5 3.5 0 0 0 5 0"/>',
  moon: '<path d="M12 3a7.5 7.5 0 0 0 8.3 12.4A9 9 0 1 1 12 3z"/>', help: '<circle cx="12" cy="12" r="9"/><path d="M9.5 9a2.5 2.5 0 1 1 3.5 2.3c-.6.3-1 .9-1 1.7M12 17v.01"/>',
  globe: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c2.5 2.6 3.8 5.6 3.8 9s-1.3 6.4-3.8 9c-2.5-2.6-3.8-5.6-3.8-9S9.5 5.6 12 3z"/>',
  arrow: '<path d="M5 12h14M13 6l6 6-6 6"/>', close: '<path d="M6 6l12 12M18 6L6 18"/>',
  trophy: '<path d="M8 21h8M12 17v4M7 4h10v5a5 5 0 0 1-10 0z"/><path d="M17 5h3v2a3 3 0 0 1-3 3M7 5H4v2a3 3 0 0 0 3 3"/>',
  calc: '<path d="M7 3h10a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM8 7h8v3H8zM8 14h.01M12 14h.01M16 14h.01M8 17.5h.01M12 17.5h.01M16 17.5h.01"/>', up: '<path d="M12 19V6M6 11l6-6 6 6"/>', home: '<path d="M4 11l8-7 8 7v9H4z"/><path d="M10 20v-6h4v6"/>',
  play: '<path d="M8 5.2v13.6a1 1 0 0 0 1.52.85l10.6-6.8a1 1 0 0 0 0-1.7L9.52 4.35A1 1 0 0 0 8 5.2z" fill="currentColor" stroke="none"/>',
};
const ic = (n, size = 20, color = 'currentColor', sw = 2) => `<svg class="ic" viewBox="0 0 24 24" style="width:${size}px;height:${size}px;color:${color};stroke-width:${sw}" aria-hidden="true">${IC[n]}</svg>`;

// ---------------------------------------------------------------- generic UI bits
function seg(opts, sel, act) {
  return `<div class="seg"><div class="pill" style="width:calc((100% - 8px) / ${opts.length});transform:translateX(${sel * 100}%)"></div>` +
    opts.map((o, i) => `<button class="${i === sel ? 'on' : ''}" data-act="${act}" data-i="${i}">${esc(o)}</button>`).join('') + '</div>';
}
const badge = (t, fg, bg) => `<span class="badge" style="color:${fg};background:${bg}">${esc(t)}</span>`;
function toast(t, ms = 2600) {
  const el = $('#toast');
  el.innerHTML = `<div class="toast">${t}</div>`;
  clearTimeout(toast._t);
  if (ms) toast._t = setTimeout(() => { el.innerHTML = ''; }, ms);
}
function openModal(html) { $('#modal').innerHTML = html; }
function closeModal() { $('#modal').innerHTML = ''; }
function confirmDialog(title, text, okLabel, onOk, danger = true) {
  const s = S();
  confirmDialog.ok = onOk;
  openModal(`<div class="overlay centerbox" data-act="closeModal"><div class="dialog col gap12" data-stop>
    <div style="font-size:19px;font-weight:700">${esc(title)}</div>${text ? `<div class="sub" style="font-size:15px;line-height:1.45">${text}</div>` : ''}
    <div class="row gap10" style="margin-top:8px"><button class="btn2 press" data-act="closeModal">${esc(s.cancel)}</button>
    <button class="btn press" style="height:52px;${danger ? '' : 'background:var(--acc)'}" data-act="confirmOk">${esc(okLabel)}</button></div></div></div>`);
}

// ---------------------------------------------------------------- routing
let route = 'lang';
let tab = 0;
let editProfile = false;
function decideRoute() {
  route = !D.settings.lang ? 'lang' : !D.profile.name ? 'reg' : !D.settings.tutorialDone ? 'tut' : 'main';
}
function render() {
  document.documentElement.lang = D.settings.lang || 'ru';
  const app = $('#app');
  if (route === 'lang') app.innerHTML = langScreen();
  else if (route === 'reg') app.innerHTML = regScreen();
  else if (route === 'tut') { app.innerHTML = tutScreen(); setupTut(); }
  else { app.innerHTML = mainShell(); renderPages(); setupPager(); applyPos(tab); }
}
function go(r) { route = r; render(); }

// ---------------------------------------------------------------- language
let langSel = 'ru';
function langScreen() {
  const s = STR[langSel];
  const opt = (code, name, sub) => `<button class="opt press ${langSel === code ? 'on' : ''}" style="height:76px;border-radius:20px" data-act="pickLang" data-v="${code}">
    <span style="width:44px;height:44px;border-radius:22px;background:var(--s3);display:flex;align-items:center;justify-content:center;font-weight:700;color:#D4D4D4">${code.toUpperCase()}</span>
    <span class="grow col"><b style="font-size:17px;font-weight:600">${name}</b><span class="sub">${sub}</span></span><span class="radio"><i></i></span></button>`;
  return `<div class="screen" style="padding:calc(var(--sat) + 40px) 24px calc(28px + var(--sab))">
    <div style="width:64px;height:64px;border-radius:20px;background:var(--acc);display:flex;align-items:center;justify-content:center">${ic('globe', 34, '#fff')}</div>
    <div class="col gap6 fade-up" style="margin-top:28px;min-height:128px" key="${langSel}">
      <div class="h1" style="font-size:30px">${s.chooseLang}</div><div class="h1" style="font-size:30px;color:#6E6E6E">${s.chooseLangOther}</div>
      <div class="sub" style="font-size:14px;margin-top:6px">${s.langHint}</div></div>
    <div class="col gap12" style="margin-top:28px">${opt('ru', 'Русский', 'Russian')}${opt('az', 'Azərbaycan dili', 'Azerbaijani')}</div>
    <div class="grow"></div><button class="btn press" style="height:60px;border-radius:30px" data-act="langNext">${s.next}</button></div>`;
}

// ---------------------------------------------------------------- registration
let reg = null;
function regScreen() {
  const s = S();
  if (!reg) reg = { name: D.profile.name, surname: D.profile.surname, position: D.profile.position, start: D.profile.workStartDay ?? todayED(), err: false };
  const posOpt = (p) => `<button class="opt press ${reg.position === p ? 'on' : ''}" data-act="pickPos" data-v="${p}" style="border-radius:16px">
    <span class="radio"><i></i></span><span class="grow col"><b style="font-size:15px;font-weight:600">${posName(p)}</b>
    <span class="small">${posName(p, D.settings.lang === 'az' ? 'ru' : 'az')}</span></span>
    <span class="col" style="align-items:flex-end"><span class="num" style="font-size:17px">${money(rateOf(p))} ₼</span><span class="tiny">${s.perHour}</span></span></button>`;
  const helper = reg.position === 'HELPER';
  return `<div class="screen"><div class="scroll" style="padding:28px 20px 12px"><div class="col gap20">
    <div class="col gap4"><div class="h1">${s.regTitle}</div><div class="sub">${s.regSub}</div></div>
    <div class="row gap10"><label class="grow"><span class="label" style="${reg.err ? 'color:var(--accHi)' : ''}">${s.name}</span>
      <input class="field" id="rName" value="${esc(reg.name)}" placeholder="${s.namePh}" autocomplete="given-name"></label>
      <label class="grow"><span class="label">${s.surname}</span><input class="field" id="rSurname" value="${esc(reg.surname)}" placeholder="${s.surnamePh}" autocomplete="family-name"></label></div>
    <div class="col gap8"><span class="small">${s.position}</span>${['TRAINER', 'CREW', 'HELPER'].map(posOpt).join('')}</div>
    ${helper ? `<div class="fade-up col gap10" style="background:var(--blueBg);border:1px solid var(--blueLine);border-radius:16px;padding:14px">
      <div class="row gap10" style="align-items:flex-start">${ic('info', 20, 'var(--blue)')}<span style="font-size:13px;line-height:18px;color:#D6DEF0">${s.helperInfo}</span></div>
      <div class="row gap10"><span class="grow" style="font-size:13px;color:#B8C2DA">${s.workStart}</span>
        <input type="date" class="field" style="width:auto;height:44px" id="rStart" value="${edToISO(reg.start)}" data-change="regDate"></div>
      <span style="font-size:12px;color:var(--blue)">${s.promoOn(dayMonth(promoDay(reg.start)) + ' ' + fromED(promoDay(reg.start)).getFullYear())}</span></div>` : ''}
  </div></div><div style="padding:8px 20px calc(20px + var(--sab))"><button class="btn press" style="height:60px;border-radius:30px" data-act="regDone">${s.startWork}</button></div></div>`;
}
function readReg() { const n = $('#rName'); if (n) { reg.name = n.value; reg.surname = $('#rSurname').value; } }

// ---------------------------------------------------------------- tutorial
let tutPage = 0;
function tutIllustration(i) {
  const bubble = (icon, bg, color = '#fff', label = '', size = 96) => `<div class="col ac gap8"><div style="width:${size}px;height:${size}px;border-radius:50%;background:${bg};display:flex;align-items:center;justify-content:center">${ic(icon, size * 0.46, color)}</div>${label ? `<div style="width:26px;height:26px;border-radius:13px;background:var(--s3);display:flex;align-items:center;justify-content:center;font-weight:700;font-size:13px">${label}</div>` : ''}</div>`;
  const arrow = `<div style="padding:0 10px 34px">${ic('arrow', 28, 'var(--t3)')}</div>`;
  switch (i) {
    case 0: return `<div style="width:150px;height:150px;border-radius:40px;background:var(--acc);display:flex;align-items:center;justify-content:center">${ic('timer', 84, '#fff')}</div>`;
    case 1: return `<div class="row">${bubble('play', 'var(--acc)', '#fff', '1')}${arrow}${bubble('face', 'var(--s3)', '#fff', '2')}</div>`;
    case 2: return `<div class="row">${bubble('face', 'var(--s3)', '#fff', '1')}${arrow}${bubble('check', 'var(--acc)', '#fff', '2')}</div>`;
    case 3: return bubble('timer', '#2A2440', '#B8A6FF', '', 130);
    case 4: return bubble('pen', 'var(--amberBg)', 'var(--amber)', '', 130);
    default: return bubble('cal', 'var(--greenBg)', 'var(--green)', '', 130);
  }
}
function tutScreen() {
  const s = S();
  return `<div class="screen"><div class="row" style="padding:12px 20px"><span class="grow small" style="font-size:14px;font-weight:600">${s.howTo}</span>
    <button class="press" style="padding:8px 12px;color:var(--t3);font-size:14px" data-act="tutDone">${s.tutSkip}</button></div>
    <div class="grow" style="overflow:hidden;position:relative"><div class="track" id="tutTrack" style="width:${s.tut.length * 100}%">
    ${s.tut.map(([t, d], i) => `<div class="col ac jc" style="width:${100 / s.tut.length}%;padding:0 28px;text-align:center">
      <div style="height:220px;display:flex;align-items:center;justify-content:center">${tutIllustration(i)}</div>
      <div style="font-size:26px;font-weight:700;line-height:32px;margin-top:28px">${t}</div>
      <div style="font-size:16px;line-height:23px;color:#CFCFCF;margin-top:12px">${d}</div></div>`).join('')}
    </div></div><div class="dots">${s.tut.map((_, i) => `<i class="${i === tutPage ? 'on' : ''}"></i>`).join('')}</div>
    <div style="padding:0 20px calc(20px + var(--sab))"><button class="btn press" id="tutBtn" data-act="tutNext"></button></div></div>`;
}
function setupTut() {
  const s = S();
  const track = $('#tutTrack');
  const upd = () => {
    track.style.transform = `translateX(${-tutPage * (100 / s.tut.length)}%)`;
    $$('.dots i').forEach((d, i) => d.classList.toggle('on', i === tutPage));
    $('#tutBtn').innerHTML = tutPage === s.tut.length - 1 ? s.tutDone : s.tutNext + ' ' + ic('arrow', 18, '#fff');
  };
  swipe(track, (dir) => { tutPage = Math.max(0, Math.min(s.tut.length - 1, tutPage + dir)); upd(); });
  setupTut.upd = upd;
  upd();
}

// ---------------------------------------------------------------- main shell + pager
const TABS = () => { const s = S(); return [['timer', s.tabTimer], ['chart', s.tabStats], ['cal', s.tabPlan], ['list', s.tabHistory]]; };
function mainShell() {
  return `<div class="pager"><div class="track" id="track">${[0, 1, 2, 3].map((i) => `<div class="page" id="page${i}"></div>`).join('')}</div>
    <nav class="glass" aria-label="tabs"><div class="ind" id="ind" style="width:calc((100% - 12px) / 4)"></div>
    ${TABS().map(([icn, l], i) => `<button data-act="tab" data-i="${i}">${ic(icn, 22)}${esc(l)}</button>`).join('')}</nav></div>`;
}
function renderPages() {
  if (route !== 'main') return;
  const fns = [timerPage, statsPage, planPage, historyPage];
  fns.forEach((fn, i) => {
    const el = $('#page' + i);
    if (!el) return;
    const sc = el.querySelector('.scroll');
    const top = sc ? sc.scrollTop : 0;
    el.innerHTML = fn();
    const sc2 = el.querySelector('.scroll');
    if (sc2) sc2.scrollTop = top;
  });
  tick(true);
}
function refresh() { if (route === 'main') renderPages(); else render(); }
function applyPos(p) {
  const track = $('#track'), ind = $('#ind');
  if (!track) return;
  // The browser may scroll a clipped container when it focuses something inside; keep it pinned.
  track.parentElement.scrollLeft = 0;
  track.style.transform = `translateX(${-p * 25}%)`;
  ind.style.transform = `translateX(${p * 100}%)`;
  $$('.glass button').forEach((b, i) => b.classList.toggle('on', Math.round(p) === i));
  $$('.page').forEach((pg, i) => { pg.style.opacity = String(1 - Math.min(1, Math.abs(p - i)) * 0.5); });
}
function setTab(i) { tab = Math.max(0, Math.min(3, i)); applyPos(tab); }
function setupPager() {
  const track = $('#track'), ind = $('#ind');
  track.parentElement.addEventListener('scroll', (e) => { e.currentTarget.scrollLeft = 0; });
  swipe(track, (dir) => setTab(tab + dir), (dx) => {
    let d = dx; if ((tab === 0 && d > 0) || (tab === 3 && d < 0)) d *= 0.3;
    track.classList.add('drag'); ind.classList.add('drag');
    applyPos(tab - d / track.parentElement.clientWidth);
  }, () => { track.classList.remove('drag'); ind.classList.remove('drag'); applyPos(tab); });
}
/** Horizontal swipe detection that leaves vertical scrolling alone. */
function swipe(el, onSwipe, onMove, onEnd) {
  let x0 = 0, y0 = 0, dx = 0, lock = null;
  el.addEventListener('touchstart', (e) => { const t = e.touches[0]; x0 = t.clientX; y0 = t.clientY; dx = 0; lock = null; }, { passive: true });
  el.addEventListener('touchmove', (e) => {
    const t = e.touches[0]; const ddx = t.clientX - x0, ddy = t.clientY - y0;
    if (lock === null && (Math.abs(ddx) > 8 || Math.abs(ddy) > 8)) lock = Math.abs(ddx) > Math.abs(ddy) ? 'x' : 'y';
    if (lock !== 'x') return;
    e.preventDefault(); dx = ddx; onMove && onMove(dx);
  }, { passive: false });
  el.addEventListener('touchend', () => {
    if (lock === 'x') { if (dx < -60) onSwipe(1); else if (dx > 60) onSwipe(-1); }
    onEnd && onEnd(); lock = null; dx = 0;
  });
}

// ---------------------------------------------------------------- timer page
function dialHTML() {
  const ticks = [];
  for (let i = 0; i < 60; i++) {
    const major = i % 5 === 0, a = (i * 6 - 90) * Math.PI / 180, half = major ? 6 : 4, r = 120;
    const x1 = 140 + Math.cos(a) * (r - half), y1 = 140 + Math.sin(a) * (r - half), x2 = 140 + Math.cos(a) * (r + half), y2 = 140 + Math.sin(a) * (r + half);
    ticks.push(`<line id="tk${i}" x1="${x1.toFixed(1)}" y1="${y1.toFixed(1)}" x2="${x2.toFixed(1)}" y2="${y2.toFixed(1)}" stroke="${major ? '#8A8A8A' : '#3A3A3A'}" stroke-width="${major ? 2.5 : 1.4}" data-c="${major ? '#8A8A8A' : '#3A3A3A'}"/>`);
  }
  const s = S();
  return `<div class="dial" id="dial"><div class="crown1"></div><div class="crown2"></div>
    <svg class="face" width="280" height="280" viewBox="0 0 280 280" aria-hidden="true">
      <circle cx="140" cy="140" r="134" fill="#181818"/><circle cx="140" cy="140" r="134" fill="none" stroke="#262626" stroke-width="5"/>
      <circle id="goalArc" cx="140" cy="140" r="134" fill="none" stroke="#E5484D" stroke-width="5" stroke-linecap="round" stroke-dasharray="0 842" transform="rotate(-90 140 140)" style="transition:stroke-dasharray .6s linear"/>
      ${ticks.join('')}<circle id="secDot" cx="140" cy="20" r="0" fill="#fff"/></svg>
    <div class="pulsering"></div>
    <button class="core" data-act="coreTap" aria-label="${esc(s.endShift)}">
      <div class="idle gap8">${ic('play', 40, '#fff')}<span style="font-size:19px;font-weight:700;line-height:22px;text-align:center">${s.startShift}</span></div>
      <div class="live gap4"><span class="num" id="hm" style="font-size:44px;line-height:46px;letter-spacing:-1px">00:00</span>
        <span class="num" id="ss" style="font-size:20px;color:var(--acc)">00</span><span id="leftTxt" style="font-size:11px;color:var(--t3);width:150px;text-align:center;margin-top:2px"></span></div>
    </button></div>`;
}
function timerPage() {
  const s = S(), cur = current(), now = Date.now(), t = todayED();
  const ws = weekStartED(t), msStart = epochDay(new Date(fromED(t).getFullYear(), fromED(t).getMonth(), 1));
  const done = D.shifts.filter((x) => x.end != null);
  const weekMin = done.filter((x) => shDay(x) >= ws).reduce((a, x) => a + shDur(x) / 6e4, 0);
  const monthMin = done.filter((x) => shDay(x) >= msStart).reduce((a, x) => a + shDur(x) / 6e4, 0);
  const next = upcomingPlans(now)[0];
  const long = cur && shDur(cur, now) > D.settings.reminderHours * 36e5 && D.settings.stillWorkingOk !== cur.id;
  const installTip = !isStandalone() && !D.settings.installTipHidden;
  return `<div class="col" style="height:100%;padding-bottom:calc(96px + var(--sab))">
    <div class="row" style="padding:20px 24px 0"><div class="grow col gap4"><span class="sub">${fullDate(t)}</span><span class="title">${s.myShifts}</span></div>
      <button class="iconbtn press" data-act="settings" aria-label="${s.settings}">${ic('gear', 20, '#D4D4D4')}</button></div>
    ${recapCardHTML()}
    ${installTip ? `<div style="padding:12px 20px 0"><button class="banner press" style="width:100%;background:var(--blueBg);border:1px solid var(--blueLine);text-align:left" data-act="installInfo">${ic('home', 20, 'var(--blue)')}<span class="grow" style="font-size:13px;color:#D6DEF0">${s.install}</span>${ic('right', 16, 'var(--blue)')}</button></div>` : ''}
    ${long ? `<div style="padding:12px 20px 0"><div class="banner" style="background:var(--amberBg);flex-wrap:wrap"><span class="grow" style="font-size:13px;color:#F3DFAE"><b>${s.stillWorkingTitle}</b> ${s.stillWorkingText(Math.floor(shDur(cur, now) / 36e5))}</span>
      <div class="row gap8" style="width:100%"><button class="btn2 press" style="height:40px" data-act="stillOk">${s.yesWorking}</button><button class="btn press" style="height:40px" data-act="editCur">${s.fixEnd}</button></div></div></div>` : ''}
    <div class="grow col ac jc gap20" style="padding:0 24px">
      <div class="col ac jc gap6" style="height:60px">${cur
        ? `<div class="row gap8" style="background:#13261A;border-radius:20px;padding:6px 14px"><i style="width:8px;height:8px;border-radius:4px;background:var(--green)"></i><span style="font-size:13px;font-weight:600;color:var(--green)">${s.shiftRunning}</span></div>
           <span class="sub">${s.startedAt(clock(cur.start))} · ${s.goal(D.settings.normHours)}</span>`
        : `<span class="sub" style="font-size:15px">${s.notWorkedToday}</span><span class="row gap6" style="font-size:13px;font-weight:600;color:var(--accHi)">${ic('face', 16, 'var(--accHi)')}${s.hintBefore}</span>`}</div>
      ${dialHTML()}
      <div class="col gap10" style="width:100%">${cur
        ? `<div class="row gap14"><button class="btn2 press" style="height:60px;border-radius:30px;flex:1" data-act="editCur">${ic('pen', 18)}${s.editStart}</button>
             <button class="btn press" style="height:60px;border-radius:30px;flex:1.4" data-act="askEnd">${s.endShift}</button></div>
           <span class="row gap6 jc" style="font-size:12px;color:var(--t3)">${ic('face', 15, 'var(--t3)')}${s.hintAfter}</span>`
        : `${next ? `<button class="list-row press" style="border:1px solid var(--line)" data-act="tab" data-i="2">
              <span style="width:36px;height:36px;border-radius:10px;background:var(--greenBg);display:flex;align-items:center;justify-content:center">${ic('cal', 20, 'var(--green)')}</span>
              <span class="grow col"><span class="small ellipsis">${s.nextShift} · ${relDay(next.day)}</span><span class="num" style="font-size:16px">${planRange(next)}</span></span>
              <span class="num" style="color:var(--green)">${money(planDur(next) / 60 * rateOf(D.profile.position))} ₼</span></button>` : ''}
           <div class="row gap12"><div class="card grow col gap4" style="padding:14px 16px;border-radius:16px"><span class="small">${s.week}</span><b style="font-size:20px">${dur(weekMin)}</b></div>
             <div class="card grow col gap4" style="padding:14px 16px;border-radius:16px"><span class="small">${s.month}</span><b style="font-size:20px">${dur(monthMin)}</b></div></div>`}
      </div></div></div>`;
}
let lastSec = -1;
/** Updates only the dial texts and ticks; runs several times a second while a shift is running. */
function tick(force) {
  if (route !== 'main') return;
  const dial = $('#dial'); if (!dial) return;
  const cur = current(), now = Date.now(), s = S();
  dial.classList.toggle('run', !!cur);
  const el = cur ? shDur(cur, now) : 0, sec = Math.floor(el / 1000);
  if (!force && sec === lastSec) return;
  lastSec = sec;
  const norm = D.settings.normHours;
  $('#hm').textContent = pad(Math.floor(sec / 3600)) + ':' + pad(Math.floor(sec / 60) % 60);
  $('#ss').textContent = pad(sec % 60) + ' ' + s.sec;
  const leftMin = Math.max(0, norm * 60 - Math.floor(el / 6e4));
  $('#leftTxt').textContent = leftMin > 0 ? s.toGoal(dur(leftMin)) : s.goalDone;
  const G = 2 * Math.PI * 134;
  $('#goalArc').setAttribute('stroke-dasharray', `${(Math.min(1, el / (norm * 36e5)) * G).toFixed(1)} ${G.toFixed(1)}`);
  const lit = cur ? sec % 60 : -1;
  for (let i = 0; i < 60; i++) { const t = $('#tk' + i); t.setAttribute('stroke', i <= lit ? '#E5484D' : t.dataset.c); }
  const dot = $('#secDot');
  if (cur) { const a = (sec % 60) / 60 * 2 * Math.PI - Math.PI / 2; dot.setAttribute('cx', (140 + 120 * Math.cos(a)).toFixed(1)); dot.setAttribute('cy', (140 + 120 * Math.sin(a)).toFixed(1)); dot.setAttribute('r', '6'); } else dot.setAttribute('r', '0');
}

// ---------------------------------------------------------------- stats page
let statsView = 0, wOff = 0, mOff = 0, yOff = 0;
function periodHeader(title, sub, canNext, actPrev, actNext) {
  return `<div class="row"><button class="iconbtn press" data-act="${actPrev}">${ic('left', 20, '#D4D4D4')}</button>
    <div class="grow col ac"><span style="font-size:30px;font-weight:600">${title}</span><span class="sub">${sub}</span></div>
    <button class="iconbtn press" data-act="${canNext ? actNext : ''}">${ic('right', 20, canNext ? '#D4D4D4' : '#4A4A4A')}</button></div>`;
}
function statsPage() {
  const s = S();
  const body = statsView === 0 ? weekView() : statsView === 1 ? monthView() : yearView();
  return `<div class="scroll pad"><div class="col gap16"><div class="row"><div class="title grow">${s.stats}</div><button class="iconbtn press" data-act="calc" aria-label="${s.calcTitle}">${ic('calc', 20, '#D4D4D4')}</button></div>${seg([s.week, s.month, s.year], statsView, 'statsView')}<div class="col gap16 fade-up" key="${statsView}">${body}</div></div></div>`;
}
function weekView() {
  const s = S(), byDay = minutesByDay(), start = weekStartED(todayED()) - wOff * 7, norm = D.settings.normHours;
  const days = [0, 1, 2, 3, 4, 5, 6].map((i) => start + i), mins = days.map((d) => byDay[d] || 0);
  const total = mins.reduce((a, b) => a + b, 0), worked = mins.filter((m) => m > 0).length;
  const over = mins.reduce((a, m) => a + Math.max(0, m - norm * 60), 0);
  const earned = D.shifts.filter((x) => shDay(x) >= start && shDay(x) < start + 7).reduce((a, x) => a + shEarn(x), 0);
  const maxV = Math.max(10, Math.max(...mins) / 60 + 1), H = 180;
  const bars = days.map((d, i) => {
    const v = mins[i] / 60, col = d === todayED() ? '#7A2E31' : v > norm ? 'var(--accHi)' : 'var(--acc)';
    return `<div class="bar">${mins[i] > 0 ? `<span style="font-size:11px;font-weight:600;color:#D4D4D4">${hm(mins[i])}</span><i style="height:${Math.max(4, v / maxV * H)}px;background:${col}"></i>` : ''}</div>`;
  }).join('');
  const gy = 200 * (1 - norm / maxV);
  return `${periodHeader(dur(total), `${fromED(start).getDate()} – ${dayMonth(start + 6)}`, wOff > 0, 'wPrev', 'wNext')}
    <div class="card2" style="padding:18px 14px 12px;border-radius:20px"><div class="chart"><div class="goal" style="top:${gy}px"></div><span class="goaltxt" style="top:${Math.max(0, gy - 16)}px">${s.goalLine(norm)}</span>${bars}</div>
    <div class="xl">${days.map((d) => `<span style="${d === todayED() ? 'color:var(--text)' : ''}">${wd(d)}</span>`).join('')}</div></div>
    <div class="row gap10">${[[s.shiftsCount, worked], [s.average, worked ? dur(total / worked) : '—'], [s.overNorm(norm), '+' + dur(over)]].map(([l, v], i) => `<div class="card grow col gap4 p12"><span class="tiny">${l}</span><b style="font-size:17px;${i === 2 ? 'color:var(--accHi)' : ''}">${v}</b></div>`).join('')}</div>
    <div class="card row" style="padding:14px 16px;border-radius:14px"><div class="grow col gap4"><span class="sub">${s.earnedWeek}</span><span class="tiny muted">${posName(D.profile.position)} · ${money(rateOf(D.profile.position))} ₼ × ${dur(total)}</span></div>
      <span class="num" style="font-size:20px;color:var(--green)">${money(earned)} ₼</span></div>`;
}
function monthView() {
  const s = S(), now = new Date(), y = now.getFullYear(), m = now.getMonth() - mOff;
  const first = new Date(y, m, 1), fED = epochDay(first), len = new Date(first.getFullYear(), first.getMonth() + 1, 0).getDate(), t = todayED();
  const byDay = minutesByDay(), days = Array.from({ length: len }, (_, i) => fED + i);
  const total = days.reduce((a, d) => a + (byDay[d] || 0), 0);
  const inMonth = D.shifts.filter((x) => shDay(x) >= fED && shDay(x) < fED + len);
  const earned = inMonth.reduce((a, x) => a + shEarn(x), 0), cur = mOff === 0;
  const forecast = cur ? earned / now.getDate() * len : earned;
  const goal = D.settings.goalHours * 60, pct = goal ? Math.min(100, Math.floor(total * 100 / goal)) : 0, left = Math.max(0, goal - total);
  const mName = s.monthsNom[first.getMonth()];
  const lead = (first.getDay() + 6) % 7;
  const cells = Array(lead).fill('<div></div>').concat(days.map((d) => {
    const min = byDay[d] || 0, fut = d > t, plan = planOn(d);
    const bg = fut ? 'var(--s1)' : min === 0 ? 'var(--s3)' : min < 420 ? '#6A272A' : min <= 510 ? '#B23A3F' : 'var(--acc)';
    const border = d === t ? 'box-shadow:inset 0 0 0 2px var(--green)' : fut && plan ? 'box-shadow:inset 0 0 0 1.5px rgba(229,72,77,.7)' : '';
    const fg = min === 0 || fut ? 'var(--t3)' : '#fff';
    const small = min > 0 ? hm(min) : plan ? `<span style="color:var(--accHi)">${hm(planDur(plan))}</span>` : '';
    return `<button class="d press" style="background:${bg};color:${fg};${border}" data-act="calDay" data-d="${d}">${fromED(d).getDate()}<small>${small}</small></button>`;
  })).join('');
  return `${periodHeader(mName, String(first.getFullYear()), mOff > 0, 'mPrev', 'mNext')}
    ${mOff > 0 && inMonth.length ? `<button class="row gap8 jc press" style="height:48px;border-radius:16px;background:var(--accSoft);border:1px solid #5A2427;font-size:14px;font-weight:600" data-act="openRecap" data-y="${first.getFullYear()}" data-m="${first.getMonth()}">${ic('trophy', 18, 'var(--accHi)')}${s.monthRecap} · ${mName}</button>` : ''}
    <div class="row p14" style="background:var(--greenBg);border:1px solid var(--greenLine);border-radius:18px"><div class="grow col gap4">
      <span class="small" style="color:var(--greenText)">${s.earnedIn(mName)}</span><span class="num" style="font-size:30px;color:var(--green)">${money(earned)} ₼</span>
      <span class="small" style="color:var(--greenText)">${dur(total)} · ${s.shiftsCount.toLowerCase()}: ${inMonth.length}</span></div>
      ${cur ? `<div class="col gap4" style="align-items:flex-end"><span class="tiny" style="color:var(--greenText)">${s.forecast}</span><b style="font-size:16px">≈ ${money(forecast)} ₼</b><span class="tiny" style="color:var(--greenText)">${s.toMonthEnd}</span></div>` : ''}</div>
    <div class="card col gap10 p14"><div class="row"><span class="grow sub">${s.monthGoal}</span>
      <button class="row gap6 press" style="height:32px;padding:0 12px;border-radius:16px;border:1px solid var(--line2);font-size:13px;font-weight:600" data-act="editGoal">${D.settings.goalHours} ${s.hoursShort} ${ic('pen', 13)}</button></div>
      <div style="height:10px;border-radius:5px;background:var(--line);overflow:hidden"><div style="height:10px;border-radius:5px;background:var(--acc);width:${pct}%;transition:width .7s var(--ease)"></div></div>
      <div class="row"><span class="grow" style="font-size:12px;font-weight:600">${pct}% · ${s.left(dur(left))}</span><span class="small">${s.aboutShifts(Math.ceil(left / (D.settings.normHours * 60)))}</span></div></div>
    <div class="card2 col gap6" style="padding:14px 12px"><div class="row" style="padding:2px 4px"><b class="grow" style="font-size:15px">${mName} ${first.getFullYear()}</b><span class="small">${s.tapDay}</span></div>
      <div class="cal">${s.weekShort.map((w) => `<span class="wd">${w}</span>`).join('')}${cells}</div>
      <div class="legend" style="margin-top:6px"><span><i style="background:var(--s3)"></i>${s.legendOff}</span><span><i style="background:#6A272A"></i>${s.legendLow}</span>
        <span><i style="background:#B23A3F"></i>${s.legendMid}</span><span><i style="background:var(--acc)"></i>${s.legendHigh}</span><span><i style="box-shadow:inset 0 0 0 1.5px var(--acc)"></i>${s.planned}</span></div></div>`;
}
function yearView() {
  const s = S(), year = new Date().getFullYear() - yOff;
  const months = Array.from({ length: 12 }, (_, m) => D.shifts.filter((x) => { const d = new Date(x.start); return d.getFullYear() === year && d.getMonth() === m; }).reduce((a, x) => a + shDur(x) / 6e4, 0));
  const total = months.reduce((a, b) => a + b, 0), maxH = Math.max(10, Math.max(...months) / 60 * 1.15);
  const earned = D.shifts.filter((x) => new Date(x.start).getFullYear() === year).reduce((a, x) => a + shEarn(x), 0);
  const count = D.shifts.filter((x) => new Date(x.start).getFullYear() === year).length;
  return `${periodHeader(dur(total), String(year), yOff > 0, 'yPrev', 'yNext')}
    <div class="card2" style="padding:18px 10px 12px;border-radius:20px"><div class="row sb" style="height:180px;align-items:flex-end">
      ${months.map((m) => `<div class="col ac" style="width:22px;justify-content:flex-end;height:100%;gap:2px">${m > 0 ? `<span style="font-size:9px;color:#D4D4D4">${Math.floor(m / 60)}</span><i style="width:22px;height:${Math.max(3, m / 60 / maxH * 160)}px;border-radius:6px 6px 2px 2px;background:var(--acc)"></i>` : ''}</div>`).join('')}</div>
      <div class="row sb" style="padding-top:8px">${s.monthsNom.map((n) => `<span style="width:22px;text-align:center;font-size:11px;color:var(--t2)">${n[0]}</span>`).join('')}</div></div>
    <div class="card row" style="padding:14px 16px;border-radius:14px"><div class="grow col gap4"><span class="sub">${s.earnedYear}</span><span class="tiny muted">${s.shiftsCount}: ${count}</span></div>
      <span class="num" style="font-size:20px;color:var(--green)">${money(earned)} ₼</span></div>`;
}

// ---------------------------------------------------------------- plan page
function planPage() {
  const s = S(), t = todayED(), ws = weekStartED(t), rate = rateOf(D.profile.position);
  const weekMin = (st) => [0, 1, 2, 3, 4, 5, 6].reduce((a, k) => a + (planOn(st + k) ? planDur(planOn(st + k)) : 0), 0);
  const days = Array.from({ length: 14 }, (_, i) => ws + i).filter((d) => d >= t);
  const rows = days.map((d, i) => {
    const p = planOn(d), header = i === 0 || d === ws + 7 ? `<div class="small" style="font-weight:600;margin:6px 0 0 4px">${(d < ws + 7 ? s.thisWeek : s.nextWeek).toUpperCase()}</div>` : '';
    return header + `<button class="list-row press" style="background:${p ? 'var(--s1)' : 'var(--s2)'};${d === t ? 'box-shadow:inset 0 0 0 1.5px rgba(74,222,128,.6)' : ''}" data-act="planDay" data-d="${d}">
      <span class="datebox" style="${p ? 'background:var(--accSoft)' : ''}"><b>${fromED(d).getDate()}</b><span>${wd(d).toLowerCase()}</span></span>
      <span class="grow col gap4">${p
        ? `<span class="row gap6"><span class="num" style="font-size:15px">${planRange(p)}</span>${p.endMin <= p.startMin ? badge('+1', 'var(--blue)', '#20263A') : ''}</span>
           <span class="small ellipsis">${d === t ? s.today + ' · ' : ''}${dur(planDur(p))} · ${money(planDur(p) / 60 * rate)} ₼${p.note ? ' · ' + esc(p.note) : ''}</span>`
        : `<span style="color:var(--t3);font-size:14px">${d === t ? s.today : s.legendOff}</span>`}</span>${ic(p ? 'pen' : 'plus', 18, p ? 'var(--t3)' : 'var(--t2)')}</button>`;
  }).join('');
  const sumCard = (label, st) => { const m = weekMin(st); return `<div class="grow col gap4 p12" style="background:var(--greenBg);border:1px solid var(--greenLine);border-radius:16px">
    <span class="tiny" style="color:var(--greenText)">${label}</span><b style="font-size:17px">${dur(m)}</b><span style="font-size:12px;font-weight:600;color:var(--green)">${s.expected} ${money(m / 60 * rate)} ₼</span></div>`; };
  const opts = [0, 30, 60, 120];
  return `<div class="scroll pad"><div class="col gap12">
    <div class="row"><div class="grow col"><span class="title">${s.planTitle}</span><span class="sub">${s.planSub}</span></div>
      <button class="iconbtn press" data-act="sharePlan" aria-label="${s.share}">${ic('share', 20, '#D4D4D4')}</button></div>
    <div class="row gap10">${sumCard(s.thisWeek, ws)}${sumCard(s.nextWeek, ws + 7)}</div>
    ${rows}
    <button class="btn2 press" style="height:48px" data-act="copyWeek">${ic('copy', 18)}${s.copyWeek}</button>
    <div class="card col gap12 p16"><div class="row gap10">${ic('cal', 22, 'var(--green)')}<b class="grow" style="font-size:15px">${s.toCalendar}</b></div>
      <span class="small" style="line-height:1.45">${s.calendarHint}</span>
      <span class="small">${s.remindBefore}</span>${seg(opts.map((o) => (o === 0 ? s.off : o < 60 ? `${o} ${s.m}` : `${o / 60} ${s.h}`)), Math.max(0, opts.indexOf(D.settings.planRemindMin)), 'remindOpt')}
      <button class="btn press" style="height:50px;background:#1E6B3A" data-act="toCalendar">${ic('cal', 18, '#fff')}${s.toCalendar}</button></div>
  </div></div>`;
}
function timeTemplates() {
  const r = (m) => (Math.round(m / 15) * 15) % 1440;
  const pairs = D.shifts.filter((x) => x.end != null).map((x) => { const a = new Date(x.start), b = new Date(x.end); return [r(a.getHours() * 60 + a.getMinutes()), r(b.getHours() * 60 + b.getMinutes())]; })
    .concat(D.plans.map((p) => [p.startMin, p.endMin])).filter(([a, b]) => a !== b);
  const cnt = {}; pairs.forEach((p) => { const k = p.join('-'); cnt[k] = (cnt[k] || 0) + 1; });
  const top = Object.keys(cnt).sort((a, b) => cnt[b] - cnt[a]).map((k) => k.split('-').map(Number));
  const all = top.concat([[600, 1080], [840, 1320], [1320, 360]]); const seen = new Set();
  return all.filter((p) => { const k = p.join('-'); if (seen.has(k)) return false; seen.add(k); return true; }).slice(0, 3);
}
let planEd = null;
function openPlanEditor(day) {
  const ex = planOn(day), tpl = timeTemplates();
  planEd = { day, id: ex ? ex.id : null, start: ex ? ex.startMin : tpl[0][0], end: ex ? ex.endMin : tpl[0][1], note: ex ? ex.note : '' };
  renderPlanEditor();
}
function renderPlanEditor() {
  const s = S(), p = planEd, d = p.end > p.start ? p.end - p.start : p.end + 1440 - p.start, tpl = timeTemplates();
  openModal(`<div class="overlay" data-act="closeModal"><div class="sheet col gap14" data-stop><div class="handle"></div>
    <div class="col"><span class="small">${s.addPlan}</span><b style="font-size:18px">${fullDate(p.day)}</b></div>
    <div class="row gap10"><label class="grow"><span class="label">${s.start}</span><input type="time" class="field big" value="${minToTime(p.start)}" data-change="peStart"></label>
      <label class="grow"><span class="label">${s.end} ${p.end <= p.start ? badge(s.nightBadge, 'var(--blue)', '#20263A') : ''}</span><input type="time" class="field big" value="${minToTime(p.end)}" data-change="peEnd"></label></div>
    <span style="font-size:13px;font-weight:600;color:var(--green)">${dur(d)} · ${money(d / 60 * rateOf(D.profile.position))} ₼</span>
    <span class="small">${s.templates}</span><div class="row gap8">${tpl.map(([a, b]) => `<button class="chip press num" style="font-size:13px" data-act="peTpl" data-a="${a}" data-b="${b}">${minToTime(a)}–${minToTime(b)}</button>`).join('')}</div>
    <input class="field" id="peNote" value="${esc(p.note)}" placeholder="${s.note}" maxlength="60">
    <button class="btn press" style="height:52px" data-act="peSave">${s.save}</button>
    ${p.id ? `<button class="press" style="height:40px;color:var(--accHi);font-weight:600" data-act="peDel">${s.makeDayOff}</button>` : ''}
  </div></div>`);
}

// ---------------------------------------------------------------- history page
function historyPage() {
  const s = S(), now = Date.now(), norm = D.settings.normHours * 60;
  const sorted = D.shifts.slice().sort((a, b) => b.start - a.start);
  const groups = {};
  sorted.forEach((x) => { const d = new Date(x.start); const k = d.getFullYear() * 12 + d.getMonth(); (groups[k] = groups[k] || []).push(x); });
  const html = Object.keys(groups).sort((a, b) => b - a).map((k) => {
    const list = groups[k], mi = k % 12, mins = list.reduce((a, x) => a + shDur(x, now) / 6e4, 0), earn = list.reduce((a, x) => a + shEarn(x, now), 0);
    return `<div class="small" style="font-weight:600;margin:6px 0 2px">${s.monthsNom[mi].toUpperCase()} · ${dur(mins).toUpperCase()} · ${money(earn)} ₼</div>` + list.map((x) => {
      const min = shDur(x, now) / 6e4, running = x.end == null, d = shDay(x), next = !running && dayOf(x.end) !== d;
      const col = running ? 'var(--green)' : min > norm ? '#FF8A8A' : 'var(--text)';
      const m = money(shEarn(x, now)) + ' ₼';
      const note = running ? s.shiftRunning.toLowerCase() + ' · ' + m : x.note ? m + ' · ' + esc(x.note) : m;
      return `<button class="list-row press" data-act="editShift" data-id="${x.id}"><span class="datebox"><b>${fromED(d).getDate()}</b><span>${wd(d).toLowerCase()}</span></span>
        <span class="grow col gap4"><span class="row gap6"><b style="font-size:14px;font-weight:600">${clock(x.start)} — ${running ? s.now : clock(x.end)}</b>${next ? badge('+1', 'var(--blue)', '#20263A') : ''}</span>
        <span class="row gap6"><span class="small ellipsis">${note}</span>${!running && min > norm ? badge('+' + hm(min - norm), '#FF8A8A', 'var(--accSoft)') : ''}${x.manual ? badge(s.manual, 'var(--amber)', 'var(--amberBg)') : ''}</span></span>
        <span class="num" style="font-size:17px;color:${col}">${hm(min)}</span></button>`;
    }).join('');
  }).join('');
  return `<div class="row" style="padding:20px 20px 6px"><span class="title grow">${s.history}</span>
      <button class="row gap6 press" style="height:40px;padding:0 14px;border-radius:20px;background:var(--acc);color:#fff;font-size:13px;font-weight:600" data-act="addShift">${ic('plus', 16, '#fff', 2.6)}${s.addShift}</button>
      <button class="iconbtn press" style="width:40px;height:40px;margin-left:8px" data-act="report" aria-label="${s.reportTitle}">${ic('export', 18, '#D4D4D4')}</button></div>
    <div class="scroll" style="padding:8px 20px 120px"><div class="col gap10">${html || `<div class="center sub" style="padding:80px 0;font-size:15px">${s.emptyHistory}</div>`}
      ${html ? `<div class="tiny center muted" style="margin-top:6px">${s.historyHint}</div>` : ''}</div></div>`;
}

// ---------------------------------------------------------------- edit shift (full screen)
let ed = null;
function openEdit(id, presetDay) {
  const ex = D.shifts.find((x) => x.id === id) || null;
  if (ex) { const a = new Date(ex.start), b = new Date(ex.end ?? Date.now()); ed = { id: ex.id, day: dayOf(ex.start), start: a.getHours() * 60 + a.getMinutes(), end: b.getHours() * 60 + b.getMinutes(), note: ex.note || '', running: ex.end == null, rate: ex.rate, exists: true }; }
  else ed = { id: null, day: presetDay ?? todayED(), start: 600, end: 1080, note: '', running: false, rate: rateOf(D.profile.position), exists: false };
  renderEdit();
}
function editTimes() {
  const st = startOfED(ed.day) + ed.start * 6e4;
  const next = !ed.running && ed.end <= ed.start;
  const en = ed.running ? Date.now() : startOfED(ed.day + (next ? 1 : 0)) + ed.end * 6e4;
  return { st, en, next, min: Math.max(0, (en - st) / 6e4) };
}
function renderEdit() {
  const s = S(), { next, min } = editTimes(), norm = D.settings.normHours * 60;
  openModal(`<div class="full"><div class="scroll" style="padding:20px 20px 12px"><div class="col gap16">
    <div class="row gap12"><button class="iconbtn press" data-act="closeModal">${ic('left', 20, 'var(--text)')}</button>
      <div class="col"><b style="font-size:20px">${ed.exists ? s.editShift : s.newShift}</b><span class="small">${s.editSub}</span></div></div>
    <div class="card2 col ac" style="padding:18px;border-radius:20px"><span class="num" style="font-size:44px;color:${min > norm ? 'var(--accHi)' : 'var(--text)'}">${dur(min)}</span>
      <span class="sub center">${money(min / 60 * ed.rate)} ₼ · ${s.breaksIncluded}</span></div>
    <div class="row gap10"><span class="grow" style="font-size:14px">${s.date}</span><input type="date" class="field" style="width:auto" value="${edToISO(ed.day)}" data-change="edDay"></div>
    <div class="row gap10"><label class="grow"><span class="label">${s.start}</span><input type="time" class="field big" value="${minToTime(ed.start)}" data-change="edStart"></label>
      <label class="grow"><span class="label">${s.end} ${next ? badge(s.nightBadge, 'var(--blue)', '#20263A') : ''}</span>${ed.running
        ? `<div class="field big row" style="font-family:SG,sans-serif;font-weight:600;font-size:22px">${s.now}</div>` : `<input type="time" class="field big" value="${minToTime(ed.end)}" data-change="edEnd">`}</label></div>
    <span class="small">${s.quickFix}</span>
    <div class="row gap8"><button class="chip press" data-act="edAdj" data-k="start" data-v="-15">${s.startEarlier(15)}</button><button class="chip press" data-act="edAdj" data-k="start" data-v="-30">${s.startEarlier(30)}</button></div>
    ${ed.running ? '' : `<div class="row gap8"><button class="chip press" data-act="edAdj" data-k="end" data-v="15">${s.endLater(15)}</button><button class="chip press" data-act="edAdj" data-k="end" data-v="30">${s.endLater(30)}</button></div>`}
    <label><span class="label">${s.note}</span><textarea class="field" id="edNote" maxlength="120" placeholder="${s.notePh}">${esc(ed.note)}</textarea></label>
    <span class="row gap6 small muted">${ic('pen', 14, 'var(--t3)')}${s.manualMark}</span></div></div>
    <div class="col gap4" style="padding:8px 20px calc(16px + var(--sab))"><button class="btn press" data-act="edSave" ${min > 0 || ed.running ? '' : 'disabled'}>${s.save}</button>
      ${ed.exists && !ed.running ? `<button class="press" style="height:44px;color:var(--accHi);font-weight:600" data-act="edDelete">${s.delete}</button>` : ''}</div></div>`);
}

// ---------------------------------------------------------------- settings (full screen)
function renderSettings() {
  const s = S(), p = D.profile, st = D.settings;
  const sec = (title, inner) => `<div class="col gap8">${title ? `<span class="small" style="font-weight:600;margin-left:4px">${title.toUpperCase()}</span>` : ''}<div class="card p16">${inner}</div></div>`;
  const stepper = (label, key, min, max, step) => `<div class="row gap10"><span class="grow" style="font-size:14px">${label}</span>
    <button class="stepbtn press" data-act="step" data-k="${key}" data-v="${-step}" data-min="${min}" data-max="${max}">−</button>
    <span class="num" style="width:48px;text-align:center;font-size:18px">${st[key]}</span>
    <button class="stepbtn press" data-act="step" data-k="${key}" data-v="${step}" data-min="${min}" data-max="${max}">+</button></div>`;
  const promo = p.position === 'HELPER' && p.workStartDay != null ? `<span class="tiny" style="color:var(--blue)">${s.promoOn(dayMonth(promoDay(p.workStartDay)))}</span>` : '';
  openModal(`<div class="full"><div class="scroll" style="padding:20px 20px calc(28px + var(--sab))"><div class="col gap16">
    <div class="row gap12"><button class="iconbtn press" data-act="closeModal">${ic('left', 20, 'var(--text)')}</button><span class="title">${s.settings}</span></div>
    ${sec(s.profile, `<div class="row gap12"><span style="width:48px;height:48px;border-radius:24px;background:var(--acc);display:flex;align-items:center;justify-content:center;font-weight:700;font-size:18px">${esc((p.name[0] || '') + (p.surname[0] || '')).toUpperCase()}</span>
      <span class="grow col"><b style="font-size:16px">${esc(p.name + ' ' + p.surname)}</b><span class="small">${posName(p.position)} · ${money(rateOf(p.position))} ₼/${s.h}</span>${promo}</span>
      <button class="press" style="padding:8px 12px;border-radius:16px;border:1px solid var(--line2);font-size:13px;font-weight:600" data-act="editProfile">${s.change}</button></div>`)}
    ${sec(s.language, seg(['Русский', 'Azərbaycan'], st.lang === 'az' ? 1 : 0, 'setLang'))}
    ${sec('', `<div class="col gap14">${stepper(s.goalHoursLabel, 'goalHours', 10, 400, 5)}${stepper(s.normHoursLabel, 'normHours', 1, 16, 1)}</div>`)}
    ${sec('', `<button class="row gap12 press" style="width:100%;text-align:left" data-act="calc">${ic('calc', 22, 'var(--green)')}<span class="grow col"><b style="font-size:15px">${s.calcTitle}</b><span class="small">${s.calcModes.join(' · ')}</span></span>${ic('right', 18, 'var(--t3)')}</button>`)}
    ${sec('', `<button class="row gap12 press" style="width:100%;text-align:left" data-act="tutorial">${ic('help', 22, 'var(--accHi)')}<span class="grow col"><b style="font-size:15px">${s.howTo}</b><span class="small">${s.hintBefore}</span></span>${ic('right', 18, 'var(--t3)')}</button>`)}
    ${sec(s.backup, `<div class="col gap12"><span class="small" style="line-height:1.45">${s.backupText}</span><div class="row gap10">
      <button class="btn2 press" style="height:46px" data-act="backupSave">${ic('export', 18)}${s.backupSave}</button>
      <button class="btn2 press" style="height:46px" data-act="backupRestore">${ic('up', 18)}${s.backupRestore}</button></div>
      <input type="file" id="restoreFile" accept="application/json,.json" style="display:none" data-change="restoreFile"></div>`)}
    ${sec(s.install, `<div class="col gap8"><span class="small" style="line-height:1.45">${s.installText}</span><span class="small" style="line-height:1.45;color:var(--amber)">${s.installKeep}</span></div>`)}
    ${sec(s.dnd, `<span class="small" style="line-height:1.45">${s.dndText}</span>`)}
    ${sec('', `<div class="row gap10"><span class="grow col"><b style="font-size:15px">${s.appName}</b><span class="small">${s.version(APP_VERSION)}</span></span>
      <button class="press" style="padding:8px 12px;border-radius:16px;border:1px solid var(--line2);font-size:13px;font-weight:600" data-act="checkUpdate">${s.checkUpdates}</button></div>`)}
    <span class="tiny center muted">${s.dataNote}</span></div></div></div>`);
}

// ---------------------------------------------------------------- report picture
let rep = { mode: 0, from: null, to: null, msg: '' };
function reportRange() {
  const t = todayED();
  if (rep.mode === 0) return [t - 6, t];
  if (rep.mode === 1) return [t - 13, t];
  if (rep.mode === 2) { const d = new Date(); return [epochDay(new Date(d.getFullYear(), d.getMonth(), 1)), t]; }
  return [rep.from ?? t - 9, rep.to ?? t];
}
function drawReport(from, to, dark) {
  const s = S(), P = dark
    ? { bg: '#121212', text: '#F2F2F2', t2: '#A3A3A3', t3: '#5C5C5C', line: '#2A2A2A', acc: '#FF6B6B', zebra: '#181818' }
    : { bg: '#FFFFFF', text: '#141414', t2: '#6B6B6B', t3: '#B0B0B0', line: '#E8E8E8', acc: '#D7353B', zebra: '#F7F7F7' };
  const rows = [];
  for (let d = from; d <= to; d++) { const l = D.shifts.filter((x) => shDay(x) === d).sort((a, b) => a.start - b.start); if (!l.length) rows.push([d, null]); else l.forEach((x) => rows.push([d, x])); }
  const W = 1080, PAD = 72, rowH = 78, headerH = 250, footerH = 230, H = headerH + rows.length * rowH + footerH;
  const c = document.createElement('canvas'); c.width = W; c.height = H;
  const g = c.getContext('2d');
  const SYS = '-apple-system, BlinkMacSystemFont, Roboto, sans-serif';
  const txt = (t, x, y, size, color, weight = 400, align = 'left', num = false) => { g.font = `${weight} ${size}px ${num ? 'SG, ' + SYS : SYS}`; g.fillStyle = color; g.textAlign = align; g.fillText(t, x, y); };
  g.fillStyle = P.bg; g.fillRect(0, 0, W, H);
  txt(`${D.profile.name} ${D.profile.surname}`.trim(), PAD, 120, 52, P.text, 700);
  txt(posName(D.profile.position), PAD, 168, 30, P.t2);
  txt('KFC Work', W - PAD, 120, 46, P.acc, 700, 'right');
  txt(s.appName, W - PAD, 168, 28, P.t2, 400, 'right');
  const fy0 = fromED(from).getFullYear(), ty = fromED(to).getFullYear();
  txt(fy0 === ty ? `${dayMonth(from)} – ${dayMonth(to)} ${ty}` : `${dayMonth(from)} ${fy0} – ${dayMonth(to)} ${ty}`, PAD, 222, 30, P.t2);
  g.fillStyle = P.line; g.fillRect(PAD, headerH - 4, W - 2 * PAD, 2);
  let y = headerH, tMin = 0, tMoney = 0, n = 0;
  rows.forEach(([d, x], i) => {
    if (i % 2) { g.fillStyle = P.zebra; g.fillRect(PAD - 20, y, W - 2 * PAD + 40, rowH); }
    const b = y + rowH / 2 + 12, dt = fromED(d);
    txt(`${wd(d)}, ${dt.getDate()} ${s.monthsGen[dt.getMonth()].slice(0, 3)}`, PAD, b, 32, x ? P.text : P.t3);
    if (!x) txt(s.legendOff, 390, b, 28, P.t3);
    else {
      const min = shDur(x) / 6e4, m = shEarn(x); tMin += min; tMoney += m; n++;
      const t = `${clock(x.start)} – ${x.end ? clock(x.end) : '…'}`;
      txt(t, 390, b, 32, P.t2, 600, 'left', true);
      if (x.end && dayOf(x.end) !== d) { g.font = `600 32px SG, ${SYS}`; const w = g.measureText(t).width; txt('+1', 400 + w, b - 14, 22, P.acc, 700); }
      txt(hm(min), 800, b, 36, P.text, 600, 'right', true);
      txt(money(m) + ' ₼', W - PAD, b, 30, P.t2, 600, 'right', true);
    }
    y += rowH;
  });
  g.fillStyle = P.line; g.fillRect(PAD, y + 20, W - 2 * PAD, 2);
  const fy = y + 110;
  txt(`${s.shiftsCount}: ${n}`, PAD, fy - 18, 30, P.t2);
  txt(dur(tMin), PAD, fy + 30, 40, P.text, 700);
  txt(`≈ ${money(tMoney)} ₼`, W - PAD, fy + 30, 64, P.acc, 600, 'right', true);
  txt(`${money(rateOf(D.profile.position))} ₼/${s.h}`, W - PAD, fy - 36, 26, P.t2, 600, 'right', true);
  const nd = new Date();
  txt(`${s.appName} · ${pad(nd.getDate())}.${pad(nd.getMonth() + 1)}.${nd.getFullYear()}`, W / 2, H - 36, 22, P.t3, 400, 'center');
  return c;
}
function renderReport() {
  const s = S(), [from, to] = reportRange(), dark = D.settings.reportDark;
  const url = drawReport(from, to, dark).toDataURL('image/png');
  openModal(`<div class="overlay centerbox" data-act="closeModal" style="padding:16px"><div class="dialog col gap12" data-stop style="max-width:440px;max-height:94%;overflow-y:auto;background:var(--s2);border:1px solid var(--line)">
    <div class="row"><b class="grow" style="font-size:18px">${s.reportTitle}</b><button class="press small" style="padding:8px" data-act="closeModal">${s.close}</button></div>
    ${seg([s.last7, s.last14, s.monthShort, s.customRange], rep.mode, 'repMode')}
    ${rep.mode === 3 ? `<div class="row gap8"><span class="small">${s.from}</span><input type="date" class="field" style="height:44px" value="${edToISO(from)}" data-change="repFrom">
      <span class="small">${s.to}</span><input type="date" class="field" style="height:44px" value="${edToISO(to)}" data-change="repTo"></div>` : ''}
    ${rep.msg ? `<span class="small" style="color:var(--amber)">${rep.msg}</span>` : ''}
    ${seg([s.themeLight, s.themeDark], dark ? 1 : 0, 'repTheme')}
    <div style="max-height:340px;overflow-y:auto;border-radius:14px;border:1px solid var(--line)"><img id="repImg" src="${url}" alt="${s.reportTitle}" style="width:100%;display:block;-webkit-touch-callout:default;-webkit-user-select:auto"></div>
    <span class="tiny center">${s.saveImageHint}</span>
    <div class="row gap10"><button class="btn2 press" data-act="repDownload">${ic('export', 18)}${s.download}</button><button class="btn press" style="height:52px" data-act="repShare">${ic('share', 18, '#fff')}${s.share}</button></div>
    <button class="press small" style="padding:6px;color:var(--t3)" data-act="csv">${s.csvTable}</button></div></div>`);
}
const fileName = () => { const [f, t] = reportRange(); return `ucet-smen_${edToISO(f)}_${edToISO(t)}.png`; };
async function shareBlob(blob, name, fallbackDownload = true) {
  const file = new File([blob], name, { type: blob.type });
  if (navigator.canShare && navigator.canShare({ files: [file] })) { try { await navigator.share({ files: [file] }); return; } catch (e) { if (e.name === 'AbortError') return; } }
  if (fallbackDownload) download(blob, name);
}
function download(blob, name) {
  const a = document.createElement('a'); a.href = URL.createObjectURL(blob); a.download = name; document.body.appendChild(a); a.click();
  setTimeout(() => { URL.revokeObjectURL(a.href); a.remove(); }, 2000);
}

// ---------------------------------------------------------------- calendar export (.ics)
function icsFor(plans) {
  const s = S(), stamp = new Date().toISOString().replace(/[-:]/g, '').replace(/\.\d+Z$/, 'Z');
  const fmt = (ms) => { const d = new Date(ms); return `${d.getFullYear()}${pad(d.getMonth() + 1)}${pad(d.getDate())}T${pad(d.getHours())}${pad(d.getMinutes())}00`; };
  const alarm = D.settings.planRemindMin;
  const ev = plans.map((p) => {
    const st = planStart(p), en = st + planDur(p) * 6e4;
    return ['BEGIN:VEVENT', `UID:ucetsmen-${p.id}@ucet-smen`, `DTSTAMP:${stamp}`, `DTSTART:${fmt(st)}`, `DTEND:${fmt(en)}`,
      `SUMMARY:KFC Work · ${planRange(p)}`, `DESCRIPTION:${s.hintBefore}${p.note ? ' · ' + p.note.replace(/[,;\\]/g, ' ') : ''}`,
      ...(alarm > 0 ? ['BEGIN:VALARM', 'ACTION:DISPLAY', `DESCRIPTION:KFC Work ${minToTime(p.startMin)}`, `TRIGGER:-PT${alarm}M`, 'END:VALARM'] : []), 'END:VEVENT'].join('\r\n');
  });
  return ['BEGIN:VCALENDAR', 'VERSION:2.0', 'PRODID:-//Ucet smen//RU', 'CALSCALE:GREGORIAN', ...ev, 'END:VCALENDAR'].join('\r\n');
}

// ---------------------------------------------------------------- updates (service worker)
let waitingSW = null;
const isStandalone = () => window.matchMedia('(display-mode: standalone)').matches || navigator.standalone === true;
function showUpdateBanner() {
  const s = S();
  toast(`<div class="row gap10">${ic('up', 20, 'var(--accHi)')}<span class="grow">${s.updAvailable}</span><button class="btn press" style="height:38px;width:auto;padding:0 16px" data-act="applyUpdate">${s.update}</button></div>`, 0);
}
function setupSW() {
  if (!('serviceWorker' in navigator) || location.protocol === 'file:') return;
  navigator.serviceWorker.register('sw.js').then((reg) => {
    const track = (w) => w && w.addEventListener('statechange', () => { if (w.state === 'installed' && navigator.serviceWorker.controller) { waitingSW = w; showUpdateBanner(); } });
    if (reg.waiting && navigator.serviceWorker.controller) { waitingSW = reg.waiting; showUpdateBanner(); }
    reg.addEventListener('updatefound', () => track(reg.installing));
    document.addEventListener('visibilitychange', () => { if (document.visibilityState === 'visible') reg.update().catch(() => {}); });
    setupSW.reg = reg;
  }).catch(() => {});
  let reloaded = false;
  navigator.serviceWorker.addEventListener('controllerchange', () => { if (!reloaded) { reloaded = true; location.reload(); } });
}

// ---------------------------------------------------------------- actions
const ACT = {
  closeModal: () => closeModal(),
  confirmOk: () => { const f = confirmDialog.ok; closeModal(); f && f(); },
  pickLang: (el) => { langSel = el.dataset.v; render(); },
  langNext: () => { setSettings({ lang: langSel }); go(D.profile.name ? 'main' : 'reg'); },
  pickPos: (el) => { readReg(); reg.position = el.dataset.v; render(); },
  regDone: () => {
    readReg();
    if (!reg.name.trim()) { reg.err = true; render(); $('#rName').focus(); return; }
    D.profile = { name: reg.name.trim(), surname: reg.surname.trim(), position: reg.position, workStartDay: reg.position === 'HELPER' ? reg.start : null };
    if (reg.position === 'HELPER') D.settings.promotionShown = false;
    save(); checkPromotion(); reg = null;
    if (editProfile) { editProfile = false; go('main'); renderSettings(); } else go(D.settings.tutorialDone ? 'main' : 'tut');
  },
  tutNext: () => { const n = S().tut.length; if (tutPage < n - 1) { tutPage++; setupTut.upd(); } else ACT.tutDone(); },
  tutDone: () => { setSettings({ tutorialDone: true }); tutPage = 0; closeModal(); go('main'); },
  tab: (el) => setTab(+el.dataset.i),
  settings: () => renderSettings(),
  coreTap: () => { if (current()) return; startShift(); refresh(); },
  askEnd: () => {
    const s = S(), c = current(); if (!c) return;
    confirmDialog(s.endConfirmTitle, esc(s.endConfirmText(dur(shDur(c) / 6e4), money(shEarn(c)))) + '<br><br>' + esc(s.endFaceId), s.endShift, () => { endShift(); refresh(); });
  },
  editCur: () => { const c = current(); if (c) openEdit(c.id); },
  stillOk: () => { const c = current(); if (c) { setSettings({ stillWorkingOk: c.id }); refresh(); } },
  installInfo: () => { const s = S(); confirmDialog(s.install, esc(s.installText) + '<br><br><span style="color:var(--amber)">' + esc(s.installKeep) + '</span>', s.ok, () => { setSettings({ installTipHidden: true }); refresh(); }, false); },
  statsView: (el) => { statsView = +el.dataset.i; refresh(); },
  wPrev: () => { wOff++; refresh(); }, wNext: () => { wOff = Math.max(0, wOff - 1); refresh(); },
  mPrev: () => { mOff++; refresh(); }, mNext: () => { mOff = Math.max(0, mOff - 1); refresh(); },
  yPrev: () => { yOff++; refresh(); }, yNext: () => { yOff = Math.max(0, yOff - 1); refresh(); },
  editGoal: () => {
    const s = S();
    confirmDialog(s.monthGoal, `<input class="field num" id="goalIn" type="number" inputmode="numeric" min="1" max="400" value="${D.settings.goalHours}" style="margin-top:6px">`, s.save, () => {}, false);
    confirmDialog.ok = null;
    $('[data-act=confirmOk]').dataset.act = 'goalSave';
  },
  goalSave: () => { const v = parseInt($('#goalIn').value, 10); if (v >= 1 && v <= 400) setSettings({ goalHours: v }); closeModal(); refresh(); },
  calDay: (el) => {
    const d = +el.dataset.d, t = todayED(), has = D.shifts.some((x) => shDay(x) === d);
    if (d > t || (d === t && !has && planOn(d))) { setTab(2); openPlanEditor(d); return; }
    const first = D.shifts.filter((x) => shDay(x) === d).sort((a, b) => a.start - b.start)[0];
    openEdit(first ? first.id : null, d);
  },
  planDay: (el) => openPlanEditor(+el.dataset.d),
  peTpl: (el) => { planEd.start = +el.dataset.a; planEd.end = +el.dataset.b; planEd.note = $('#peNote').value; renderPlanEditor(); },
  peSave: () => { planEd.note = $('#peNote').value.trim(); savePlan({ id: planEd.id || newId(), day: planEd.day, startMin: planEd.start, endMin: planEd.end, note: planEd.note }); closeModal(); refresh(); },
  peDel: () => { deletePlan(planEd.id); closeModal(); refresh(); },
  copyWeek: () => {
    const ws = weekStartED(todayED());
    for (let k = 0; k < 7; k++) { const f = planOn(ws + k); if (f && !planOn(ws + 7 + k)) savePlan({ ...f, id: newId(), day: ws + 7 + k }); }
    refresh(); toast(S().copied);
  },
  remindOpt: (el) => { setSettings({ planRemindMin: [0, 30, 60, 120][+el.dataset.i] }); refresh(); },
  toCalendar: () => {
    const plans = upcomingPlans(); if (!plans.length) { toast(S().planSub); return; }
    const blob = new Blob([icsFor(plans)], { type: 'text/calendar' });
    const a = document.createElement('a'); a.href = URL.createObjectURL(blob); a.download = 'kfc-work.ics'; document.body.appendChild(a); a.click(); setTimeout(() => a.remove(), 2000);
  },
  sharePlan: async () => {
    const s = S(); const text = `${s.myPlan} — ${D.profile.name}\n` + upcomingPlans().map((p) => `${wd(p.day)} ${dayMonth(p.day)}: ${planRange(p)}`).join('\n');
    if (navigator.share) { try { await navigator.share({ text }); } catch (e) { /* cancelled */ } } else { try { await navigator.clipboard.writeText(text); toast('✓'); } catch (e) { /* ignore */ } }
  },
  addShift: () => openEdit(null),
  editShift: (el) => openEdit(+el.dataset.id),
  edAdj: (el) => {
    ed.note = $('#edNote').value; const v = +el.dataset.v;
    if (el.dataset.k === 'start') { let x = ed.start + v; if (x < 0) { ed.day--; x += 1440; } ed.start = x; } else ed.end = ((ed.end + v) % 1440 + 1440) % 1440;
    renderEdit();
  },
  edSave: () => {
    ed.note = $('#edNote').value.trim();
    const { st, en } = editTimes();
    upsertShift({ id: ed.id ?? newId(), start: st, end: ed.running ? null : en, note: ed.note, manual: true, rate: ed.rate });
    closeModal(); refresh();
  },
  edDelete: () => { const s = S(); const id = ed.id; confirmDialog(s.deleteConfirm, '', s.delete, () => { deleteShift(id); refresh(); }); },
  report: () => { rep = { mode: 0, from: null, to: null, msg: '' }; renderReport(); },
  repMode: (el) => { rep.mode = +el.dataset.i; rep.msg = ''; renderReport(); },
  repTheme: (el) => { setSettings({ reportDark: +el.dataset.i === 1 }); renderReport(); },
  repDownload: () => { const [f, t] = reportRange(); drawReport(f, t, D.settings.reportDark).toBlob((b) => download(b, fileName()), 'image/png'); },
  repShare: () => { const [f, t] = reportRange(); drawReport(f, t, D.settings.reportDark).toBlob((b) => shareBlob(b, fileName()), 'image/png'); },
  csv: () => {
    const s = S();
    const rows = [`${s.date};${s.start};${s.end};${s.h};₼;${s.note}`].concat(D.shifts.slice().sort((a, b) => a.start - b.start)
      .map((x) => `${edToISO(shDay(x))};${clock(x.start)};${x.end ? clock(x.end) : ''};${hm(shDur(x) / 6e4)};${money(shEarn(x))};${(x.note || '').replace(/;/g, ',')}`));
    shareBlob(new Blob(['\ufeff' + rows.join('\n')], { type: 'text/csv' }), 'ucet-smen.csv');
  },
  editProfile: () => { editProfile = true; reg = null; closeModal(); go('reg'); },
  setLang: (el) => { setSettings({ lang: +el.dataset.i === 1 ? 'az' : 'ru' }); render(); renderSettings(); },
  step: (el) => { const k = el.dataset.k; setSettings({ [k]: Math.min(+el.dataset.max, Math.max(+el.dataset.min, D.settings[k] + +el.dataset.v)) }); renderSettings(); refresh(); },
  tutorial: () => { closeModal(); tutPage = 0; go('tut'); },
  backupSave: () => { const d = new Date(); shareBlob(new Blob([JSON.stringify(D, null, 1)], { type: 'application/json' }), `ucet-smen-backup-${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}.json`); },
  backupRestore: () => $('#restoreFile').click(),
  checkUpdate: () => {
    const reg = setupSW.reg; if (!reg) { toast(S().upToDate); return; }
    reg.update().then(() => { if (!waitingSW && !reg.installing) toast(S().upToDate); }).catch(() => toast(S().upToDate));
  },
  applyUpdate: () => { if (waitingSW) waitingSW.postMessage('skipWaiting'); else location.reload(); },
};
const CHANGE = {
  regDate: (el) => { readReg(); if (el.value) reg.start = isoToED(el.value); render(); },
  peStart: (el) => { planEd.note = $('#peNote').value; planEd.start = timeToMin(el.value); renderPlanEditor(); },
  peEnd: (el) => { planEd.note = $('#peNote').value; planEd.end = timeToMin(el.value); renderPlanEditor(); },
  edDay: (el) => { if (!el.value) return; ed.note = $('#edNote').value; ed.day = isoToED(el.value); renderEdit(); },
  edStart: (el) => { ed.note = $('#edNote').value; ed.start = timeToMin(el.value); renderEdit(); },
  edEnd: (el) => { ed.note = $('#edNote').value; ed.end = timeToMin(el.value); renderEdit(); },
  repFrom: (el) => repRange(el.value, true), repTo: (el) => repRange(el.value, false),
  restoreFile: (el) => {
    const f = el.files && el.files[0]; if (!f) return; const s = S();
    f.text().then((t) => {
      const j = JSON.parse(t); if (!j || !Array.isArray(j.shifts)) throw new Error('bad');
      confirmDialog(s.backupRestore, esc(s.restoreConfirm), s.backupRestore, () => {
        localStorage.setItem(KEY, JSON.stringify(j)); D = load(); toast(s.restored); decideRoute(); render();
      });
    }).catch(() => toast(s.badFile));
  },
};
function repRange(v, isFrom) {
  if (!v) return; const s = S(); let [f, t] = reportRange(); const x = isoToED(v);
  if (isFrom) f = x; else t = x; if (t < f) { if (isFrom) t = f; else f = t; }
  rep.msg = '';
  if (t - f >= 31) { if (isFrom) t = f + 30; else f = t - 30; rep.msg = s.max31; }
  rep.from = f; rep.to = t; renderReport();
}

document.addEventListener('click', (e) => {
  const a = e.target.closest('[data-act]');
  if (!a) return;
  // A tap inside a sheet/dialog must not reach the dimmed overlay behind it.
  if (a.dataset.act === 'closeModal' && a.classList.contains('overlay') && e.target.closest('[data-stop]')) return;
  const f = ACT[a.dataset.act];
  if (f) { e.preventDefault(); f(a, e); }
});
document.addEventListener('change', (e) => { const el = e.target.closest('[data-change]'); if (el && CHANGE[el.dataset.change]) CHANGE[el.dataset.change](el); });

// ---------------------------------------------------------------- monthly recap
const shFromMonth = (y, m) => D.shifts.filter((x) => x.end != null && (() => { const d = new Date(x.start); return d.getFullYear() === y && d.getMonth() === m; })());
function recapOf(y, m) {
  const norm = D.settings.normHours, now = Date.now();
  const list = shFromMonth(y, m), prev = shFromMonth(m === 0 ? y - 1 : y, (m + 11) % 12);
  const mins = list.map((x) => shDur(x, now) / 6e4), total = mins.reduce((a, b) => a + b, 0);
  const earned = list.reduce((a, x) => a + shEarn(x, now), 0);
  const longest = list.slice().sort((a, b) => shDur(b) - shDur(a))[0];
  const weeks = {}; list.forEach((x) => { const w = weekStartED(shDay(x)); weeks[w] = (weeks[w] || 0) + shDur(x) / 6e4; });
  const bw = Object.keys(weeks).sort((a, b) => weeks[b] - weeks[a])[0];
  const starts = {}; list.forEach((x) => { const d = new Date(x.start); const k = (Math.round((d.getHours() * 60 + d.getMinutes()) / 15) * 15) % 1440; starts[k] = (starts[k] || 0) + 1; });
  const ts = Object.keys(starts).sort((a, b) => starts[b] - starts[a])[0];
  const t = todayED();
  const plans = D.plans.filter((p) => { const d = fromED(p.day); return d.getFullYear() === y && d.getMonth() === m && p.day < t; });
  const kept = plans.filter((p) => list.some((x) => Math.abs(x.start - planStart(p)) < 3 * 36e5)).length;
  const len = new Date(y, m + 1, 0).getDate(), nextLen = new Date(y, m + 2, 0).getDate();
  return {
    y, m, total, earned, shifts: list.length, avg: list.length ? total / list.length : 0,
    night: list.filter((x) => dayOf(x.end) !== shDay(x)).length, over: mins.reduce((a, v) => a + Math.max(0, v - norm * 60), 0),
    long: mins.filter((v) => v > norm * 60).length, norm, goal: D.settings.goalHours,
    pct: D.settings.goalHours ? Math.floor(total * 100 / (D.settings.goalHours * 60)) : 0,
    prevEarned: prev.reduce((a, x) => a + shEarn(x, now), 0), prevShifts: prev.length,
    longestDay: longest ? shDay(longest) : null, longestMin: longest ? shDur(longest) / 6e4 : 0,
    bw: bw != null ? +bw : null, bwMin: bw != null ? weeks[bw] : 0, planTotal: plans.length, planKept: kept,
    topStart: ts != null ? +ts : null, topCount: ts != null ? starts[ts] : 0, forecast: earned / len * nextLen,
  };
}
function recapComments(r) {
  const s = S(), out = [], diff = r.total - r.goal * 60;
  out.push(diff >= 0 ? s.cGoalOver(dur(diff)) : s.cGoalShort(dur(-diff)));
  out.push(r.prevShifts === 0 ? s.cFirst : r.earned >= r.prevEarned ? s.cMore(money(r.earned - r.prevEarned)) : s.cLess(money(r.prevEarned - r.earned)));
  if (r.long >= 3) out.push(s.cLong(r.long, r.norm)); else if (r.night >= 3) out.push(s.cNight(r.night));
  out.push(s.cForecast(String(Math.round(r.forecast / 10) * 10)));
  return out;
}
function vsPrev(r) {
  if (!r.prevShifts || r.prevEarned <= 0) return null;
  const d = r.earned - r.prevEarned, pct = d / r.prevEarned * 100, sign = d >= 0 ? '+' : '−';
  return { up: d >= 0, text: S().vsPrev(sign + money(Math.abs(d)), sign + Math.abs(pct).toFixed(1).replace('.', ',') + '%', (r.m + 11) % 12) };
}
function recapCardHTML() {
  const now = new Date(); if (now.getDate() > 7) return '';
  const y = now.getMonth() === 0 ? now.getFullYear() - 1 : now.getFullYear(), m = (now.getMonth() + 11) % 12;
  const list = shFromMonth(y, m); if (!list.length) return '';
  const s = S(), mins = list.reduce((a, x) => a + shDur(x) / 6e4, 0), earn = list.reduce((a, x) => a + shEarn(x), 0);
  return `<div style="padding:16px 20px 0"><button class="row gap14 press" style="width:100%;text-align:left;padding:16px;border-radius:20px;background:var(--accSoft);border:1px solid #5A2427" data-act="openRecap" data-y="${y}" data-m="${m}">
    <span style="width:48px;height:48px;border-radius:14px;background:var(--acc);display:flex;align-items:center;justify-content:center;flex-shrink:0">${ic('trophy', 26, '#fff')}</span>
    <span class="grow col gap4"><b style="font-size:16px">${s.recapReady(s.monthsGen[m])}</b><span style="font-size:13px;color:#E8B4B6;line-height:17px">${s.recapCardSub(money(earn), Math.floor(mins / 60) + ' ' + s.h, s.shiftsWord(list.length))}</span></span>
    ${ic('right', 18, '#FF8A8A')}</button></div>`;
}
const RECAP_BG = ['#3A1416', '#141B2E', '#2A2110', '#1A1A1A'];
let rc = null;
function recapSlideHTML(r, i) {
  const s = S(), W = 'rgba(255,255,255,', mname = s.monthsNom[r.m].toLowerCase();
  const tile = (l, v, red) => `<div class="col" style="background:${W}.07);border-radius:16px;padding:14px"><span style="font-size:12px;color:${W}.6)">${l}</span><span class="num" style="font-size:26px;${red ? 'color:#FF8A8A' : ''}">${v}</span></div>`;
  const rec = (icn, tint, l, v, right) => `<div class="row gap14" style="background:${W}.07);border-radius:18px;padding:14px"><span style="width:42px;height:42px;border-radius:12px;background:${tint}2E;display:flex;align-items:center;justify-content:center">${ic(icn, 22, tint)}</span>
    <span class="grow col"><span style="font-size:12px;color:${W}.6)">${l}</span><b style="font-size:16px;font-weight:600">${v}</b></span><span class="num" style="font-size:20px">${right}</span></div>`;
  if (i === 0) {
    const v = vsPrev(r);
    return `<div class="col gap10"><span style="font-size:15px;color:#FFB4B6;font-weight:600">${esc(s.recapHello(D.profile.name, mname))}</span>
      <span style="font-size:22px;font-weight:600;color:${W}.8)">${s.workedLabel}</span>
      <div class="row gap10" style="align-items:baseline"><span class="num" style="font-size:84px;line-height:88px;letter-spacing:-3px">${Math.floor(r.total / 60)}</span><span class="num" style="font-size:30px;color:${W}.75)">${s.h} ${pad(Math.round(r.total) % 60)} ${s.m}</span></div>
      <span style="font-size:14px;color:${W}.65)">${s.shiftsAvg(s.shiftsWord(r.shifts), dur(r.avg))}</span>
      <div style="height:1px;background:${W}.15);margin:16px 0 8px"></div>
      <span style="font-size:22px;font-weight:600;color:${W}.8)">${s.andEarned}</span>
      <span class="num" style="font-size:56px;line-height:60px;letter-spacing:-2px;color:var(--green)">${money(r.earned)} ₼</span>
      ${v ? `<span style="align-self:flex-start;padding:8px 14px;border-radius:20px;font-size:14px;font-weight:600;background:${v.up ? 'rgba(74,222,128,.14);color:var(--green)' : 'rgba(255,138,138,.14);color:#FF8A8A'}">${v.text}</span>` : ''}</div>`;
  }
  if (i === 1) {
    const diff = r.total - r.goal * 60, C = 2 * Math.PI * 56, p = Math.min(1, r.pct / 100);
    return `<div class="col gap16"><span style="font-size:15px;color:#A9C4FF;font-weight:600">${s.timeAtWork}</span>
      <div class="row gap16"><div style="position:relative;width:132px;height:132px;flex-shrink:0"><svg width="132" height="132" viewBox="0 0 132 132"><circle cx="66" cy="66" r="56" fill="none" stroke="${W}.15)" stroke-width="12"/>
        <circle cx="66" cy="66" r="56" fill="none" stroke="#4ADE80" stroke-width="12" stroke-linecap="round" stroke-dasharray="${(p * C).toFixed(1)} ${C.toFixed(1)}" transform="rotate(-90 66 66)"/></svg>
        <div class="col ac jc" style="position:absolute;inset:0"><span class="num" style="font-size:30px">${r.pct}%</span><span style="font-size:11px;color:${W}.65)">${s.goalOf(r.goal)}</span></div></div>
        <div class="col"><span class="num" style="font-size:42px;line-height:46px">${Math.floor(r.total / 60)} ${s.h}</span><span style="font-size:15px;color:${W}.7)">${pad(Math.round(r.total) % 60)} ${s.m}</span>
        <span style="font-size:13px;font-weight:600;margin-top:6px;color:${diff >= 0 ? 'var(--green)' : 'var(--amber)'}">${diff >= 0 ? s.goalOverBy(dur(diff)) : s.goalShortBy(dur(-diff))}</span></div></div>
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px">${tile(s.shiftsCount, r.shifts)}${tile(s.average, hm(r.avg))}${tile(s.nightShiftsLabel, r.night)}${tile(s.overNorm(r.norm), '+' + hm(r.over), true)}</div></div>`;
  }
  if (i === 2) {
    return `<div class="col gap12"><span style="font-size:15px;color:#F5C97A;font-weight:600">${s.recordsLabel}</span>
      <span style="font-size:30px;font-weight:700;line-height:36px;margin-bottom:6px">${s.recordsTitle(mname)}</span>
      ${r.longestDay != null ? rec('timer', '#F5B83D', s.longestShift, dayMonth(r.longestDay), hm(r.longestMin)) : ''}
      ${r.bw != null ? rec('chart', '#FF6B6B', s.busiestWeek, `${fromED(r.bw).getDate()} – ${dayMonth(r.bw + 6)}`, hm(r.bwMin)) : ''}
      ${r.planTotal ? rec('cal', '#8FB3FF', s.bySchedule, s.keptOf(r.planKept, r.planTotal), Math.round(r.planKept * 100 / r.planTotal) + '%') : ''}
      ${r.topStart != null ? rec('check', '#4ADE80', s.mostStart, s.atTime(minToTime(r.topStart)), r.topCount + '×') : ''}</div>`;
  }
  return `<div class="col gap12"><span style="font-size:15px;color:#FFB4B6;font-weight:600">${s.commentsLabel}</span>
    <span style="font-size:28px;font-weight:700;line-height:34px;margin-bottom:6px">${s.noticed}</span>
    ${recapComments(r).map((c) => `<div style="background:${W}.08);border-radius:20px 20px 20px 6px;padding:14px 16px;font-size:15px;line-height:22px">${esc(c)}</div>`).join('')}</div>`;
}
function renderRecap() {
  const s = S(), r = rc.r, i = rc.i, last = i === 3;
  openModal(`<div class="full" style="background:${RECAP_BG[i]};transition:background .5s;animation:none">
    <div style="position:absolute;left:16px;right:16px;top:calc(var(--sat) + 12px);display:flex;gap:5px;z-index:3">${[0, 1, 2, 3].map((k) => `<div style="flex:1;height:3px;border-radius:2px;background:rgba(255,255,255,.22);overflow:hidden"><div style="height:3px;background:#fff;width:${k <= i ? 100 : 0}%;transition:width .35s"></div></div>`).join('')}</div>
    <div class="row gap10" style="position:absolute;left:20px;right:12px;top:calc(var(--sat) + 26px);z-index:3">
      <span style="width:30px;height:30px;border-radius:9px;background:var(--acc);display:flex;align-items:center;justify-content:center">${ic('timer', 18, '#fff')}</span>
      <span class="grow col"><b style="font-size:13px">${s.recapHeader(s.monthsGen[r.m])}</b><span style="font-size:11px;color:rgba(255,255,255,.6)">${s.appName} · ${r.y}</span></span>
      <button class="press" style="width:44px;height:44px;display:flex;align-items:center;justify-content:center" data-act="closeModal" aria-label="${s.close}">${ic('close', 22, '#fff')}</button></div>
    <button aria-label="back" data-act="rcPrev" style="position:absolute;left:0;top:calc(var(--sat) + 90px);bottom:calc(110px + var(--sab));width:35%;z-index:2"></button>
    <button aria-label="next" data-act="rcNext" style="position:absolute;right:0;top:calc(var(--sat) + 90px);bottom:calc(110px + var(--sab));width:65%;z-index:2"></button>
    <div class="fade-up" style="position:absolute;left:26px;right:26px;top:calc(var(--sat) + 96px);bottom:calc(110px + var(--sab));display:flex;flex-direction:column;justify-content:center;overflow:hidden">${recapSlideHTML(r, i)}</div>
    <div class="row gap10" style="position:absolute;left:20px;right:20px;bottom:calc(22px + var(--sab));z-index:3">
      <button class="btn2 press" style="height:56px;border-radius:28px;background:rgba(255,255,255,.08);border-color:rgba(255,255,255,.25)" data-act="rcShare">${ic('share', 18, '#fff')}${s.share}</button>
      <button class="btn press" style="height:56px;border-radius:28px;background:#fff;color:#121212" data-act="${last ? 'closeModal' : 'rcNext'}">${last ? s.doneBtn : s.tutNext + ' ' + ic('arrow', 18, '#121212')}</button></div></div>`);
}
function drawRecapCard(r, i) {
  const s = S(), Wd = 1080, Hd = 1350, P = 84, c = document.createElement('canvas'); c.width = Wd; c.height = Hd;
  const g = c.getContext('2d'), SYS = '-apple-system, BlinkMacSystemFont, Roboto, sans-serif';
  const txt = (t, x, y, size, color, weight = 400, align = 'left', num = false) => { g.font = `${weight} ${size}px ${num ? 'SG, ' + SYS : SYS}`; g.fillStyle = color; g.textAlign = align; g.fillText(t, x, y); };
  const wrap = (t, x, y, maxW, size, lh, color) => { g.font = `400 ${size}px ${SYS}`; const words = t.split(' '); let line = '', yy = y; const lines = [];
    words.forEach((w) => { const test = line ? line + ' ' + w : w; if (g.measureText(test).width > maxW && line) { lines.push(line); line = w; } else line = test; }); if (line) lines.push(line);
    lines.forEach((l) => { txt(l, x, yy, size, color); yy += lh; }); return lines.length * lh; };
  g.fillStyle = RECAP_BG[i]; g.fillRect(0, 0, Wd, Hd);
  txt(`${D.profile.name} ${D.profile.surname}`.trim(), P, 130, 48, '#fff', 700);
  txt(`${s.recapHeader(s.monthsGen[r.m])} ${r.y}`, P, 182, 30, 'rgba(255,255,255,.65)');
  txt('KFC Work', Wd - P, 130, 44, '#FF6B6B', 700, 'right'); txt(s.appName, Wd - P, 182, 28, 'rgba(255,255,255,.65)', 400, 'right');
  let y = 360; const line = (t, size, color, w = 400, gap = 24, num = false) => { txt(t, P, y + size, size, color, w, 'left', num); y += size + gap; };
  if (i === 0) {
    line(s.workedLabel, 44, 'rgba(255,255,255,.8)', 700, 30);
    line(`${Math.floor(r.total / 60)} ${s.h} ${pad(Math.round(r.total) % 60)} ${s.m}`, 150, '#fff', 600, 30, true);
    line(s.shiftsAvg(s.shiftsWord(r.shifts), dur(r.avg)), 34, 'rgba(255,255,255,.65)', 400, 90);
    line(s.andEarned, 44, 'rgba(255,255,255,.8)', 700, 30);
    line(money(r.earned) + ' ₼', 120, '#4ADE80', 600, 30, true);
    const v = vsPrev(r); if (v) line(v.text, 34, v.up ? '#4ADE80' : '#FF8A8A');
  } else if (i === 1) {
    const diff = r.total - r.goal * 60;
    line(s.timeAtWork, 40, '#A9C4FF', 700, 40);
    line(`${Math.floor(r.total / 60)} ${s.h} ${pad(Math.round(r.total) % 60)} ${s.m}`, 120, '#fff', 600, 26, true);
    line(`${r.pct}% · ${diff >= 0 ? s.goalOverBy(dur(diff)) : s.goalShortBy(dur(-diff))}`, 36, diff >= 0 ? '#4ADE80' : '#F5B83D', 400, 70);
    [[s.shiftsCount, String(r.shifts)], [s.average, hm(r.avg)], [s.nightShiftsLabel, String(r.night)], [s.overNorm(r.norm), '+' + hm(r.over)]].forEach(([l, v]) => {
      txt(l, P, y + 40, 36, 'rgba(255,255,255,.65)'); txt(v, Wd - P, y + 44, 52, '#fff', 600, 'right', true); y += 100; });
  } else if (i === 2) {
    line(s.recordsLabel, 40, '#F5C97A', 700, 60);
    const rows = [];
    if (r.longestDay != null) rows.push([s.longestShift, dayMonth(r.longestDay), hm(r.longestMin)]);
    if (r.bw != null) rows.push([s.busiestWeek, `${fromED(r.bw).getDate()} – ${dayMonth(r.bw + 6)}`, hm(r.bwMin)]);
    if (r.planTotal) rows.push([s.bySchedule, s.keptOf(r.planKept, r.planTotal), Math.round(r.planKept * 100 / r.planTotal) + '%']);
    if (r.topStart != null) rows.push([s.mostStart, s.atTime(minToTime(r.topStart)), r.topCount + '×']);
    rows.forEach(([l, v, rt]) => { txt(l, P, y + 34, 32, 'rgba(255,255,255,.65)'); txt(v, P, y + 86, 42, '#fff', 700); txt(rt, Wd - P, y + 80, 56, '#fff', 600, 'right', true); y += 160; });
  } else {
    line(s.noticed, 56, '#fff', 700, 50);
    recapComments(r).forEach((t) => {
      g.font = `400 38px ${SYS}`; const tmp = y + 28 + 38;
      const words = t.split(' '); let ln = '', n = 1; words.forEach((w) => { const tst = ln ? ln + ' ' + w : w; if (g.measureText(tst).width > Wd - 2 * P - 64 && ln) { n++; ln = w; } else ln = tst; });
      const bh = n * 50 + 46; g.fillStyle = 'rgba(255,255,255,.1)'; g.beginPath(); if (g.roundRect) g.roundRect(P, y, Wd - 2 * P, bh, 36); else g.rect(P, y, Wd - 2 * P, bh); g.fill();
      wrap(t, P + 32, tmp, Wd - 2 * P - 64, 38, 50, '#fff'); y += bh + 26;
    });
  }
  txt(`${s.appName} · KFC Work`, Wd / 2, Hd - 56, 26, 'rgba(255,255,255,.4)', 400, 'center');
  return c;
}

// ---------------------------------------------------------------- hours calculator
let calcSt = null;
const spanMin = (a, b) => (b <= a ? b + 1440 - a : b - a);
const decH = (m) => (m / 60).toFixed(2).replace(/\.?0+$/, '').replace('.', ',');
function renderCalc() {
  const s = S(), rate = rateOf(D.profile.position), norm = D.settings.normHours * 60, c = calcSt;
  let body = '';
  if (c.mode === 0) {
    const total = c.list.reduce((a, [x, y]) => a + spanMin(x, y), 0), normT = c.list.length * norm, over = total - normT;
    body = `<span class="sub">${s.calcHint}</span>
      ${c.list.map(([a, b], i) => { const m = spanMin(a, b); return `<div class="row gap6" style="background:var(--s2);border-radius:16px;padding:8px 4px 8px 10px">
        <span style="width:24px;height:24px;border-radius:12px;background:var(--s3);display:flex;align-items:center;justify-content:center;font-size:11px;font-weight:700;flex-shrink:0">${i + 1}</span>
        <input type="time" class="field num" style="height:42px;padding:0 6px;font-size:16px;flex:1;min-width:0" value="${minToTime(a)}" data-change="calcA" data-i="${i}">
        <span style="color:#5C5C5C">–</span>
        <input type="time" class="field num" style="height:42px;padding:0 6px;font-size:16px;flex:1;min-width:0" value="${minToTime(b)}" data-change="calcB" data-i="${i}">
        <span class="col" style="width:62px;align-items:flex-end;flex-shrink:0"><span class="num" style="font-size:17px;color:${m > norm ? '#FF8A8A' : 'var(--text)'}">${hm(m)}</span><span style="font-size:10px;color:var(--t3)">${money(m / 60 * rate)} ₼</span></span>
        <button class="press" style="width:32px;height:32px;display:flex;align-items:center;justify-content:center;flex-shrink:0" data-act="calcDel" data-i="${i}" aria-label="x">${ic('close', 14, 'var(--t3)')}</button></div>`; }).join('')}
      <div class="row gap8"><button class="press row gap6 jc grow" style="height:44px;border-radius:14px;border:1px dashed #3A3A3A;font-size:14px;font-weight:600;color:#D4D4D4" data-act="calcAdd">${ic('plus', 16, '#D4D4D4')}${s.addShiftCalc}</button>
        <button class="press num" style="height:44px;padding:0 10px;border-radius:14px;background:var(--s1);border:1px solid var(--line);font-size:12px" data-act="calcAddP" data-a="600" data-b="1080">+10–18</button>
        <button class="press num" style="height:44px;padding:0 10px;border-radius:14px;background:var(--s1);border:1px solid var(--line);font-size:12px" data-act="calcAddP" data-a="840" data-b="1320">+14–22</button></div>
      <div class="card2 col gap12" style="padding:16px 18px;border-radius:20px">
        <div class="row" style="align-items:flex-end"><span class="grow col"><span class="small">${s.totalFor(s.shiftsWord(c.list.length))} · ${decH(total)} ${s.h}</span><span class="num" style="font-size:34px">${dur(total)}</span></span>
          <span class="col" style="align-items:flex-end"><span class="small" style="color:var(--greenText)">${s.earnings}</span><span class="num" style="font-size:24px;color:var(--green)">${money(total / 60 * rate)} ₼</span></span></div>
        <div class="row sb small"><span>${s.normTotal(dur(normT))}</span><span style="font-weight:600;color:${over > 0 ? '#FF8A8A' : over === 0 ? 'var(--green)' : 'var(--t2)'}">${over >= 0 ? s.overBy(hm(over)) : s.underBy(hm(-over))}</span></div>
        <button class="btn press" style="height:48px" data-act="calcSave" ${c.list.length ? '' : 'disabled'}>${ic('plus', 18, '#fff')}${s.saveToHistory}</button></div>`;
  } else if (c.mode === 1) {
    const total = c.rows.reduce((a, b) => a + b, 0);
    body = `<span class="sub">${s.sumHint}</span>
      ${c.rows.map((m, i) => `<div class="row gap10"><span style="width:28px;height:28px;border-radius:14px;background:var(--s3);display:flex;align-items:center;justify-content:center;font-size:12px;font-weight:700">${i + 1}</span>
        <input type="time" class="field num" style="height:50px;font-size:20px;flex:1" value="${minToTime(m)}" data-change="calcRow" data-i="${i}">
        <button class="iconbtn press" data-act="calcRowDel" data-i="${i}" aria-label="x">${ic('close', 16, '#FF8A8A')}</button></div>`).join('')}
      <button class="press row gap6 jc" style="height:46px;border-radius:14px;border:1px dashed #3A3A3A;font-size:14px;font-weight:600;color:#D4D4D4" data-act="calcRowAdd">${ic('plus', 16, '#D4D4D4')}${s.addRow}</button>
      <div class="card2 row" style="padding:18px;border-radius:20px"><span class="grow col"><span class="small">${s.totalWord} · ${decH(total)} ${s.h}</span><span class="num" style="font-size:34px">${dur(total)}</span></span>
        <span class="num" style="font-size:22px;color:var(--green)">${money(total / 60 * rate)} ₼</span></div>`;
  } else {
    const amt = Math.max(0, parseFloat(String(c.want).replace(',', '.')) || 0), need = Math.round(amt / rate * 60), sh = Math.ceil(need / norm);
    const since = todayED() - 28, recent = D.shifts.filter((x) => shDay(x) >= since).length, perWeek = recent >= 4 ? recent / 4 : 5;
    const days = sh ? Math.ceil(sh / perWeek * 7) : 0;
    body = `<span class="sub">${s.goalHint}</span>
      <label class="row" style="height:64px;border-radius:16px;border:1px solid var(--line);background:var(--s2);padding:0 16px"><input class="num" type="text" inputmode="decimal" id="calcWant" value="${esc(c.want)}" data-change="calcWant" style="flex:1;min-width:0;border:none;background:transparent;font-size:30px;outline:none"><span class="num" style="font-size:26px;color:var(--t2)">₼</span></label>
      <div class="row gap8">${['100', '200', '300', '500'].map((v) => `<button class="chip press num" style="font-size:14px" data-act="calcWantP" data-v="${v}">${v}</button>`).join('')}</div>
      <div class="card2 col gap14" style="padding:20px;border-radius:20px"><div class="col"><span class="num" style="font-size:44px">${dur(need)}</span><span class="sub">${s.needAtRate(money(rate))}</span></div>
        <div style="height:1px;background:var(--line)"></div>
        <div class="row gap12"><span style="width:40px;height:40px;border-radius:12px;background:var(--accSoft);display:flex;align-items:center;justify-content:center">${ic('cal', 20, 'var(--accHi)')}</span><span class="grow" style="font-size:15px">${s.shiftsOf(s.shiftsWord(sh), D.settings.normHours)}</span></div>
        <div class="row gap12"><span style="width:40px;height:40px;border-radius:12px;background:var(--greenBg);display:flex;align-items:center;justify-content:center">${ic('chart', 20, 'var(--green)')}</span><span class="grow" style="font-size:15px">${s.inYourPace(days)}</span></div></div>`;
  }
  openModal(`<div class="full" style="animation:none"><div class="scroll" style="padding:20px 20px calc(24px + var(--sab))"><div class="col gap16">
    <div class="row gap12"><button class="iconbtn press" data-act="closeModal">${ic('left', 20, 'var(--text)')}</button>
      <div class="col"><b style="font-size:20px">${s.calcTitle}</b><span class="small">${posName(D.profile.position)} · ${money(rate)} ₼ ${s.perHour}</span></div></div>
    ${seg(s.calcModes, c.mode, 'calcMode')}
    <div class="col gap10 fade-up" key="${c.mode}">${body}</div></div></div></div>`);
}

Object.assign(ACT, {
  openRecap: (el) => { rc = { r: recapOf(+el.dataset.y, +el.dataset.m), i: 0 }; renderRecap(); },
  rcNext: () => { if (rc.i < 3) { rc.i++; renderRecap(); } },
  rcPrev: () => { if (rc.i > 0) { rc.i--; renderRecap(); } },
  rcShare: () => { drawRecapCard(rc.r, rc.i).toBlob((b) => shareBlob(b, `ucet-smen-itogi-${rc.r.y}-${pad(rc.r.m + 1)}-${rc.i + 1}.png`), 'image/png'); },
  calc: () => { calcSt = calcSt || { mode: 0, list: [[600, 1080]], rows: [480], want: '300' }; renderCalc(); },
  calcMode: (el) => { calcSt.mode = +el.dataset.i; renderCalc(); },
  calcDel: (el) => { calcSt.list.splice(+el.dataset.i, 1); renderCalc(); },
  calcAdd: () => { const l = calcSt.list; l.push(l.length ? l[l.length - 1].slice() : [600, 1080]); renderCalc(); },
  calcAddP: (el) => { calcSt.list.push([+el.dataset.a, +el.dataset.b]); renderCalc(); },
  calcRowDel: (el) => { calcSt.rows.splice(+el.dataset.i, 1); renderCalc(); },
  calcRowAdd: () => { calcSt.rows.push(480); renderCalc(); },
  calcWantP: (el) => { calcSt.want = el.dataset.v; renderCalc(); },
  calcSave: () => {
    const s = S(), n = calcSt.list.length, first = todayED() - (n - 1);
    confirmDialog(s.saveHistTitle, `${esc(s.saveHistText)}<input type="date" class="field" id="calcDate" style="margin-top:12px" value="${edToISO(first)}">`, s.saveToHistory, () => {}, false);
    $('[data-act=confirmOk]').dataset.act = 'calcSaveOk';
  },
  calcSaveOk: () => {
    const v = $('#calcDate').value, start = v ? isoToED(v) : todayED(), rate = rateOf(D.profile.position);
    calcSt.list.forEach(([a, b], k) => { const st = startOfED(start + k) + a * 6e4; D.shifts.push({ id: newId(), start: st, end: st + spanMin(a, b) * 6e4, note: '', manual: true, rate }); });
    save(); closeModal(); refresh(); toast(S().savedToHistory);
  },
});
Object.assign(CHANGE, {
  calcA: (el) => { calcSt.list[+el.dataset.i][0] = timeToMin(el.value); renderCalc(); },
  calcB: (el) => { calcSt.list[+el.dataset.i][1] = timeToMin(el.value); renderCalc(); },
  calcRow: (el) => { calcSt.rows[+el.dataset.i] = timeToMin(el.value); renderCalc(); },
  calcWant: (el) => { calcSt.want = el.value; renderCalc(); },
});

// ---------------------------------------------------------------- start
decideRoute();
langSel = D.settings.lang || 'ru';
checkPromotion();
render();
if (route === 'main' && !D.settings.promotionShown && D.profile.position === 'CREW' && D.profile.workStartDay != null) {
  const s = S(); confirmDialog(s.promoTitle, esc(s.promoText), s.ok, () => {}, false); setSettings({ promotionShown: true });
}
setInterval(() => tick(false), 250);
setInterval(() => { if (route === 'main' && !$('#modal').innerHTML) renderPages(); }, 60000);
document.addEventListener('visibilitychange', () => { if (document.visibilityState === 'visible') refresh(); });
setupSW();
if (navigator.storage && navigator.storage.persist) navigator.storage.persist().catch(() => {});
