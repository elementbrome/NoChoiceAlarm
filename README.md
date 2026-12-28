<p align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png" width="720" alt="NoChoice Alarm">
</p>

<h1 align="center">Put the off switch in your kitchen.</h1>

<p align="center">Print a QR code and stick it by the coffee machine. Tomorrow, you’ll have to get up to scan it.<br>Or stay under the covers and solve a puzzle.</p>

<p align="center">
  <a href="https://github.com/elementbrome/NoChoiceAlarm/releases/latest"><img alt="Download APK" src="https://img.shields.io/github/v/release/elementbrome/NoChoiceAlarm?style=for-the-badge&amp;label=Download%20APK&amp;color=63e6be&amp;labelColor=162334"></a>
  <a href="https://f-droid.org/packages/com.qralarm.app/"><img src="https://img.shields.io/badge/F--Droid-19756a?style=for-the-badge" alt="F-Droid"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-162334?style=for-the-badge" alt="Android 8.0+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/GPL-v3-162334?style=for-the-badge" alt="GPL v3"></a>
</p>

<p align="center">
  <a href="docs/README.fr.md">Français</a> ·
  <a href="CHANGELOG.md">What’s new</a> ·
  <a href="https://github.com/elementbrome/NoChoiceAlarm/issues">Report a bug</a>
</p>

<p align="center"><strong>Works offline · No ads · No trackers</strong></p>

## Take Tuesday off. Keep Wednesday’s alarm.

In **1.8.4**, tap a repeating alarm’s switch to skip just the next ring. Changed your mind? Tap **Undo** on the card. Heading on vacation? Pause a whole category and bring back only the alarms that were on.

See what rings next at the top of the list. Try **Warm Constellations** or **Blinds and Headlights** for a quieter start, and unlock **Misty Mountain Sunrise** at level 21.

## One alarm, up to three challenges

At **7:30**, scan a QR code in the kitchen and solve a sum. At **8:15**, warm up for a workout with a memory game and a color test. Prefer a simple swipe? Leave all challenges off.

<p align="center">
  <img src="docs/images/list-en.png" width="48%" alt="Morning coffee and workout alarms with different challenges">
  <img src="docs/images/create-en.png" width="48%" alt="New alarm with time, repeat days and sound">
</p>

## Build a sequence from 9 challenges

Drag challenges into order or shuffle them every morning. For **Math**, start with single-digit addition and work your way up to longer problems.

<p align="center">
  <img src="docs/images/order-en.png" width="48%" alt="Nine challenges with Math, Memory and Stroop in order">
  <img src="docs/images/math-en.png" width="48%" alt="Math settings with a sample problem">
</p>

## Try two challenges right here

**Stroop** · What color is the ink? &emsp; **Mirror writing** · Can you read the reflection?

<p align="center">
  <img src="docs/images/ink-en.png" width="48%" alt="A colored word and three color choices">
  <img src="docs/images/mirror-en.png" width="48%" alt="A four-letter word in a mirror">
</p>

<details>
<summary><strong>Reveal both answers</strong></summary>

**Blue**. The word GREEN is printed in blue. The mirror word is **MOON**.

</details>

## Get moving

With **Rotation**, turn your phone until the requested edge points up. If you tend to turn the sound down in your sleep, try **Lock alarm volume** in Settings.

<p align="center">
  <img src="docs/images/rotation-en.png" width="48%" alt="Rotation challenge asking for the right edge up">
  <img src="docs/images/options-en.png" width="48%" alt="Alarm volume lock and battery protection">
</p>

<details>
<summary>Compare all nine challenges</summary>

| Challenge | What you do |
| --- | --- |
| QR Code | Scan a code you placed away from your bed. |
| Math | Solve problems with the numbers and operations you chose. |
| Draw | Trace the requested shapes. |
| Memory | Repeat the sequence of highlighted tiles. |
| Light | Bring your phone into a brighter spot. |
| Rotation | Turn your phone so the indicated edge faces up. |
| Stroop | Pick the ink color, ignoring what the word says. |
| Mirror writing | Type the word shown in the mirror. |
| Face Challenge *(experimental)* | Follow the facial gesture prompts using the front camera. |

</details>

<p align="center"><a href="https://f-droid.org/packages/com.qralarm.app/"><strong>Get NoChoice Alarm on F-Droid</strong></a> · <a href="https://github.com/elementbrome/NoChoiceAlarm/releases/latest">Download the APK</a></p>

## Already awake?

**Wake-up Check** gives you 30 seconds to cancel an upcoming ring. Choose whether it appears before the main alarm and reminders, or only before reminders.


## Make it yours

- **Sound** · Choose a gradual volume increase, a vibration pattern and how loud the alarm stays during challenges.
- **Routine** · Group alarms by category. Track your streak and unlock palettes, clock styles, animations and sounds.
- **Privacy** · No Internet permission, ads or trackers. Diagnostic logs stay on your device unless you share them. [Security notes in French](SECURITY.md)

## Get started

Install from [F-Droid](https://f-droid.org/packages/com.qralarm.app/) or download the APK under [Releases](https://github.com/elementbrome/NoChoiceAlarm/releases/latest). Open Settings to check permissions and test your first alarm with the screen locked.

<details>
<summary><strong>Build and test locally</strong></summary>

Use JDK 21 and Android SDK 36. From the repository root, run

```bash
bash ./gradlew :app:assembleDebug :app:testDebugUnitTest
```

Windows PowerShell

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

APK · `app/build/outputs/apk/debug/app-debug.apk`

[Tests](docs/TEST_PLAN.md) · [Signature](docs/SIGNING.md) · [GPL v3](LICENSE)

</details>
