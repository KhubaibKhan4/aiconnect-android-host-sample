# AI Connect in a native Android app: WebView, Custom Tab or browser?

A small Kotlin app that opens the same [AI Connect](https://github.com/tensorpass/aiconnect) page in three places and records what each one does. It was written to help answer [tensorpass/aiconnect#1708](https://github.com/tensorpass/aiconnect/issues/1708).

It is an independent sample, not a TensorPass project.

Results so far are in [RESULTS.md](RESULTS.md).

## What it does

| Button | How the page opens |
| --- | --- |
| Open in WebView | In the app, with JavaScript and DOM storage on |
| Open in Custom Tab | In the default browser's Custom Tab, above the app |
| Open in External browser | In the browser's own task |

The page holds an AI Connect chat. Above it, the page shows whether its cookie, `localStorage` and `sessionStorage` are new or kept, and which surface first wrote them. The app logs its own side: process starts, activity restores, Custom Tab events and the return link. Its log survives a killed process.

## Run it

You need Node.js, the Android SDK and a phone or emulator with Android 10 or later.

```bash
cd web && npm install && npm start
```

In another terminal, from the project folder:

```bash
adb reverse tcp:7107 tcp:7107
```

```bash
./gradlew installDebug
```

`adb reverse` lets the phone open the page at `http://localhost:7107`. Run it again after you reconnect the phone. To test a deployed site, type its address in the app.

## Test the app being killed

Open a surface, press Home, then run:

```bash
adb shell am kill dev.khubaib.aiconnecthost
```

Open the app again from its icon. A new `process start` line in the log confirms that it was killed. Don't use Force stop for this: it also throws away the saved state.

## Test another AI Connect version

TensorPass 0.2.6 for Android crashes when a page on SDK 0.1.27 connects ([tensorpass/aiconnect#1245](https://github.com/tensorpass/aiconnect/issues/1245)). TensorPass 0.2.8 connected with it in our test. To test the connection with 0.1.24:

```bash
cd web && npm install --no-save @tensorpass/aiconnect-elements@0.1.24
```

`npm ci` brings back 0.1.27.

## Design notes

- **The WebView keeps web addresses inside.** AI Connect signs a web view's visitor in through the page itself, so sending those addresses to a browser would break sign in.
- **The WebView blocks every other scheme**, including `intent:`, and logs it. A page can't start other apps.
- **The return link has its own activity.** `ReturnActivity` takes `aiconnecthost://return` and clears the Custom Tab. With a `singleTask` main activity, coming back through the launcher icon would also close the tab.
- **The return link proves nothing.** Any app or page can open it, so the app only comes to the front.
- **Logged addresses have no query or fragment**, where sign in codes travel.

## Tests

```bash
./gradlew testDebugUnitTest lintDebug
```

```bash
cd web && npm test
```

## AI models

Claude Opus 5.6 wrote the code, the tests and these documents, and ran the emulator tests in RESULTS.md.
