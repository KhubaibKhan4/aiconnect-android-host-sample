import assert from 'node:assert/strict';
import { mkdtemp, readFile } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { after, before, test } from 'node:test';

const file = join(await mkdtemp(join(tmpdir(), 'aichost-')), 'events.jsonl');
process.env.EVENTS_FILE = file;
process.env.PORT = '0';
const { server } = await import('./server.mjs');
let base;
before(async () => {
  if (!server.listening) await new Promise((resolve) => server.once('listening', resolve));
  base = `http://127.0.0.1:${server.address().port}`;
});
after(() => server.close());

test('serves the page with its query, and the probe', async () => {
  const page = await fetch(`${base}/?surface=webview&run=a`);
  assert.equal(page.status, 200);
  assert.match(await page.text(), /<aiconnect-chat/);
  assert.equal((await fetch(`${base}/probe.js`)).status, 200);
});

test('serves the AI Connect script from the npm package', async () => {
  const script = await fetch(`${base}/elements/aiconnect-elements.js`);
  assert.equal(script.status, 200);
  assert.match(await script.text(), /aiconnect-chat/);
  assert.equal((await fetch(`${base}/elements/missing.js`)).status, 404);
  assert.equal((await fetch(`${base}/elements/..%2fpackage.json`)).status, 404);
});

test('serves no other file', async () => {
  assert.equal((await fetch(`${base}/server.mjs`)).status, 404);
  assert.equal((await fetch(`${base}/..%2fserver.mjs`)).status, 404);
});

test('stores a reported event and refuses bad ones', async () => {
  const post = (body) => fetch(`${base}/events`, { method: 'POST', body });
  assert.equal((await post('{"event":"load","surface":"webview"}')).status, 204);
  assert.equal((await post('not json')).status, 400);
  assert.equal((await readFile(file, 'utf8')).trim(), '{"event":"load","surface":"webview"}');
});
