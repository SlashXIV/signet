# Conventions — Signet

Reprise de `C:\Users\ifrim\dev\atelier\ANDROID.md` (§ 3–4).

- **Commits** : français, Conventional Commits `type(portée): description à l’impératif, sans point final` (`feat`, `fix`, `refactor`, `perf`, `test`, `docs`, `build`, `ci`, `chore`, `release`). Jamais de `Co-Authored-By` ni de mention d’assistant.
- **Version** : variable unique `val signetVersion = "X.Y.Z"` dans `app/build.gradle.kts`, `versionCode = majeure * 10000 + mineure * 100 + correctif`.
- **Langue** : identifiants/code en anglais ; commentaires, docs, commits et interface en français irréprochable (`’`, `« »`, espace insécable avant `: ; ! ? %`).
- **Textes d’interface** : exclusivement dans `strings.xml`, vérifiés par `./gradlew checkHardcodedUiText` (exception justifiée : `// texte-technique : <raison>`).
- **Architecture** : `:core:domain` 100 % JVM pur ; `:core:ui` sur `compose.foundation` sans Material 3 ; `:core:pdf-render` derrière l’interface `PdfEngine`.
- **Énumérations persistées** : toujours par nom (`.name`).
