# NoChoice Alarm — plan de test

## Build / mise à jour
- GitHub Actions construit `app-release.apk` avec la clé Release permanente.
- Comparer la version et le code de version avec `app/build.gradle.kts`.
- Installer par-dessus la précédente Release signée et vérifier que les alarmes existantes sont conservées.

## QR — galerie / impression
1. Créer une nouvelle alarme avec QR Code activé.
2. Sans enregistrer ni imprimer le QR, appuyer sur **Enregistrer** : l’alarme doit être sauvegardée sans dialogue bloquant.
3. Vérifier que **Enregistrer le QR dans la galerie** fonctionne toujours.
4. Vérifier que **Imprimer le QR sur A4** ouvre toujours le dialogue d’impression Android.
5. Vérifier l’aperçu : A4 portrait, une seule page, QR en haut à gauche, environ 35 mm, marge environ 10 mm.
6. Scanner le QR imprimé / PDF à distance raisonnable pour confirmer sa lisibilité.
7. Changer **QR commun / QR individuel** puis enregistrer directement : aucun blocage ne doit apparaître.

## Duplication d’alarme
1. Dupliquer une alarme active depuis la liste.
2. Vérifier qu’une nouvelle alarme apparaît avec les mêmes réglages mais désactivée.
3. Vérifier que l’originale reste inchangée.
4. Pour une alarme avec QR individuel, vérifier que la copie possède un QR différent.
5. Modifier puis activer la copie et vérifier qu’elle peut être planifiée normalement.

## Langues
### Français
- Régler Android en français, relancer l’app.
- Vérifier la liste, l’éditeur, les dialogues, le scanner, l’écran de sonnerie et les notifications.

### Anglais
- Régler Android en anglais, relancer l’app.
- Vérifier les mêmes écrans en anglais.

### Langue non supportée
- Régler Android en allemand, espagnol ou italien.
- Vérifier que les textes appartenant à NoChoice Alarm s’affichent en anglais.
- Les écrans appartenant au système Android (permissions, impression) peuvent rester dans la langue du système.

## Réveil
- QR seul.
- Math seul.
- QR + Math.
- Snooze / rappel.
- Vibration ON/OFF.
- Test manuel de l’alarme.
- Volume progressif.

## Écran verrouillé
1. Verrouiller le téléphone avec PIN/mot de passe/biométrie actif.
2. Déclencher une alarme QR uniquement : l’écran de réveil doit apparaître sans déverrouillage.
3. Appuyer sur **Scanner le QR code** : la caméra doit s’ouvrir au-dessus de l’écran verrouillé, sans demander le PIN.
4. Scanner le QR valide : l’alarme doit s’arrêter et le téléphone doit rester verrouillé.
5. Refaire avec une alarme Math uniquement : saisir la bonne réponse sans déverrouiller ; l’alarme doit s’arrêter et le téléphone doit rester verrouillé.
6. Refaire avec QR + Math : scanner le QR, résoudre le calcul, puis vérifier que l’alarme s’arrête en restant verrouillé.
7. Vérifier également sur écran éteint : l’alarme doit allumer l’écran et afficher l’interface de réveil.


## Réactivation après modification
1. Désactiver une alarme depuis la liste.
2. Ouvrir cette alarme dans l’éditeur.
3. Modifier un réglage, puis appuyer sur **Enregistrer**.
4. Vérifier que l’alarme apparaît à nouveau comme active dans la liste.
5. Désactiver ensuite l’alarme directement depuis la liste et vérifier qu’elle reste désactivée tant qu’elle n’est pas enregistrée à nouveau depuis l’éditeur.

## Sélecteur d’heure modal
1. Ouvrir une nouvelle alarme ou modifier une alarme existante.
2. Vérifier que le cadran n’est plus affiché en permanence dans la page.
3. Toucher les **heures** : une fenêtre centrée doit s’ouvrir directement sur le cadran des heures.
4. Faire tourner le curseur : la page d’édition derrière la fenêtre ne doit pas défiler.
5. Sélectionner une heure puis des minutes, appuyer sur **Annuler** et vérifier que l’heure précédente est conservée.
6. Recommencer, appuyer sur **OK** et vérifier que la nouvelle heure apparaît dans l’éditeur puis est enregistrée correctement.
7. Toucher directement les **minutes** dans l’éditeur et vérifier que la fenêtre s’ouvre sur le cadran des minutes.

## Flash du scanner QR
1. Déclencher une alarme utilisant le QR et ouvrir le scanner.
2. Sur un téléphone équipé d’une torche, vérifier que le bouton **Flash** apparaît.
3. Appuyer sur **Flash** et vérifier que la torche s’allume et que le bouton indique l’état activé.
4. Scanner un QR dans une pièce sombre et vérifier que la validation fonctionne.
5. Désactiver le flash et vérifier que la torche s’éteint.
6. Quitter le scanner avec le flash activé et vérifier que la torche est éteinte à la fermeture.
7. Vérifier le même fonctionnement lorsque le téléphone est verrouillé.


## Rappels et présentation

1. Programmer une alarme ponctuelle avec QR Code et Maths, rappel à 2 min et mêmes défis. Terminer les deux défis. Vérifier le décompte et l’heure prévue même si le réveil ponctuel apparaît désactivé.
2. Verrouiller le téléphone. Au rappel, choisir « Rappeler dans 2 min » deux fois de suite. Au troisième rappel, terminer les deux défis. Vérifier qu’aucune autre sonnerie ne suit.
3. Refaire avec « Glissement simple ». Les défis restent obligatoires au réveil initial. Le glissement termine la série au rappel.
4. Sur une alarme hebdomadaire, annuler le rappel depuis la notification. Vérifier la disparition du décompte et le maintien de la prochaine occurrence hebdomadaire. Refaire depuis la fiche de l’alarme.
5. Programmer deux rappels distincts. En annuler un et vérifier que le second sonne. Redémarrer avant son échéance pour tester la restauration.
6. Vérifier que le mode test et les alarmes sans rappel ne programment aucun rappel.
7. Essayer chaque motif de vibration avec le bouton de test. Désactiver la vibration et vérifier que sa mention disparaît de la fiche.
8. Vérifier sur petit écran, en français et en anglais, les trois défis cumulés, un nom de son long et les contrastes. Vérifier le thème système sur installation neuve et la conservation du choix après mise à jour.

## Mémoire, statistiques et récompenses

1. Vérifier les alarmes sans nom, y compris un nom composé d’espaces. Vérifier que la sonnerie est masquée et que l’icône de vibration apparaît uniquement si le vibreur est actif.
2. Attendre dix secondes avant de toucher le bouton de départ Mémoire. Aucune case ne doit s’allumer. Passer en arrière-plan puis revenir et vérifier que le départ attend une nouvelle pression.
3. Rater quatre séquences. Vérifier que la relecture volontaire ne compte pas comme une erreur. À la cinquième erreur, choisir entre revoir et abandonner. Vérifier que le défi suivant reste obligatoire et qu’aucun point ne récompense un abandon.
4. Tester les deux écrans avec grande police et en thème clair et sombre. Vérifier les sept dates, la marque du jour et les paliers affichés dans les récompenses.
5. Vérifier que sept appuis sur la version ne débloquent aucune palette et que les points acquis restent disponibles.
6. Faire défiler une longue liste dans les deux sens. Vérifier la séparation entre l’en-tête et la liste, en thèmes clair et sombre.

## Démarrage et vérification du réveil

1. Ouvrir l’application avec puis sans les autorisations. Vérifier que seule la bannière signale les accès manquants et que son appui ouvre les réglages nécessaires.
2. Créer une alarme sans défi. Vérifier que le glissement suffit à l’arrêter.
3. Choisir la vérification des rappels uniquement. Programmer un rappel à une minute. L’alarme principale doit sonner sans préavis. Après son arrêt, attendre 30 secondes et annuler le rappel depuis la notification.
4. Activer aussi la vérification de l’alarme principale. Écran éteint, vérifier l’apparition du décompte 30 secondes avant l’heure prévue. Sans intervention, vérifier la sonnerie à l’heure exacte.
