<p align="center">
  <img src="docs/images/header.svg" width="100%" alt="NoChoice Alarm">
</p>

<h1 align="center">What gets you out of bed?</h1>

<p align="center">An offline Android alarm clock. Swipe to dismiss, or put the off switch in another room with a printed QR code.</p>

<p align="center">
  <a href="https://github.com/elementbrome/NoChoiceAlarm/releases/latest"><img alt="Download APK" src="https://img.shields.io/github/v/release/elementbrome/NoChoiceAlarm?style=for-the-badge&amp;label=APK&amp;color=63e6be&amp;labelColor=162334"></a>
  <a href="https://f-droid.org/packages/com.qralarm.app/"><img src="https://img.shields.io/badge/F--Droid-19756a?style=for-the-badge" alt="F-Droid"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-162334?style=for-the-badge" alt="Android 8.0+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/GPL-v3-162334?style=for-the-badge" alt="GPL v3"></a>
</p>

<p align="center">
  <a href="docs/README.fr.md">Français</a> ·
  <a href="CHANGELOG.md">What’s new</a> ·
  <a href="https://github.com/elementbrome/NoChoiceAlarm/issues">Report a bug</a>
</p>

## One alarm, three challenges

Set a 7:30 alarm. Scan the QR code by the coffee machine, solve a sum, then tap the color of the ink. In the example below, **green** is the right answer.

<p align="center">
  <img src="docs/images/alarm.png" width="49%" alt="7:30 alarm with QR Code, Math and Stroop">
  <img src="docs/images/stroop.png" width="49%" alt="Stroop challenge with RED printed in green">
</p>

*Android interface previews from the 1.8.3 layout tests.*

New alarms start with a simple swipe. Pick up to three challenges and drag them into order, or shuffle them each morning.

| If you wake up best by… | Try |
| --- | --- |
| Getting out of bed | Scan a **QR code** or find a brighter spot with **Light**. |
| Thinking | Set your own **Math** rules, play **Stroop** or type a **mirror word** backwards. |
| Moving | **Draw** a shape or **rotate** your phone to match the prompt. |
| Paying attention | Repeat a **memory** sequence or try **Face Challenge** (experimental). |

## Already awake?

**Wake-up Check** gives you 30 seconds to cancel an upcoming ring. Choose whether it appears before the main alarm and reminders, or only before reminders.

For a **7:30** alarm with a **5-minute reminder**, the first check can appear at **7:29:30**. If you dismiss the ringing alarm at **7:32**, the reminder is due at **7:37**. Confirm at **7:36:30** to skip it.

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
