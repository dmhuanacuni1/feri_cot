# Flujo de trabajo (Git Flow + DevOps)

## Ramas
- `main`: código estable. Solo recibe merges desde `release/*` o `hotfix/*`.
- `develop`: integración continua. Toda feature nace y vuelve aquí.
- `feature/<nombre>`: cambios nuevos. Ejemplo: `feature/flujo-comprador`.
- `release/<version>`: preparación de versión (solo versionado y fixes menores).
- `hotfix/<nombre>`: corrección urgente desde `main`.

## Procedimiento
1. `git checkout develop && git pull`
2. `git checkout -b feature/mi-cambio`
3. Commits frecuentes con prefijo: `feat:`, `fix:`, `chore:`, `docs:`, `refactor:`, `test:`, `ci:`.
4. `./gradlew assembleDebug lintDebug testDebugUnitTest` antes de subir.
5. Push y **Pull Request a `develop`**. El workflow `.github/workflows/android-ci.yml` debe pasar.
6. Merge squash en `develop`. Cuando se alcanza un hito: `release/0.x.0` → PR a `main` + tag.

## Secretos
- Ninguna clave en el código. Usar `local.properties` (ignorado por Git) con plantilla en `local.properties.example`.
- En CI no se inyectan secretos: la compilación usa valores vacíos y la app queda en modo demostración local.
