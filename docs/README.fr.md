<p align="center">
  <img src="../docs/images/header.svg" width="100%" alt="NoChoice Alarm">
</p>

<h1 align="center">Et si le bouton « Arrêter » était dans ta cuisine ?</h1>

<p align="center">Imprime un QR code et colle-le près de la machine à café. Demain, il faudra te lever pour le scanner.<br>Tu préfères rester sous la couette ? Résous plutôt un défi.</p>

<p align="center">
  <a href="https://github.com/elementbrome/NoChoiceAlarm/releases/latest"><img alt="Télécharger l’APK" src="https://img.shields.io/github/v/release/elementbrome/NoChoiceAlarm?style=for-the-badge&amp;label=T%C3%A9l%C3%A9charger%20APK&amp;color=63e6be&amp;labelColor=162334"></a>
  <a href="https://f-droid.org/packages/com.qralarm.app/"><img src="https://img.shields.io/badge/F--Droid-19756a?style=for-the-badge" alt="F-Droid"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-162334?style=for-the-badge" alt="Android 8.0+">
  <a href="../LICENSE"><img src="https://img.shields.io/badge/GPL-v3-162334?style=for-the-badge" alt="GPL v3"></a>
</p>

<p align="center">
  <a href="../README.md">English</a> ·
  <a href="../CHANGELOG.md">Nouveautés</a> ·
  <a href="https://github.com/elementbrome/NoChoiceAlarm/issues">Signaler un bug</a>
</p>

<p align="center"><strong>Hors ligne · Sans publicité · Sans traceurs</strong></p>

## 9 défis, jusqu’à 3 par réveil

Choisis ton heure et tes jours de réveil. Sélectionne tes défis et fais-les glisser dans l’ordre souhaité ou laisse le hasard décider. Sans défi, un glissement suffit.

<p align="center">
  <img src="images/create-fr.png" width="48%" alt="Création d’une alarme avec heure, jours et sonnerie">
  <img src="images/order-fr.png" width="48%" alt="Grille des neuf défis de réveil">
</p>

## À toi de jouer

**Stroop** · Quel bouton correspond à la couleur de l’encre ?&emsp; **Écriture miroir** · Quel mot lis-tu ?

<p align="center">
  <img src="images/ink-fr.png" width="48%" alt="Défi de couleurs Stroop">
  <img src="images/mirror-fr.png" width="48%" alt="Mot en miroir et cases à remplir">
</p>

<details>
<summary>Découvrir les deux réponses</summary>

**Vert** · Le mot ROUGE est écrit en vert. Le mot en miroir est **OURS**.

</details>

<p align="center"><a href="https://f-droid.org/packages/com.qralarm.app/"><strong>Installer NoChoice Alarm sur F-Droid</strong></a> · <a href="https://github.com/elementbrome/NoChoiceAlarm/releases/latest">Télécharger l’APK</a></p>

## Trouve ta routine du matin

| Pour te réveiller… | Essaie ces défis |
| --- | --- |
| En quittant le lit | Scanne un **QR code** ou cherche un endroit plus lumineux avec **Lumière**. |
| En réfléchissant | Choisis tes opérations de **Maths**, joue au **Stroop** ou déchiffre un mot avec **Écriture miroir**. |
| En bougeant | Reproduis un **dessin** ou tourne ton téléphone dans le sens indiqué avec **Rotation**. |
| En te concentrant | Rejoue une séquence de **Mémoire** ou essaie **Face Challenge** (expérimental). |

## Déjà réveillé ?

La **vérification du réveil** te donne 30 secondes pour annuler une sonnerie imminente. Tu peux l’activer avant l’alarme principale et ses rappels ou uniquement avant les rappels.

Pour un réveil à **7 h 30** avec un **rappel de 5 minutes**, la première vérification peut apparaître à **7 h 29 min 30 s**. Si tu arrêtes la sonnerie à **7 h 32**, le rappel est prévu à **7 h 37**. Confirme à **7 h 36 min 30 s** pour l’annuler.

## À ton rythme

- **Son** · Choisis la montée progressive du volume, le motif de vibration et le niveau sonore pendant les défis.
- **Routine** · Regroupe tes alarmes par catégorie. Suis ta progression et débloque des palettes, des horloges, des animations et des sonneries.
- **Confidentialité** · Aucune permission Internet, aucune publicité, aucun traceur. Le journal reste sur ton téléphone sauf si tu le partages. [Sécurité](../SECURITY.md)

## Première utilisation

Installe l’application depuis [F-Droid](https://f-droid.org/packages/com.qralarm.app/) ou télécharge l’APK dans [Releases](https://github.com/elementbrome/NoChoiceAlarm/releases/latest). Vérifie les autorisations dans les paramètres et teste ta première alarme avec l’écran verrouillé.

<details>
<summary><strong>Compiler et tester en local</strong></summary>

Avec le JDK 21 et le SDK Android 36, exécute ces commandes à la racine du dépôt.

```bash
bash ./gradlew :app:assembleDebug :app:testDebugUnitTest
```

Windows PowerShell

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

APK · `app/build/outputs/apk/debug/app-debug.apk`

[Tests](../docs/TEST_PLAN.md) · [Signature](../docs/SIGNING.md) · [GPL v3](../LICENSE)

</details>
