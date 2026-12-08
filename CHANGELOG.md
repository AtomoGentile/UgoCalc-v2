# Changelog

Tutte le modifiche rilevanti di **UgoCalc** a partire dal nuovo ciclo **1.0 Beta** sono documentate in questo file.

## [1.0.0-beta.2] - 2026-12-08

### Added & Changed
- **Curva glicemica visibile per tutti e ricalibrata**: abilitata di default su Risultato, Dettaglio Cronologia e Timeline giornaliera per tutti i profili (incluso Diabete).
- **Modello insulinico avanzato per Diabete (0–6h)**:
  - Farmacodinamica esponenziale Loop/OpenAPS per insulina **Ultra-rapida** (Fiasp/Lyumjev), **Rapida** (NovoRapid/Humalog/Apidra) e **Regolare**.
  - Calcolo automatico del bolo da **rapporto CHO/insulina (ICR)** e **fattore di sensibilità (ISF)** con supporto a correzione pre-pasto, copertura **grassi/proteine (FPU)** e **bolo diviso/esteso (+2h)** per pasti ricchi come la pizza.
  - Controllo inline sul singolo pasto per modificare o inserire manualmente le unità di insulina (anche `0 U` senza bolo) e rilevazione del **rischio ipoglicemia (< 70 mg/dL)**.
- **Calibrazione fisiologica per profili non diabetici (`Standard` e `Sensibilità moderata`)**: risposta pancreatica endogena saturabile e coda FPU calibrata per picchi realistici su tutti i pasti.

## [1.0.0-beta.1] - 2026-11-29

### Added & Changed
- **Nuovo ciclo di rilascio `1.0.0-beta.1` (`versionCode = 1`)**: numerazione ripartita da zero sul canale beta verso la `1.0.0`, con parser SemVer 2.0 completo (`AppVersion`) per aggiornamenti in-app tra versioni `beta`, `rc` e stabili su GitHub Releases.
- **Firma APK unificata e persistente**: configurato certificato di firma unico tra CI (GitHub Actions Secrets) e build locali (`keystore.properties`), pubblicando direttamente APK Release firmati e ottimizzati con R8 così ogni aggiornamento futuro si installa sopra il precedente senza conflitti di firma.
- **Pulizia profonda del repository e dell'APK**:
  - Rimossi oltre 3.000 file residui (`lambda/node_modules`, vecchio stack AWS CloudFormation/Lambda, cartelle orfane e log obsoleti).
  - Rimossi file, schermate, service, risorse XML e dipendenze non utilizzate (incluso il permesso speciale `SYSTEM_ALERT_WINDOW`), unificando il controllo aggiornamenti in `AppUpdateRepository`.
