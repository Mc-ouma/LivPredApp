# Crashlytics investigation: ec4d79ce68e9270476f5a5eeebb794f9

Investigated 2026-11-07. Status: diagnosed exception location; root trigger and corrective patch remain unverified. No runtime code changed.

## Evidence

Retrieved the issue and ten recent events using the authenticated Firebase Crashlytics v1alpha REST API for project `scorecast-7f34b`, app `1:1044408365114:android:56a5703c27d3971b9c8503`.

- Issue is OPEN, FATAL, one reported variant (`8d4e3451d3e2a6383525bb5566300f62`). First and last seen version: `2.1.3 (38)`.
- Ten retrieved events span November 4–5, 2026 UTC, from three installation identifiers. These are a sample, not total issue counts; a next-page token was returned. A subsequent 100-event request timed out.
- Four events: Infinix X6885, Android 16. Two: Infinix X6840, Android 16. Four: Samsung SM-N960U, Android 10.
- All sampled events blame `chromium-SystemWebViewGoogle6432.aab-stable-807804703`, `WV.lq.b`, and crash on a `GMA(BG)` worker thread.
- Available logs contain only MainActivity created/started/resumed lifecycle messages. Available breadcrumbs are `screen_view` and `session_start`. Some events contain neither. No custom-key field was returned.
- Sample build stamp identifies commit `35968406fba5c5e84d118ee0fb1d492dec662044`. Its version catalog uses Google Mobile Ads Next-Gen SDK 1.5.0, as does the current checkout.

Exception path (Android 16 includes an additional Objects.throwNullPointerException frame):

```text
java.lang.NullPointerException
java.util.Objects.requireNonNull
java.util.Arrays$ArrayList.<init>
java.util.Arrays.asList
WV.lq.b (chromium-SystemWebViewGoogle6432.aab-stable-807804703:1)
WV.nx1.run (chromium-SystemWebViewGoogle6432.aab-stable-807804703:17)
java.util.concurrent.ThreadPoolExecutor.runWorker
java.util.concurrent.ThreadPoolExecutor$Worker.run
java.lang.Thread.run
```

This establishes a null array passed to Arrays.asList by WebView code. It does not establish where that array originated or whether the trigger is a WebView defect or an SDK interaction. The worker name associates execution with GMA but does not identify an ad format.

## Mapping to this repository

There are no application frames in the sampled exception paths. `Objects` and `Arrays` belong to the Android runtime; `WV.lq` and `WV.nx1` belong to the installed WebView provider, not this repository. App R8 mappings cannot deobfuscate those provider symbols.

Reviewed related integration code:

- `App.kt:320–370`: initializes MobileAds on Dispatchers.IO after consent, using applicationContext. The same initialization is present at the recorded release commit.
- `App.kt:452–578,634–654`: consent callbacks and delayed SDK initialization.
- `admob/AppOpenAdManager.kt:134–190`: app-open request, lifecycle checks, and Crashlytics load breadcrumbs. No such load breadcrumb occurs in the sample.
- `admob/BannerAds.kt:170–215`: Compose banner creation, request and disposal. This file already contains user edits; no causal link to this exception was established.

A try/catch around SDK initialization cannot fix an exception subsequently raised on the SDK's worker. A null check in app UI code has no demonstrated relationship to the null array.

## Required next evidence

Obtain WebView-provider symbolication for build 807804703 (WV.lq.b and WV.nx1.run), or reproduce with that provider and capture a complete logcat. Send the sanitized stack and provider build to Google Mobile Ads/WebView support; this report does not submit anything externally. Determine the originating operation before changing its inputs, dependency version, or execution order.

Google Mobile Ads Next-Gen 1.6.0 release notes do not identify a fix for this signature. Updating the SDK speculatively, blocking an entire device family, suppressing uncaught exceptions, or disabling Crashlytics would not constitute a verified fix. Testing an affected device with an updated WebView provider can help isolate the provider, but no fixed provider version has been established here.

No build/tests were run because there is no implementation patch. Existing user changes were preserved. Raw API responses remain outside the repository in `/tmp/scorecast-crash-issue.json` and `/tmp/scorecast-crash-events.json`; they include installation identifiers and are not included in this report.

## References

- [Crashlytics issue](https://console.firebase.google.com/project/scorecast-7f34b/crashlytics/app/android:com.soccertips.predictx/issues/ec4d79ce68e9270476f5a5eeebb794f9)
- [Chromium Java stack deobfuscation](https://github.com/chromium/chromium/blob/main/docs/android_debugging_instructions.md#deobfuscating-stack-traces-java)
- [Google Mobile Ads Next-Gen release notes](https://developers.google.com/admob/android/next-gen/rel-notes)
