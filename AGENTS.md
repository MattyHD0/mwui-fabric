# Instrucciones para agentes

## Commit + push = release en Maven local

Cada vez que se haga commit y push de cambios, también hay que publicar un release en Maven local con la versión actualizada:

1. Subir `mod_version` en `gradle.properties` antes del commit (semver: parche para fixes, minor para funcionalidad nueva, major para cambios incompatibles; mientras sea `0.x`, los cambios incompatibles suben el minor).
2. Incluir ese cambio de versión en el mismo commit.
3. Hacer commit y push.
4. Ejecutar `./gradlew publishToMavenLocal` y comprobar que aparece `dev.mwtty.mwui:mwui:<versión>` en `~/.m2/repository/dev/mwtty/mwui/mwui/`.

No reutilizar una versión ya publicada en Maven local para código distinto.
