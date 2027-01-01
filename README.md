# Fahis

An Android app that reads a car through a cheap ELM327 adapter and explains what
is wrong, in Arabic and English at the same time.

Pair a Bluetooth ELM327, open the app, and it reads the VIN, the warning light,
the readiness monitors, and the stored, pending and permanent trouble codes. Tap
any code and you get what it means in both languages, the likely causes in order,
what to check first, whether it is safe to keep driving, what it usually costs in
Egypt, and video searches for that exact fault.

Everything stays on the phone. No account, no server, no upload.

## Screenshots

These are rendered from the app's real layouts by the test suite, not mocked up.

| Vehicle and codes, light | The same screen, Arabic and RTL |
| --- | --- |
| ![main screen, light](docs/main-en.png) | ![main screen, Arabic](docs/main-ar.png) |

| Dark theme | One code, both languages |
| --- | --- |
| ![main screen, dark](docs/main-dark.png) | ![code detail, English](docs/code-en.png) |

| The same code in Arabic | History per vehicle |
| --- | --- |
| ![code detail, Arabic](docs/code-ar.png) | ![history](docs/history-en.png) |

| History in Arabic | The adapter check |
| --- | --- |
| ![history, Arabic](docs/history-ar.png) | ![adapter check](docs/selftest-en.png) |

## Install

Download `fahis-0.1.8.apk` from the latest release and open it on the phone.
Android will ask you to allow installing from this source; that is normal for an
app that is not on the Play Store.

The app needs Android 7.0 or newer. It runs in light, dark or system theme, and the
language switches between Arabic and English from the top of the screen.

## Using it

1. Pair the ELM327 in the phone's Bluetooth settings first. The app picks from
   the paired devices; it does not scan or pair for you.
2. Open Fahis and press Connect adapter, or Connect USB adapter if it is a cable.
3. With no adapter in hand, press Open the demo car: it fills the screen from a
   recorded session so you can see what the app does.

## What it reads

- VIN, from the multi-frame reply
- MIL state, stored code count, and which readiness monitors are supported and
  which are not ready yet
- Stored, pending and permanent trouble codes
- Live values: engine speed, vehicle speed, coolant temperature, module voltage,
  throttle position, and more in the PID table
- Three gauges, engine speed, vehicle speed and coolant, with the number and the
  arc that says where it sits
- Two live charts, engine speed and vehicle speed, that keep the last few hundred
  samples so you can see whether a value is climbing or settling

## What a code gives you

- The meaning in English and Arabic
- The likely causes, ranked
- What to check first
- Whether it is safe to keep driving, with the reason
- A typical Egyptian repair cost as a range, marked as an estimate and not a quote
- One or two YouTube searches built for that exact fault, so the links never go
  stale

All 29 codes in the built-in table carry the full written explanation in both
languages: the misfire family, the fuel trim and air metering codes, the catalyst
and evaporative codes, the idle, speed, voltage, transmission, ABS and network
codes. A code outside the table still decodes, gets its system, its severity and a
structural explanation, and says plainly that the long form is not written for it
rather than inventing detail.

## Reports and history

The Share report button writes a PDF and a text version to the app's cache and
opens the system share sheet, so a report goes to a mechanic over WhatsApp with
the Arabic intact. Record this run keeps the live values while you drive and
shares them as a CSV when you stop. Every read is saved on the phone, grouped by VIN, and the
History screen shows each car with its last codes.

## Build it yourself

    export JAVA_HOME=/path/to/jdk17
    gradle assembleDebug

Needs Android SDK platform 34 and build-tools 34.0.0, and a `local.properties`
pointing at the SDK. To build a signed release, add a `keystore.properties` with
`storeFile`, `storePassword`, `keyAlias` and `keyPassword`; the file is ignored by
git.

## Tests

    gradle test

58 tests: the adapter protocol and its reply shapes, VIN assembly from a
multi-frame answer, the three code categories, the readiness bits, the live PID
scaling, the clear confirmation, the bilingual explanations and their coverage of the whole
decode table, the video links, the history file including a half-written line, and
the reports. Seven of them render
the screens and the report pages off-device and write the PNGs in `docs/`.

## What is not verified, and what is not there

This app was built on a machine with no Bluetooth radio, no Android phone and no
emulator. So:

- Check the adapter walks the handshake one step at a time, names the step that
  failed and keeps the reply, and copies the whole thing so it can be sent to
  someone who can read it. On a cheap clone this is the difference between "it does
  not connect" and a line that says which command was refused.
- If a connection fails, the app shows the conversation it had with the adapter,
  command by command, instead of a one-line error. That is deliberate: it is the
  only way a failure on a clone adapter can be diagnosed from a distance.
- The Bluetooth Classic SPP transport has never talked to a real adapter. It is
  written to the documented protocol and its parsing is covered by the tests
  against an emulator, but the first real connection will be the first real test.
- USB serial works for standard CDC-ACM adapters only. The cheap CH340, CP2102,
  FTDI and PL2303 chips are detected and named, and the app tells you which one it
  found instead of opening it and reading nothing, because each of those needs its
  own initialisation sequence and there is no device here to test it against.
- Nothing has been run on a phone. The screens are verified as rendered images,
  not as a running app.
- The PDF is generated with Android's own PdfDocument. The layout is verified as
  images; the PDF file itself can only be produced on a device.
- Arabic inside the PDF depends on Android's text shaping, which is correct on a
  device; the off-device renderer used for the screenshots draws Arabic letters
  unjoined, so that page is worth one look on a phone.

No ECU programming, coding or tuning. The app reads. It clears codes only from a
confirmation that says what clearing hides.
