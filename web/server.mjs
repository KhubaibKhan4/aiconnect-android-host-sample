// Serves the test page on this computer only and writes the events the page reports to web/events.jsonl.
// The phone reaches it with: adb reverse tcp:7107 tcp:7107
import { appendFile, readFile } from 'node:fs/promises';
import { createServer } from 'node:http';
import { fileURLToPath } from 'node:url';

const PORT = Number(process.env.PORT ?? 7107);
const EVENTS = process.env.EVENTS_FILE ?? fileURLToPath(new URL('events.jsonl', import.meta.url));
const FILES = { '/': ['index.html', 'text/html'], '/probe.js': ['probe.js', 'text/javascript'] };
// The AI Connect script comes from the npm package, so a test does not depend on a CDN.
const ELEMENTS = new URL('node_modules/@tensorpass/aiconnect-elements/dist/', import.meta.url);
const ELEMENTS_PATH = /^\/elements\/([\w-]+\.js)$/;
const MAX_BODY = 16_384;

async function body(request) {
  let text = '';
  for await (const chunk of request) {
    text += chunk;
    if (text.length > MAX_BODY) throw new Error('too large');
  }
  return text;
}

export const server = createServer(async (request, response) => {
  const { pathname } = new URL(request.url, 'http://localhost');
  try {
    if (request.method === 'POST' && pathname === '/events') {
      const event = JSON.parse(await body(request));
      await appendFile(EVENTS, `${JSON.stringify(event)}\n`);
      console.log(event.at, event.surface, event.run, event.event, JSON.stringify(event.detail));
      response.writeHead(204).end();
      return;
    }
    const script = ELEMENTS_PATH.exec(pathname);
    const file = script ? [new URL(script[1], ELEMENTS), 'text/javascript'] : FILES[pathname];
    if (request.method !== 'GET' || !file) {
      response.writeHead(404).end();
      return;
    }
    const content = await readFile(script ? file[0] : new URL(file[0], import.meta.url));
    response.writeHead(200, { 'Content-Type': `${file[1]}; charset=utf-8`, 'Cache-Control': 'no-cache' }).end(content);
  } catch (error) {
    response.writeHead(error.code === 'ENOENT' ? 404 : 400).end();
  }
});

server.listen(PORT, '127.0.0.1', () => console.log(`Test page on http://localhost:${server.address().port}`));
