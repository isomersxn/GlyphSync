# Installing GlyphSync on your phone — no programming needed

You won't install anything on your computer. GitHub builds the app for you in the cloud,
then you download the finished app straight to your phone and tap to install.

Total time: ~15 minutes, most of it waiting for the build.

---

## Part 1 — Get a GitHub account (skip if you have one)

1. On your computer, go to https://github.com/signup
2. Sign up (free). Verify your email.

## Part 2 — Put the project on GitHub

1. Go to https://github.com/new
2. **Repository name:** `GlyphSync`
3. Leave everything else as-is. Click **Create repository**.
4. On the next page, click the link **"uploading an existing file"**
   (it's in the line: *"Get started by … uploading an existing file"*).
5. Open the `GlyphSync` folder on your computer. Select **everything inside it**
   (the `app` folder, the `.github` folder, and all the loose files), and **drag it all**
   onto the GitHub upload page. Wait for the file list to finish loading.
   - Make sure you see the `.github` folder in the list — that's the part that builds the app.
6. Scroll down and click **Commit changes**.

## Part 3 — Let it build (this is automatic)

1. Click the **Actions** tab at the top of your repository.
2. You'll see a build called **"Build APK"** running (yellow dot). Wait for a **green check**
   (about 3–6 minutes). If it goes **red**, see Troubleshooting below.

## Part 4 — Download the app to your phone

1. **On your phone's browser**, go to your repository, e.g.
   `https://github.com/YOURNAME/GlyphSync`
2. On the right side, click **Releases** (or go to `…/GlyphSync/releases`).
3. Under **GlyphSync latest build → Assets**, tap **`app-debug.apk`** to download it.

## Part 5 — Install it

1. Open the downloaded `app-debug.apk` (from the notification or your Files app).
2. Android will say it can't install from this source — tap **Settings → allow this source**,
   then go back and tap **Install**. (This is normal for apps not from the Play Store.)
3. Open **GlyphSync**.

## Part 6 — Turn it on

In the GlyphSync app:
1. Tap **Grant notification access** → turn on **GlyphSync** in the list → back.
2. Tap **Grant microphone permission** → **Allow**.
   *(It uses this only to read the sound level of your ringtone — nothing is recorded.)*
3. Tap **Test sync**, play any music or video, and watch the Glyph lights follow the sound.
   Tap **Stop test** when done.

Then, so Nothing's own random pattern doesn't fight the app:
4. Phone **Settings → Glyph Interface** → find **WhatsApp** notifications → set its Glyph to
   **off / minimal**.
5. Have someone WhatsApp-call you (or call yourself from another account) to confirm.

---

## Troubleshooting

- **The build went red (failed).** Open the Actions tab → click the failed run → click the
  **build** job → expand the red step and copy the error. Send it to me and I'll fix it.
- **No "Releases" on my phone.** Use the **Actions** tab instead → open the latest run →
  scroll to **Artifacts** → download **GlyphSync-app** (this one is a .zip; tap it in your
  Files app to extract the `.apk`, then install that).
- **Lights don't move on a real WhatsApp call**, even though "Test sync" worked. That's the
  one risk I warned about — your NothingOS may block reading call audio. Tell me and I'll
  switch the app to the file-based fallback (no microphone needed).
- **App says it can't reach the Glyphs.** Make sure you're on a Nothing Phone (2a) and that
  the build used the included SDK (it does by default).
