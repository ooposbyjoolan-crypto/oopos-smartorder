# OOPOS Smart Order — application Android

Prise de commande par table, connectée à l'API OOPOS (cloud `https://caisse.oopos.fr` ou serveur local `http://IP`).

## Contenu
| Fichier | Rôle |
|---|---|
| `www/index.html` | L'application (même interface que la version web) |
| `capacitor.config.json` | Réglages Android : appels API natifs (pas de blocage CORS), http autorisé pour le serveur local |
| `.github/workflows/build-apk.yml` | Compilation automatique de l'APK sur GitHub |
| `package.json` | Outils Capacitor 6 |

## Méthode 1 — Compilation automatique sur GitHub (recommandée, rien à installer)
1. Créez un compte gratuit sur https://github.com puis un dépôt **privé** (ex. `oopos-smartorder`).
2. Dans le dépôt : **Add file → Upload files**, glissez **tout le contenu** de ce dossier
   (y compris le dossier `.github`), puis **Commit changes**.
   > Astuce : si le dossier `.github` ne se glisse pas, créez le fichier à la main :
   > **Add file → Create new file**, nom `.github/workflows/build-apk.yml`, collez son contenu.
3. Onglet **Actions** : la compilation démarre (5 à 8 minutes). Coche verte = terminé.
4. Cliquez sur l'exécution → en bas **Artifacts** → **oopos-smartorder-apk** : vous obtenez un zip contenant
   `OOPOS-SmartOrder.apk`.
5. Pour une nouvelle version : remplacez `www/index.html` dans le dépôt → l'APK est recompilé automatiquement.

## Méthode 2 — Android Studio (sur votre PC)
Prérequis : Node.js 20, Android Studio (avec JDK 17).
```
npm install
npx cap add android
npx cap sync android
npx cap open android
```
Dans `android/app/src/main/AndroidManifest.xml`, ajoutez `android:usesCleartextTraffic="true"` dans la balise
`<application …>` (serveur local en http), puis **Build → Build APK(s)**.

## Installer sur la tablette
1. Copiez `OOPOS-SmartOrder.apk` sur la tablette (câble USB, Drive, WhatsApp…).
2. Ouvrez-le ; Android demande d'autoriser l'**installation d'applications inconnues** pour cette source : acceptez.
3. Lancez **OOPOS Smart Order** → paramétrage (serveur, enseigne, clé API, magasin, client 38, tables, serveurs).
4. Configurez une tablette, puis ⚙ → **Exporter le paramétrage** et importez-le sur les autres (clé API à ressaisir).

## Mettre à jour
Installez simplement le nouvel APK par-dessus : le paramétrage, les photos et les commandes en attente sont conservés.

## Droits de la clé API
`api_catalogue`, `api_import_tickets`, `api_export_tickets` (anti-doublon), `api_import_clients`
(+ `api_envoyer_message` si l'option « Message à la caisse » est activée).
