# Créer la clé de signature de TouristPlus

Les releases publiées par la CI sont signées avec une clé de publication. Android n'accepte
une mise à jour que si elle est signée avec **la même clé** que l'application installée.
Sans cette clé, chaque release aurait une signature différente, et la mise à jour depuis
l'application échouerait.

On suit la même organisation que pour ChessPlus et PatrimoinePlus :

| Élément | Valeur |
| --- | --- |
| Fichier de la clé | `C:\sources\Sandbox\key\touristplus.jks` (hors du dépôt) |
| Alias | `touristplus` |
| Mot de passe | un seul, pour le fichier et pour la clé |
| Secrets GitHub | `KEYSTORE_BASE64`, `KEY_ALIAS`, `KEY_PASSWORD` |
| Construction locale | `~/.gradle/gradle.properties` (`touristplus.keystore`, `touristplus.keyAlias`, `touristplus.keyPassword`) |

> **À faire une seule fois.** Ne recréez jamais la clé une fois des releases publiées : une
> nouvelle clé oblige à désinstaller l'application, ce qui efface les voyages.

## 1. Choisir le mot de passe

Choisissez un mot de passe d'au moins 6 caractères, idéalement long et aléatoire. Rangez-le
tout de suite dans votre gestionnaire de mots de passe (KeePlus), avec une entrée
« TouristPlus — clé de signature ».

Évitez dans le mot de passe les caractères `\`, `#`, `!`, `=` et `:`. Ils posent problème dans
`gradle.properties` et dans le terminal.

## 2. Créer la clé

Dans Git Bash :

```bash
cd /c/sources/Sandbox/key
keytool -genkeypair -v \
  -keystore touristplus.jks \
  -alias touristplus \
  -keyalg RSA -keysize 4096 \
  -validity 10000 \
  -dname "CN=TouristPlus, O=Maubin76, C=FR"
```

- `keytool` vient du JDK (`C:\Java\current\bin`). Celui d'Android Studio
  (`C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe`) convient aussi.
- `keytool` demande le mot de passe du fichier deux fois. Il ne demande pas celui de la clé :
  avec le format PKCS12, par défaut, c'est le même.
- `-validity 10000` donne environ 27 ans de validité.

Vérification :

```bash
keytool -list -v -keystore touristplus.jks -alias touristplus
```

La sortie doit indiquer `Alias name: touristplus` et `Keystore type: PKCS12`. Notez
l'empreinte **SHA-256** : elle sert à vérifier les APK publiés (étape 6).

## 3. Sauvegarder la clé

Perdre le fichier ou le mot de passe, c'est ne plus pouvoir publier de mise à jour
installable. Il faudrait alors une nouvelle clé, et donc désinstaller l'application et perdre
les voyages.

- Copiez `touristplus.jks` à côté du mot de passe, en pièce jointe de l'entrée KeePlus. Gardez
  aussi une seconde copie hors de ce PC (clé USB, cloud chiffré).
- Ne la mettez **jamais** dans le dépôt : `*.jks` est exclu par `.gitignore`.

## 4. Ajouter les secrets sur GitHub

1. Encodez la clé en base64, sur une seule ligne, directement dans le presse-papiers.

   Dans PowerShell (depuis `C:\sources\Sandbox\key`) :

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path .\touristplus.jks))) | Set-Clipboard
   ```

   Ou dans Git Bash :

   ```bash
   base64 -w0 /c/sources/Sandbox/key/touristplus.jks | clip
   ```

2. Sur <https://github.com/Maubin76/TouristPlus>, ouvrez **Settings › Secrets and variables ›
   Actions › New repository secret** et créez les trois secrets :

   | Nom | Valeur |
   | --- | --- |
   | `KEYSTORE_BASE64` | le contenu du presse-papiers (Ctrl+V) |
   | `KEY_ALIAS` | `touristplus` |
   | `KEY_PASSWORD` | le mot de passe de l'étape 1 |

3. Videz le presse-papiers en copiant n'importe quel autre texte.

GitHub ne réaffiche jamais un secret. Pour le changer, il faut le remplacer.

## 5. Configurer la construction locale

Ajoutez à la fin de `C:\Users\mau\.gradle\gradle.properties` (ce fichier n'est dans aucun
dépôt), comme pour ChessPlus et PatrimoinePlus :

```properties
touristplus.keystore=C:/sources/Sandbox/key/touristplus.jks
touristplus.keyAlias=touristplus
touristplus.keyPassword=<le mot de passe>
```

Utilisez des barres obliques `/` dans le chemin. `./gradlew :app:assembleRelease` et
`./gradlew :app:installRelease` signent alors avec la même clé que la CI. Sans ces lignes, la
release locale reste signée avec la clé de debug.

## 6. Première release et passage du téléphone à la nouvelle clé

1. Poussez sur `main` : la CI publie la release `v1.0.0` avec l'APK signé. Dans le journal du
   job « APK release », vérifiez l'**absence** de l'avertissement « Secrets … absents ».
2. Facultatif : contrôlez la signature de l'APK téléchargé. `apksigner` se trouve dans le SDK
   Android (`build-tools/<version>/`) :

   ```bash
   apksigner verify --print-certs TouristPlus-1.0.0.apk
   ```

   L'empreinte SHA-256 affichée doit être celle de l'étape 2.
3. Sur le téléphone, l'application déjà installée est signée avec la clé de debug. Android
   refusera de la remplacer par la release : il faut **la désinstaller une fois**, ce qui
   efface ses voyages et ses pièces jointes. Installez ensuite l'APK de la release `v1.0.0`.
4. À partir de là, chaque nouvelle release est proposée au lancement de l'application et
   s'installe directement depuis elle.
