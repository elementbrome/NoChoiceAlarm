# Changelog

## [1.8.4](https://github.com/elementbrome/NoChoiceAlarm/releases/tag/v1.8.4) (versionCode 40)

Ignore une seule sonnerie, annule ce choix ou mets une catégorie en pause.
La prochaine alarme est visible en haut de la liste et les copies sont mises en évidence.
Trois nouveaux morceaux lo-fi, dont Misty Mountain Sunrise au niveau 21.
Les sons verrouillés sont classés par niveau. Face Challenge suit mieux les petites rotations.
Le changement de palette ne doit plus interrompre la navigation.

## [1.8.3](https://github.com/elementbrome/NoChoiceAlarm/releases/tag/v1.8.3) (versionCode 36)

Choisis la vérification avant les alarmes et rappels ou uniquement avant les rappels.
Les nouvelles alarmes se créent sans défi.
Face Challenge est expérimental et ses succès sont suspendus.
L’icône suit la palette active et les animations du titre ont été retravaillées.
Les autorisations manquantes sont indiquées dans la bande jaune au démarrage.

## [1.8.2](https://github.com/elementbrome/NoChoiceAlarm/releases/tag/v1.8.2) (versionCode 33)

La vérification du réveil commence 30 secondes avant les alarmes et les rappels.
Choisis le son pendant les défis : minimal, silence ou normal.
Face Challenge fonctionne hors ligne.
Partage un rapport de diagnostic depuis les paramètres.
Affichage AM/PM et modification rapide de l’heure améliorés.

## 1.8.1 (versionCode 29)

Règle le rappel à la minute près et confirme que tu es réveillé pendant le décompte pour éviter une nouvelle sonnerie. Personnalise les calculs, réorganise tes défis ou choisis un ordre aléatoire. Affiche l’heure au format système, 12 h avec AM/PM ou 24 h.

## 1.8.0 (versionCode 25)

Nouveaux défis de rotation, Stroop et écriture miroir. Classez vos alarmes par catégorie, verrouillez le volume pendant la sonnerie et recevez une alerte de batterie faible avant le réveil. Découvrez les statistiques enrichies, les succès et les récompenses personnalisables. Correction du destinataire en double dans les e-mails.

## 1.7.0 (versionCode 15)

Combinez jusqu’à trois défis parmi QR code, maths, dessin, mémoire et lumière. Réglez les rappels de 1 à 60 minutes et annulez-les depuis la notification. Suivez vos progrès et débloquez des palettes de couleurs. Liste des alarmes améliorée, nouveaux rythmes de vibration et suivi des autorisations.

## 1.6.0 (versionCode 14)

- Suppression du tri automatique de la liste des alarmes : activer une alarme la laisse à sa place.
- Correction de la fonction de rappel (snooze) : réveil fiable à la reprise avec WakeLock, `onNewIntent`, permission `SCHEDULE_EXACT_ALARM` (API 31-32) et fermeture propre sans tuer la tâche.
- QR code A4 : sélection de la taille d’impression (**Petit 3×3 cm**, **Moyen 6×6 cm**, **Grand 9×9 cm**), boutons **Enregistrer dans la galerie** et **Imprimer** alignés côte à côte et libellés mis à jour.
- Possibilité de désactiver tous les défis pour arrêter une alarme classique par un glissement du doigt sur l’écran.
- Ajout de 6 sonneries intégrées prêtes à l’emploi dès l’installation (avec pré-écoute dans le sélecteur).
- Ajout d’un 3e défi de réveil **Dessin (One Line Draw)** avec 32 formes aléatoires à tracer d’un seul trait continu sans lever le doigt, et 3 niveaux (1, 3 ou 5 formes).
- Volume d’alarme à **50 %** par défaut pour les nouvelles alarmes, avec 5 points cliquables sur la ligne (0 %, 25 %, 50 %, 75 %, 100 %) et un curseur agrandi.
- Ajout d’un bouton **Paramètres** (icône) permettant de choisir le thème (**Sombre** par défaut / **Clair** / **Système**), le premier jour de la semaine (**Lundi** par défaut), et d’envoyer un retour par e-mail (*Signaler un bug* / *Proposer une idée*).
- Version : `1.6.0`, `versionCode 14`.

## 1.5.5 (versionCode 13)

- La fenêtre d’édition n’est plus verrouillée : on peut modifier l’heure et les réglages sans glisser la fenêtre vers le haut.
- Sélecteur d’heure : si l’on touche en dehors de la fenêtre (par exemple sur **Enregistrer**) sans appuyer sur **OK**, l’heure choisie est conservée ; un toucher sur **Enregistrer** enregistre directement l’alarme. **Annuler** et le bouton retour n’appliquent toujours pas le changement.
- À l’activation d’une alarme (interrupteur de la liste) ou à son enregistrement, un message temporaire indique le temps restant, par ex. « Prochaine alarme prévue dans 4 heures et 52 minutes ».
- Bouton **Flash** du scanner QR plus grand.
- Build : les métadonnées de dépendances chiffrées ne sont plus incluses dans l’APK (recommandation F-Droid) ; l’APK signé est joint automatiquement aux releases GitHub (Java 21, comme F-Droid).
- Version : `1.5.5`, `versionCode 13`.

## 1.5.4 (versionCode 12)

- Ajout d’un bouton **Flash** dans le scanner QR. Il active/désactive la torche de la caméra lorsque l’appareil la prend en charge.
- Le cadran de sélection de l’heure n’est plus affiché en permanence dans l’éditeur.
- Toucher les heures ou les minutes ouvre désormais un sélecteur d’heure dans une fenêtre modale centrée avec **Annuler** et **OK**.
- Le cadran étant isolé dans cette fenêtre, le geste circulaire ne fait plus défiler la page d’édition.
- Version : `1.5.4`, `versionCode 12`.

## 1.5.3 (versionCode 11)

- Lorsqu’une alarme désactivée est ouverte dans l’éditeur puis enregistrée, elle est automatiquement réactivée.
- Le bouton ON/OFF de la liste conserve son comportement indépendant : désactiver une alarme depuis la liste ne la réactive pas.
- Version : `1.5.3`, `versionCode 11`.

## 1.5.2 (versionCode 10)

- L’écran de sonnerie reste utilisable au-dessus de l’écran verrouillé, sans déverrouiller le téléphone.
- Le scanner QR peut désormais être ouvert et utilisé directement pendant que le téléphone reste verrouillé.
- Le défi mathématique reste utilisable sur l’écran de sonnerie verrouillé.
- Le téléphone n’est jamais déverrouillé par l’application : après validation QR/math, l’alarme s’arrête et Android reste verrouillé.
- Compatibilité renforcée avec Android 8.0 (API 26) pour l’affichage au-dessus de l’écran verrouillé.
- Version : `1.5.2`, `versionCode 10`.

## 1.5.1 (versionCode 9)

- Suppression du blocage qui imposait d’enregistrer ou d’imprimer le QR avant de sauvegarder une nouvelle alarme.
- Ajout d’un bouton de duplication sur chaque alarme de la liste.
- Une copie est créée désactivée avec un nouvel identifiant.
- Une alarme utilisant un QR individuel reçoit un nouveau QR individuel lors de la duplication.

## 1.5.0 (versionCode 8)

- Ajout d’un bouton **Imprimer le QR sur A4** sous l’enregistrement dans la galerie.
- Le document d’impression est préparé en **A4 portrait**, avec un QR compact d’environ **35 mm**, placé à environ **10 mm du coin supérieur gauche**.
- La création d’une nouvelle alarme QR est désormais autorisée dès que l’utilisateur a soit :
  - enregistré le QR dans la galerie ;
  - ouvert l’impression A4.
- Le blocage est réactivé si le QR change (par exemple passage de QR commun à QR individuel).
- Internationalisation complète de l’interface utilisateur :
  - système en français → interface française ;
  - toute autre langue → interface anglaise par défaut.
- Localisation des écrans, alertes, notifications persistantes, notification de réveil et scanner QR.
- Conservation de la signature Release permanente et de l’icône PNG actuelle.
- Version : `1.5.0`, `versionCode 8`.

## 1.4.0

- Sélecteur d’heure modernisé.
- Dégradé turquoise → vert.
- Vibration et mode test améliorés.
- Buy me a coffee.
