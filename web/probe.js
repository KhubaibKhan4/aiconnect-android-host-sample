// Reports which storage a surface kept, and the page's lifecycle, on screen and to server.mjs.
// Each store holds "<surface that first wrote it>-<random>", so a value shared between surfaces is easy to spot.
const params = new URLSearchParams(location.search);
const KNOWN = ['webview', 'customtab', 'browser'];
const surface = KNOWN.includes(params.get('surface')) ? params.get('surface') : 'unknown';
const run = (params.get('run') ?? 'none').replace(/[^\w-]/g, '').slice(0, 32) || 'none';
const random = () => Array.from(crypto.getRandomValues(new Uint8Array(3)), (b) => b.toString(16).padStart(2, '0')).join('');
const KEY = 'aichost_id';

function keep(read, write) {
  try {
    const found = read();
    if (found) return { id: found, state: 'kept' };
    const id = `${surface}-${random()}`;
    write(id);
    return { id, state: read() === id ? 'new' : 'refused' };
  } catch (error) {
    return { id: error.name, state: 'refused' };
  }
}

const storage = {
  cookie: keep(
    () => document.cookie.split('; ').find((c) => c.startsWith(`${KEY}=`))?.slice(KEY.length + 1),
    (id) => { document.cookie = `${KEY}=${id}; Max-Age=86400; Path=/; SameSite=Lax`; },
  ),
  localStorage: keep(() => localStorage.getItem(KEY), (id) => localStorage.setItem(KEY, id)),
  sessionStorage: keep(() => sessionStorage.getItem(KEY), (id) => sessionStorage.setItem(KEY, id)),
};

const page = random();
const log = document.getElementById('log');
function record(event, detail = {}) {
  const at = new Date().toISOString();
  log.textContent += `${at.slice(11, 23)} ${event} ${Object.keys(detail).length ? JSON.stringify(detail) : ''}\n`;
  navigator.sendBeacon('/events', JSON.stringify({ at, surface, run, page, event, detail }));
}

const wallet = () => ('aiwallet' in window ? 'window.aiwallet present' : 'no window.aiwallet');
const rows = {
  surface, run,
  ...Object.fromEntries(Object.entries(storage).map(([name, { id, state }]) => [name, `${state}: ${id}`])),
  wallet: wallet(),
  'user agent': navigator.userAgent,
};
document.getElementById('state').append(...Object.entries(rows).flatMap(([name, value]) => {
  const dt = document.createElement('dt');
  const dd = document.createElement('dd');
  dt.textContent = name;
  dd.textContent = value;
  return [dt, dd];
}));

// The host app registers this scheme. The parameters say which run came back.
document.getElementById('back').href = `aiconnecthost://return?${new URLSearchParams({ surface, run })}`;

record('load', { storage, userAgent: navigator.userAgent, navigation: performance.getEntriesByType('navigation')[0]?.type });
addEventListener('pageshow', (e) => record('pageshow', { persisted: e.persisted }));
addEventListener('pagehide', (e) => record('pagehide', { persisted: e.persisted }));
addEventListener('focus', () => record('focus'));
addEventListener('blur', () => record('blur'));
document.addEventListener('visibilitychange', () => record('visibility', { state: document.visibilityState }));
document.addEventListener('freeze', () => record('freeze'));
document.addEventListener('resume', () => record('resume'));
