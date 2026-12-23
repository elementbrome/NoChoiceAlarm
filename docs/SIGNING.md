# NoChoiceAlarm — Signature Release permanente

Pour mettre à jour une application déjà distribuée, réutiliser sa clé de signature. Les étapes suivantes concernent uniquement une première distribution indépendante. Conserver deux sauvegardes sécurisées hors du dépôt. Le fichier Base64 contient la clé privée et doit rester confidentiel.

## 1. Créer la clé sur ton PC Windows

Ouvre PowerShell dans un dossier sûr (pas dans le dépôt GitHub) et exécute :

```powershell
keytool -genkeypair -v -keystore nochoicealarm-release.jks -storetype JKS -keyalg RSA -keysize 4096 -validity 10000 -alias nochoicealarm -dname "CN=NoChoiceAlarm, OU=Mobile, O=ElementBrome, C=CH"
```

Choisis un mot de passe fort. Quand keytool demande le mot de passe de la clé, tu peux appuyer sur Entrée pour utiliser le même mot de passe.

Garde précieusement :
- `nochoicealarm-release.jks`
- le mot de passe du keystore
- l'alias `nochoicealarm`
- le mot de passe de la clé

Ne mets JAMAIS le fichier `.jks` directement dans GitHub.

## 2. Transformer le keystore en Base64

Dans le même dossier PowerShell :

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("$PWD\nochoicealarm-release.jks")) | Set-Content -NoNewline keystore-base64.txt
```

Ouvre `keystore-base64.txt` et copie tout son contenu.

## 3. Ajouter les 4 secrets GitHub

Dans le dépôt GitHub :

Settings > Secrets and variables > Actions > New repository secret

Crée exactement :

1. `NOCHOICE_KEYSTORE_BASE64`
   - valeur : contenu complet de `keystore-base64.txt`

2. `NOCHOICE_KEYSTORE_PASSWORD`
   - valeur : mot de passe du keystore

3. `NOCHOICE_KEY_ALIAS`
   - valeur : `nochoicealarm`

4. `NOCHOICE_KEY_PASSWORD`
   - valeur : mot de passe de la clé
   - si tu as utilisé le même mot de passe, mets le même que le keystore

## Vérifier la publication

Dans [le workflow de compilation](../.github/workflows/build-apk.yml), vérifier la signature de l’APK et la réussite des tests. Pour une mise à jour, conserver le même identifiant d’application et augmenter le code de version. Tester l’installation par-dessus la version précédente et vérifier les alarmes enregistrées.
