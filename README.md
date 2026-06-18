# GlyphSync — sync Nothing Phone (2a) Glyphs to your ringtone on WhatsApp calls

WhatsApp calls fire a random-looking Glyph pattern on the Nothing Phone (2a) instead of
following your ringtone. That's because WhatsApp (like every third-party app) doesn't ship
the Glyph choreography that Nothing bakes into its own ringtones — it's a
[known issue](https://nothing.community/d/14644-glyph-lights-not-syncing-with-ringtone-while-getting-whatsapp-calls)
with no system-side fix.

GlyphSync works around it: it detects the incoming WhatsApp call, reads the **live audio
envelope of whatever ringtone is actually playing**, and drives the Glyph C-strip as a
loudness meter (plus peak flashes on the A/B zones) via Nothing's official Glyph Developer
Kit. The lights follow your real ringtone, in real time.

> ⚠️ This is a working scaffold, not a tested release. It was written without a device
> attached. You build it in Android Studio and test on your phone. The three things most
> likely to need attention are flagged below.

## How it works

```
WhatsApp call rings
   │
   ▼
CallNotificationListener   ← NotificationListenerService, matches com.whatsapp CATEGORY_CALL
   │ start
   ▼
GlyphSyncService (foreground)
   │   Visualizer on output-mix session 0  → RMS loudness 0..1
   ▼
GlyphController → GlyphManager.displayProgress(C-strip) + toggle(A/B) on peaks
   │ stop (call answered / declined / missed → notification removed)
   ▼
turnOff + release
```

## Build & install

1. **GDK jar — already included.** `app/libs/KetchumSDK_Community_20250319.jar` is the
   classic Glyph SDK (the one the Phone 2a uses). It was pulled from commit `31b9c82` of
   [Nothing-Developer-Programme/Glyph-Developer-Kit](https://github.com/Nothing-Developer-Programme/Glyph-Developer-Kit/tree/31b9c825b233f964d58bcbd53ec93e134acf35df/sdk);
   note the repo's current `main` only ships the *matrix* SDK for the Phone 3, which would
   NOT work on your 2a. Nothing to do here.
2. **Get a GDK API key** from Nothing's Developer Programme and paste it into
   `AndroidManifest.xml` at `NothingKey` → `value`.
   *On Android 16+ / newer NothingOS the key is no longer enforced — you can leave the
   placeholder, but you still need the jar from step 1.*
3. Open the project in **Android Studio** (Giraffe or newer), let it sync Gradle.
4. Plug in the phone with USB debugging on, **Run** (or `./gradlew installDebug`).
5. On the phone, open **GlyphSync** and:
   - tap **Grant notification access** → enable GlyphSync in the list,
   - tap **Grant microphone permission** → Allow,
   - then **Test sync**: play any audio and watch the Glyphs track it; **Stop test** to end.
6. In **Settings → Glyph Interface**, set WhatsApp's notification Glyph to **off/minimal** so
   Nothing's own random pattern doesn't fight this app. Call yourself on WhatsApp to confirm.

## The three things to watch

1. **`Visualizer` on session 0 may be blocked.** Reading the *global* output mix needs
   `RECORD_AUDIO`, and some hardened Android builds disallow it for non-system apps. If the
   meter never moves during a real call, that's the cause. **Fallback:** instead of capturing
   live audio, read your WhatsApp ringtone file, pre-compute its amplitude envelope once, and
   replay that envelope on a timer when the call notification appears. It loses perfect phase
   lock but needs no mic permission. Hook point: replace `startVisualizer()` in
   `GlyphSyncService.kt`.

2. **GDK builder method names drift between jar versions.** The calls in
   `GlyphController.kt` (`displayProgress`, `toggle`, `buildChannel(Glyph.Code_23111.*)`)
   match the documented community SDK, but if your specific jar won't compile, open that
   release's sample app and match its method names — the flow
   (`register → openSession → displayProgress`) is stable.

3. **Notification matching.** WhatsApp tags the ringing call as `CATEGORY_CALL`, which is what
   the listener keys on, with a text fallback. If a future WhatsApp build changes this, adjust
   `isWhatsAppIncomingCall()` in `CallNotificationListener.kt`. For WhatsApp Business, also
   match package `com.whatsapp.w4b`.

## Files

| File | Role |
|------|------|
| `CallNotificationListener.kt` | Detects the WhatsApp incoming-call notification |
| `GlyphSyncService.kt` | Foreground service: live audio → loudness |
| `GlyphController.kt` | Wraps Nothing's GlyphManager / GDK |
| `MainActivity.kt` | Permission setup + test buttons |
```
