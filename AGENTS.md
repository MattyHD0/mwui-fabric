# Instrucciones para agentes

## Commit y push

Un commit y push normal no publica nada ni obliga a subir `mod_version`.

## Release público (JitPack)

Solo cuando el usuario lo pida:

1. Subir `mod_version` en `gradle.properties` (semver: parche para fixes, minor para funcionalidad nueva, major para cambios incompatibles) y hacer commit y push a `main`.
2. Crear en GitHub un release cuyo tag sea exactamente `mod_version` (`1.0.0`, sin `v`).

JitPack compila ese tag y el workflow `readme-version.yml` actualiza la versión de la dependencia en el README; no hace falta cambiarla a mano.

No reutilizar una versión ya publicada para código distinto.

Maven local (`./gradlew publishToMavenLocal`) es solo para probar en otro mod cambios sin publicar.
