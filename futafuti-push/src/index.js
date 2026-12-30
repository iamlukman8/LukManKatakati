// FutaFuti Tash: tells friends that somebody came online, calls them to a room, carries their answer.
// Nothing secret is in this file. FIREBASE_KEY (the service account JSON) is a secret of the Worker.
// Every request is signed with the player's own game key; only people who hold each other as friends are reached.
const enc = new TextEncoder();
const unb = s => Uint8Array.from(atob(s), c => c.charCodeAt(0));
const b64 = b => { let s = ''; for (const x of new Uint8Array(b)) s += String.fromCharCode(x); return btoa(s); };
const url64 = s => s.replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
const out = (o, status = 200) => new Response(JSON.stringify(o), { status, headers: { 'content-type': 'application/json' } });
const KINDS = { on: 900, call: 300, one: 300, rep: 900, test: 60 };           // seconds a message stays worth showing

export async function idOf(pub) { return url64(b64(await crypto.subtle.digest('SHA-256', enc.encode(pub)))).slice(0, 22); }

// Java writes the signature as DER, WebCrypto wants r and s side by side
export function raw(der) {
  let p = 2; if (der[1] & 0x80) p += der[1] & 0x7f;
  const r = new Uint8Array(64);
  for (const at of [0, 32]) {
    if (der[p] !== 2) throw new Error('sig');
    let n = der[p + 1], a = p + 2; p = a + n;
    while (n > 32) { a++; n--; }
    r.set(der.subarray(a, a + n), at + 32 - n);
  }
  return r;
}

async function signedBy(pub, text, sig) {
  try {
    const k = await crypto.subtle.importKey('spki', unb(pub), { name: 'ECDSA', namedCurve: 'P-256' }, false, ['verify']);
    return await crypto.subtle.verify({ name: 'ECDSA', hash: 'SHA-256' }, k, raw(unb(sig)), enc.encode(text));
  } catch { return false; }
}

let pass = null;                                                              // Google's pass, good for an hour
async function google(env) {
  if (pass && pass.till > Date.now()) return pass;
  const a = JSON.parse(env.FIREBASE_KEY), now = Math.floor(Date.now() / 1000), u = o => url64(btoa(JSON.stringify(o)));
  const t = u({ alg: 'RS256', typ: 'JWT' }) + '.' + u({ iss: a.client_email, scope: 'https://www.googleapis.com/auth/firebase.messaging', aud: 'https://oauth2.googleapis.com/token', iat: now, exp: now + 3600 });
  const k = await crypto.subtle.importKey('pkcs8', unb(a.private_key.replace(/-----[^-]+-----|\s/g, '')), { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' }, false, ['sign']);
  const s = url64(b64(await crypto.subtle.sign('RSASSA-PKCS1-v1_5', k, enc.encode(t))));
  const r = await fetch('https://oauth2.googleapis.com/token', { method: 'POST', headers: { 'content-type': 'application/x-www-form-urlencoded' }, body: 'grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer&assertion=' + t + '.' + s });
  if (!r.ok) throw new Error('google ' + r.status);
  return pass = { token: (await r.json()).access_token, project: a.project_id, till: Date.now() + 50 * 60000 };
}

async function send(g, token, data, ttl) {
  const r = await fetch(`https://fcm.googleapis.com/v1/projects/${g.project}/messages:send`, {
    method: 'POST', headers: { authorization: 'Bearer ' + g.token, 'content-type': 'application/json' },
    body: JSON.stringify({ message: { token, data, android: { priority: 'HIGH', ttl: ttl + 's' } } }) });
  if (r.ok) return 'ok';
  const t = await r.text();
  return r.status === 404 || /UNREGISTERED|INVALID_ARGUMENT/.test(t) ? 'gone' : 'fail ' + r.status;
}

const text = (v, n) => typeof v === 'string' ? v.slice(0, n) : '';

export default {
  async fetch(req, env) {
    if (req.method !== 'POST') return out({ game: 'FutaFuti Tash', ready: !!(env.FIREBASE_KEY && env.PLAYERS) });
    try {
      const all = await req.text(); if (all.length > 20000) return out({ error: 'long' }, 413);
      const q = JSON.parse(all), ts = Number(q.ts);
      if (typeof q.pub !== 'string' || typeof q.body !== 'string' || !(Math.abs(Date.now() - ts) < 10 * 60000)) return out({ error: 'time' }, 400);
      if (!await signedBy(q.pub, `futapush|${q.op}|${q.ts}|${q.body}`, q.sig)) return out({ error: 'sign' }, 403);
      const me = await idOf(q.pub), b = JSON.parse(q.body), rec = await env.PLAYERS.get(me, 'json') || { tok: [], fr: [] };

      if (q.op === 'reg') {                                                   // this phone's address and the friends it wants to hear
        const tok = text(b.tok, 400), old = JSON.stringify(rec);
        const fr = (Array.isArray(b.fr) ? b.fr : []).filter(x => /^[\w-]{22}$/.test(x)).slice(0, 200).sort();
        const next = { tok: tok ? [tok, ...rec.tok.filter(x => x !== tok && x !== b.old)].slice(0, 3) : rec.tok, fr };
        if (tok && rec.tok.includes(tok)) next.tok = rec.tok;
        if (JSON.stringify(next) !== old) await env.PLAYERS.put(me, JSON.stringify(next));
        return out({ ok: true, id: me });
      }
      if (q.op === 'bye') { const tok = text(b.tok, 400); await env.PLAYERS.put(me, JSON.stringify({ tok: rec.tok.filter(x => x !== tok), fr: rec.fr })); return out({ ok: true }); }
      if (q.op !== 'say' || !Object.hasOwn(KINDS, b.k)) return out({ error: 'op' }, 400);

      const data = { k: b.k, p: me, t: String(ts) };
      for (const [f, n] of [['r', 40], ['hk', 300], ['pl', 2], ['a', 8], ['w', 80]]) if (text(b[f], n)) data[f] = text(b[f], n);
      const to = b.k === 'test' ? [me] : [...new Set(Array.isArray(b.to) ? b.to : [])].filter(x => /^[\w-]{22}$/.test(x) && x !== me).slice(0, 15);
      const g = await google(env), res = {};
      await Promise.all(to.map(async id => {
        const him = id === me ? rec : await env.PLAYERS.get(id, 'json');
        if (!him || !him.tok.length) { res[id] = 'none'; return; }
        if (id !== me && !him.fr.includes(me)) { res[id] = 'stranger'; return; }  // he must hold me as a friend too
        const r = await Promise.all(him.tok.slice(0, 2).map(t => send(g, t, data, KINDS[b.k])));
        if (r.includes('gone')) await env.PLAYERS.put(id, JSON.stringify({ tok: him.tok.filter((t, i) => r[i] !== 'gone'), fr: him.fr }));
        res[id] = r.includes('ok') ? 'ok' : r[0];
      }));
      return out({ ok: true, res });
    } catch (e) { return out({ error: String(e && e.message || e).slice(0, 80) }, 500); }
  }
};
