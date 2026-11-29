# Changelog

Tutte le modifiche rilevanti di **UgoCalc** a partire dal nuovo ciclo **1.0 Beta** sono documentate in questo file.

## [1.0.0-beta.1] - 2026-11-29

### Added & Changed
- **Nuovo ciclo di rilascio `1.0.0-beta.1` (`versionCode = 1`)**: numerazione ripartita da zero sul canale beta verso la `1.0.0`, con parser SemVer 2.0 completo (`AppVersion`) per aggiornamenti in-app tra versioni `beta`, `rc` e stabili su GitHub Releases.
- **Firma APK unificata e persistente**: configurato certificato di firma unico tra CI (GitHub Actions Secrets) e build locali (`keystore.properties`), pubblicando direttamente APK Release firmati e ottimizzati con R8 così ogni aggiornamento futuro si installa sopra il precedente senza conflitti di firma.
- **Pulizia profonda del repository e dell'APK**:
  - Rimossi oltre 3.000 file residui (`lambda/node_modules`, vecchio stack AWS CloudFormation/Lambda, cartelle orfane e log obsoleti).
  - Rimossi file, schermate, service, risorse XML e dipendenze non utilizzate (incluso il permesso speciale `SYSTEM_ALERT_WINDOW`), unificando il controllo aggiornamenti in `AppUpdateRepository`.
