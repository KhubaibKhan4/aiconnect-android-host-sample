# Results

AI Connect 0.1.27 (`@tensorpass/aiconnect-elements`) unless a row says 0.1.24. The page is on `http://localhost:7107` with no site key.

"Not tested" means exactly that. Nothing here is inferred from the docs unless it says so.

## Devices

| | Device | Android | Chrome and WebView | TensorPass app |
| --- | --- | --- | --- | --- |
| A | Emulator, Medium Phone, arm64 | 17 | 145.0.7632.218 | Not installed at first, then 0.2.6 |
| B | Xiaomi 21061119AG phone | 13 | Chrome 159.0.8154.112 | 0.2.8 |

## Summary, device A

| | WebView | Custom Tab | External browser |
| --- | --- | --- | --- |
| What the chat offers | Install AI Wallet, Sign in with OpenRouter | Use TensorPass, Sign in with OpenRouter | Use TensorPass, Sign in with OpenRouter |
| Use TensorPass, app not installed | Not offered | Opens Google Play; Back returns to the tab, session kept | Not tested |
| Use TensorPass, app 0.2.6, SDK 0.1.27 | Not tested | Opens the app, which crashes after Approve. Never connects | Not tested |
| Use TensorPass, app 0.2.6, SDK 0.1.24 | Not tested | Connects, and returns to the same Custom Tab | Connects, and returns to the same Chrome tab |
| Host app killed while connected, SDK 0.1.24 | Not tested | Stays connected | Not tested |
| Return link to the host app | Works | Works, and closes the tab | Works, and leaves the tab open in Chrome |
| Cookie and `localStorage` on the next opening | Kept | Kept | Kept from the Custom Tab |
| `sessionStorage` on the next opening | New | New | Opened once: new, not shared with the Custom Tab |
| Shares cookie and `localStorage` with Chrome | No | Yes | Yes |
| Host app killed in the background | Page reloads; `sessionStorage` lost | Page stays as it was, `sessionStorage` kept | Page stays as it was, `sessionStorage` kept |

**What this suggests:** for a site with AI Connect, a Custom Tab is the better host. It is the in-app surface that offers Use TensorPass, and the page outlives the host app. With SDK 0.1.24 it also connects to the TensorPass app and returns the visitor to the same tab. With SDK 0.1.27, the app 0.2.6 crashed after Approve on device A ([tensorpass/aiconnect#1245](https://github.com/tensorpass/aiconnect/issues/1245)). The app 0.2.8 connected with it on device B, below.

## First approval from a Custom Tab, device B, 29 December 2026

A phone, SDK 0.1.27 and TensorPass 0.2.8. Each run used an address the app had not seen, so it asked for approval.

| | Host app killed while TensorPass asked | Host app left running |
| --- | --- | --- |
| Where the visitor lands after Approve | The same Custom Tab, by itself | The same Custom Tab, by itself |
| Page | Not reloaded, `sessionStorage` kept | Not reloaded, `sessionStorage` kept |
| Connected | Yes, "Answers with ChatGPT" | Yes, "Answers with ChatGPT" |
| What the host app learns | Nothing. It was not restarted | "Custom tab shown", which says only that the tab is visible again |
| TensorPass crash | None | None |

One run each. No chat message was sent.

1. In the first run, `am kill` ended the host app 4 seconds after TensorPass opened. The visitor approved over a minute later, after Chrome had frozen the page. The page resumed and connected. Android also asked for TensorPass's notification permission in this run, the step where 0.2.6 crashed on device A.
2. After Approve, TensorPass opened the site's home page in a second Custom Tab for about 1.5 seconds. That is the landing AI Connect's README describes. It loaded with its own `sessionStorage`, then closed, and the first tab came back.
3. When the visitor later left the tab, Android started the host app again and restored its screen from saved state.

### "Open it here" leaves the Custom Tab

With SDK 0.1.24, TensorPass first asked where to use the site. After "Open it here", the page opened again in TensorPass's own browser, with new storage, and connected there. The Custom Tab stayed behind, not connected.

On the next new address, TensorPass opened its own browser without asking. After the visitor opened that page in Chrome from TensorPass, the next hand-over stayed with Chrome. So the app seems to remember the choice across addresses.

## WebView, device A, 28 December 2026

1. **No wallet.** The page has no `window.aiwallet`, and the chat offers "Install AI Wallet" and "Sign in with OpenRouter". This matches the docs' row for a web view inside another app.
2. **Install AI Wallet replaces the site.** The link opens `https://tensorpass.app/wallet` in the same WebView, because this app doesn't support multiple windows (the WebView default). Back returns to the site, which reloads and keeps its `sessionStorage`.
3. **A killed host app loses `sessionStorage`.** After `am kill`, Android restored the activity and `WebView.restoreState` reloaded the page. The cookie and `localStorage` were kept, and `sessionStorage` was new. AI Connect's docs say it keeps the conversation there, so a host app should expect to lose it. I did not test that with a real conversation, or during a sign in.

## Custom Tab and browser, device A, 28 December 2026

1. **Use TensorPass is offered in both.** A Custom Tab sends Chrome's normal user agent, so the page treats it as Chrome.
2. **Without the app, Use TensorPass opens its Google Play address.** Google Play was signed out on this emulator, so it showed its sign in screen and not the listing. Back returned to the Custom Tab with the same page and `sessionStorage`.
3. **The page outlives the host app.** With the Custom Tab in the background, `am kill` ended the host process. Opening the app from its icon showed the same page, not reloaded.
4. **The return link works after that too.** Android started a new host process, closed the tab and restored `MainActivity` from its saved state.
5. **Custom Tab events stop when the host app is killed.** The new process gets none for the tab that is still open, so a host app can't rely on them to learn that a visitor finished.
6. **Storage is shared with Chrome, not with the WebView.** The browser showed the cookie and `localStorage` ids that the Custom Tab wrote. The Custom Tab had not seen the WebView's.

## Custom Tab with TensorPass 0.2.6, device A, 28 December 2026

1. Use TensorPass opened the app, which named the site `localhost:7107` and offered "Open it here" and "Stay in Chrome". I chose Stay in Chrome.
2. The app asked for a new wallet, then an AI account (ChatGPT), then Approve.
3. After Approve, Android asked for the notification permission, which ended up granted. TensorPass then crashed with a `NullPointerException` in `MainActivity.onRequestPermissionsResult`.
4. The Custom Tab came back to the front with the same page and `sessionStorage`, still offering Use TensorPass. This shows what a crash does. It does not show where a working approval lands.

The log shows a second crash 43 seconds later with the same exception, this time from the app's WebView (`onPostMessage`). Both traces are in [evidence/tensorpass-0.2.6-crash.txt](evidence/tensorpass-0.2.6-crash.txt).

They match the ones reported for 0.2.6 in [tensorpass/aiconnect#1245](https://github.com/tensorpass/aiconnect/issues/1245). A comment there reports that the crash follows the hand-over's `binding` parameter, sent since SDK 0.1.25, and that SDK 0.1.24 connects with the app 0.2.6. The next section confirms the second part.

## Custom Tab and browser with SDK 0.1.24 and TensorPass 0.2.6, device A, 28 December 2026

The site had already been approved in the run above, so the app did not ask again.

1. **It connects.** Use TensorPass opened the app for about a second, then returned. The chat showed "Answers with ChatGPT", and the page held an open socket to the app on `127.0.0.1:47760`. No crash.
2. **The visitor lands in the same Custom Tab**, in the host app's task, not in a full Chrome window. The page was not reloaded and kept its `sessionStorage`.
3. **The connection survives a killed host app.** After Home and `am kill`, opening the host app from its icon showed the same connected page on the same socket.
4. **The external browser behaves the same way**, and returns to its own tab.

No chat message was sent, so these runs show a connection, not an answer. Screenshot: [evidence/custom-tab-connected-sdk-0.1.24.png](evidence/custom-tab-connected-sdk-0.1.24.png).

## Still to test

- [ ] WebView: does Sign in with OpenRouter finish, and does it survive a killed host app?
- [ ] A chat answer through the connection
- [ ] Decline instead of Approve
- [ ] WebView and external browser on a real phone
