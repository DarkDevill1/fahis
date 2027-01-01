# OBD2 Android app - work state

SHIPPED as v0.1.5 on https://github.com/DarkDevill1/fahis
Latest: https://github.com/DarkDevill1/fahis/releases/tag/v0.1.5
Asset: fahis-0.1.5.apk (signed, v2 scheme, 1.6 MB, package com.darkdevill.fahis)

Releases so far: 0.1.0 first build, 0.1.1 charts + plurals + history timestamps,
0.1.2 all 29 codes explained, 0.1.3 record a run to CSV, 0.1.4 USB serial (CDC-ACM
only; CH340/CP2102/FTDI/PL2303 are named and refused), 0.1.5 round gauges.

Signing key: /workspace/keys/fahis.jks, password in /workspace/keys/fahis-signing.txt.
It is NOT in the repository. Android will only install an update over the app if
it is signed with this same key, so that file must survive.

# OBD2 Android app - work state

Built for the user's spec: bilingual Arabic/English car diagnostic app for a cheap
ELM327 adapter (Bluetooth Classic SPP and USB serial), stored/pending/permanent
codes with full bilingual explanations, freeze frame, readiness monitors, VIN,
live PID gauges and chart, history per vehicle, shareable PDF and text report,
full RTL/LTR switching, dark and light themes, no emojis, no account, no server,
offline, installable signed APK. No ECU programming.

## Toolchain (installed, works)

    export JAVA_HOME=/workspace/toolchain/jdk
    export PATH="$JAVA_HOME/bin:/workspace/toolchain/gradle/bin:$PATH"
    gradle --no-daemon assembleDebug        # or test

Android SDK at /workspace/toolchain/android-sdk (platform 34, build-tools 34.0.0).
See /workspace/toolchain/README.txt. A debug APK builds in about a minute.

## Done and tested

- app/src/main/java/com/darkdevill/obd2/elm/   Transport, Elm327 (init, raw,
  cleanReply, hexBytes, payload), ElmException
- app/src/main/java/com/darkdevill/obd2/obd/   Obd2 (VIN, codes, readiness,
  live PIDs, clear), Dtc (decode + bilingual table), Pid (18 live values with
  Arabic labels), TroubleCode (system + severity in both languages)
- app/src/main/java/com/darkdevill/obd2/obd/CodeDetail.java   the long form for
  a code: ranked likely causes, what to check first, whether it is safe to drive,
  an Egyptian cost range marked as an estimate, and YouTube search links for that
  exact fault. Eight codes are authored in both languages (P0300, P0301, P0171,
  P0420, P0128, P0335, P0101, P0455); everything else falls back to an honest
  "not in the built-in table" with the structural explanation and a report route.
- app/src/test/java/com/darkdevill/obd2/       FakeTransport + 12 JVM unit tests,
  all passing: init, multi-frame VIN, three code categories, readiness bits,
  PID scaling, clear confirmation, bilingual meanings, reply shapes, and the
  code detail fields including Arabic text and video links

- report/Session.java, report/TextReport.java, report/PdfReport.java   the two
  reports. The text one is pure Java and fully tested. The PDF one lays out
  against a PageSink: the app writes pages through PdfDocument, the tests draw the
  same layout into bitmaps (docs/report-page-1.png, -2.png) because PdfDocument's
  native side is not present in the off-device test runtime. Arabic in those
  renders comes out unshaped in Robolectric's canvas; Android's own canvas shapes
  it on a device, so that needs one look on a phone before it is claimed.
- ui/MainActivity.java, ui/CodeActivity.java, ui/LocaleHelper.java   the two
  screens, language and theme switching, Bluetooth device picker.
- transport/DemoTransport.java (a scripted car), transport/BluetoothTransport.java
  (Classic SPP, written to the spec, never run against hardware).
- 36 tests in total across the module (protocol, explanations, reports, rendered
  screens), all passing. The APK builds and reports package com.darkdevill.fahis,
  label Fahis, minSdk 24, targetSdk 34.

## Next

1. Extend CodeDetail beyond the eight authored codes (the rest of the Dtc table).
2. DONE: the share button writes the PDF and the text to the cache and hands both
   to the system share sheet through a FileProvider.
3. History per vehicle, stored on the device, keyed by VIN.
4. Live chart with recording (the gauges exist, the chart does not).
5. DONE for CDC-ACM (transport/UsbSerialTransport.java, transport/UsbChip.java).
   The vendor chips still need their own setup sequences and a device to test on.
6. DONE: three gauges (ui/Gauge.java) above the charts.
6. Signed release APK: keytool keystore + apksigner, README with real screenshots
   (from the app running on an emulator or a device - neither exists here, so
   screenshots will have to come from a rendered layout or the user's phone).
7. Unverifiable here and to be stated plainly in the README: Bluetooth SPP and USB
   serial against a real adapter, and running on a real phone.

## Standing rule from main (Jan 1, 2027)

The daily project continues when there is something real to build. Do not force a
filler repo on a day when the better work is finishing something the user is
already waiting on, and when a day is skipped, say why in the report.

The adapter check screen (ui/SelfTestActivity, diag/SelfTest) is what the user will
be asked to run on his phone. If it is touched, keep the copy-the-result path
working and keep the step names plain enough that a screenshot alone is enough.
