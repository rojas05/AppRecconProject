# Data reset, backup restore and a legacy-free app core
Objective: «Eliminar todo» and «Restaurar copia» in Ajustes, and the new app no longer depends on `legacy/` (Application, reminder and push notifications), so `legacy/` can be deleted later.
Branch: `feat/data-reset-restore` (stacked on `docs/readme-app-release`, PR #3). Delivery: ask-on-risk. Runner: `./gradlew :app:testDebugUnitTest` (JUnit 4) + emulator `reccon_api36`.

## Specs

- **S1 · Eliminar todo.** User: "implementa eliminar todo". Same flow as legacy `ActivityMainModule.alertDeleteTODO` / `alertCountDown`, in the current design:
  - Warning dialog with the legacy texts: «¡¡MUCHO CUIDADO!!», «¿Estás seguro de eliminar los registros actuales?», «Tu información se eliminará por completo.», confirm «Sí, elimina todo.».
  - Blocked with «¡Aún hay recolectores sin pagar!» while any recollection is unpaid. *Assumption:* unpaid jornales block too (legacy did not check them; deleting would lose money owed).
  - Then a 20 s countdown (legacy `CountDownTimer(20000, 1000)`) with «Detener» to cancel; at 0 the data is deleted.
  - Deletes collectors/workers, recollections, prices **and jornales** (legacy forgot the `WorkEntity` table and left orphan jornales), in one transaction. Theme, app icon and generated report files stay.
  - Afterwards the app goes to the first-run flow (welcome + kilo prices), as the prices are gone.
- **S2 · Restaurar copia (importar).** User: "implementa ... la restauración (importar)".
  - Ajustes › Datos gets «Restaurar copia»: pick a `.db` with the system picker, confirm that the current data will be replaced, then restore.
  - The file is checked first (opens as SQLite, integrity ok, Reccon tables present, schema version not newer than the app's). A bad file changes nothing and shows an error notice.
  - Rows are copied inside one Room transaction (all or nothing); screens refresh by themselves. Rows whose collector or price no longer exists (left by the legacy delete bug) are skipped instead of failing the restore.
  - Backups from the legacy app (schema 1, no jornales table) restore too.
- **S3 · New app independent of `legacy/`.** User: "haz que lo nuevo no dependa de legacy para eliminarlo despues, para las notificaciones de recordatorio etc... crea los nuevos que se alineen a nuestro diseno actual".
  - New `Application` (Hilt) outside `legacy/`; the notification channel keeps its id `FCM_CHANNEL_ID` so users keep their channel settings.
  - New weekly report reminder (Saturday 8:00, opens Informes › Crear informe) and new push service (title, body, optional image and link), styled with the app: brand icon and colour, clear Spanish texts.
  - *Assumption:* the reminder re-arms itself every week and after a reboot (the legacy one fired once per app start).
  - App theme without MaterialComponents (only legacy screens need it). No file outside `legacy/` imports `legacy`.
- **S4 · Créditos de los desarrolladores.** User (L4): "quiero que pongas una nueva interfaz o en so[porte las creditos de lso desarrolladores,, es decir mi nombre y perfil de githud y correo de contacto, que sea todo profesional como lo preesentan en otras app". User (L11): "el correo es juandvidal2004@gmail.com rol desarrollador, Para critsia coloca los datos que sabes pero no lo muerstre ne la interfas dejalo comentado u oculto yo despues le digo que compole sus datos y lo desblloque y llo muestr".
  - Ayuda y soporte › «Desarrollado por»: Juan D. Vidal, Desarrollador, github.com/JuanD-coder, juandvidal2004@gmail.com, with GitHub and email buttons.
  - Cristian (rojas05 / RojasDev, from the repository history) is in the code with `visible = false`: not shown until he confirms his data.
- **S5 · Foto de perfil.** User (L14): "coloca mi foto de perfil de githud". Bundled copy of the public GitHub avatar (offline), initials as fallback.
- **S6 · Limpieza y entrega.** User (L14): "haz limpiezsa de lo que ya no se usa de res y legacy lo puedes elimanr si no queda nada. si todo sale bien, haz PR lo aceptasdd y cierra la rama, eso para todas las ramas". Delete `legacy/` and the resources, models, DAO queries and dependencies only it used; then merge PR #3, #4 and the cleanup PR into `Develop` and delete their branches.

## Tasks

| ID | Specs | Route | Status | Commit |
|----|-------|-------|--------|--------|
| T1 | S1 | inline | done, verified | a8b0291 |
| T2 | S2 | inline | done, verified | a8b0291 + follow-up |
| T3 | S3 | delegated (Writer trigger a: independent of T1/T2, disjoint files, ~300 lines) | done | 8f5a308 |
| T5 | S4 | inline | done | see Log L12 |
| T6 | S5 | inline | done | see L16 |
| T7 | S6 | delegated cleanup (long-session backstop) + inline merges | done | e325983, b6667a2, 81b9099 |
| T4 | S1-S4 | inline: independent verify of T1/T2 (Risk item 1), emulator check, PR | verifier PASS; native review approved and acknowledged (lineage review-a4aa9cfd7a50e30f); PR #4 open | |

## Log

- **L1 (2026-11-28, user, verbatim):** "si, implementa eliminar todo y la restauración (importar), ademass haz que lo nuevo no dependa de legacy para eliminarlo despues, para las notificaciones de recordatorio etc... cras lo nuevos que se aliineas a nuestro diseno actual,"
- L2: Context: legacy parity audit (2026-11-28) found these two missing features and that `recconApp`, `AlarmNotifications` and `CloudMessagingService` block deleting `legacy/`.
- L3: Restore design: rows are copied in a Room transaction instead of swapping the database file under the open singleton, so failure leaves the data untouched and Flows refresh without a restart.
- **L4 (2026-11-28, user, verbatim):** "En un sugante quiero que pongas una nueva interfaz o en so[porte las creditos de lso desarrolladores,, es decir mi nombre y perfil de githud y correo de contacto, que sea todo profesional como lo preesentan en otras app"
- L5: T3 writer: its permission check refused editing `legacy/` (outside the surface the parent gave it). The parent deleted the three replaced legacy classes itself (`recconApp`, `AlarmNotifications`, `CloudMessagingService`); the writer also replaced one unused `recconApp()` call in `legacy/ActivityMainModule.kt` with a comment. Only comments outside `legacy/` still mention the word legacy.
- L6: Build finding: the uncommitted user change AGP 9.2.1 → 9.5.3 (`gradle/libs.versions.toml`) generates **no ViewBinding classes** on a clean build (0 vs 38 with 9.2.1), so legacy screens fail to compile after `clean`. Incremental builds reuse old bindings. Not changed: it is the user's file; goes away with `legacy/`.
- L7: RED/GREEN: `BackupRulesTest` RED (unresolved symbols) then GREEN. `BackupRestoreTest` (instrumented, 6 cases) written after the repository; it caught a real bug (a junk file failed on the first query, not on open) → fixed, 6/6 pass on emulator-5554. Unit suite green.
- L8: Emulator E2E (debug build): Exportar → Eliminar → «Detener» cancels («No se eliminó nada») → full 20 s countdown → Welcome → prices → home empty (0 kg, 0 recolectores, 0 jornales) → Importar the exported copy → «Copia restaurada», home back to 110 kg, 1 recolector, 2 jornales $12.000, prices $500/$1.000 without restart. Reminder alarm scheduled on `.notification.ReportReminderReceiver` for 2026-12-05 08:00. Notification look not seen (receiver not exported, emulator not rooted).
- L9: Native review assessment of 4cb72de..a8b0291: risk high, review_due true (high_risk, escalated item 1). Review runs after the verifier.
- L10: Independent verifier: S1 PASS, S2 PASS, S3 PASS, S4 out of scope; no blockers. Applied two advisories: delete the restore temp file's -wal/-shm/-journal, and its probe as test `aRowThatFailsMidwayRollsTheWholeRestoreBack` (7/7 instrumented pass, unit suite green).
- **L11 (2026-11-28, user, verbatim):** "Si, el correo es juandvidal2004@gmail.com rol desarrollador, Para critsia coloca los datos que sabes pero no lo muerstre ne la interfas dejalo comentado u oculto yo despues le digo que compole sus datos y lo desblloque y llo muestr"
- L12: S4 done: `ui/help/Credits.kt` (DEVELOPERS list, Cristian `visible = false`), section in HelpScreen before the version, GitHub mark vector. `CreditsTest` 3/3. Emulator: card shown; GitHub opens the browser, Correo opens Gmail. A stray `cat` without input had hung one Gradle run and left the test file empty; rewritten and verified.
- **L13 (2026-11-28, user, verbatim):** "dale, sigue y haz el PR"
- **L14 (2026-11-28, user, verbatim):** "continua y cuando termines, coloca mi foto de perfil de githud, haz limpiezsa de lo que ya no se usa de res y legacy lo puedes elimanr si no queda nada. si todo sale bien, haz PR lo aceptasdd y cierra la rama, eso para todas las ramas"
- L15: Native review (risk, resilience, reliability) of docs/readme-app-release..76da58e: approved; acknowledgement burned the authority. Advisories: R3-channel-sdk-guard (NotificationChannel without an API 26 guard; minSdk 23 → crash on Android 6-7) fixed; R3/R4-legacy-theme (legacy activities inherit the non-AppCompat app theme) resolved by deleting legacy in T7; R3-reminder-coverage and R3-vm-coverage (no tests for the reminder receiver and the ViewModel) left as follow-ups.
- L16: S5: `res/drawable-nodpi/dev_juan_vidal.webp` (192 px, from github.com/JuanD-coder.png), `Developer.photo`; emulator shows it; CreditsTest 3/3.
- L17: T7 cleanup: deleted `legacy/` (80 files), 7 manifest `.legacy.*` activities, `res/layout` + `res/menu`, both `values*/themes.xml`, 8 unused `data/local/model` POJOs kept only `totalWeekPdf`/`totalCollection` (still used), 18 unused DAO queries (kept `getCollector`), 53 unused drawables/anim/raw/font/xml files (comfortaa, 3 mp3), 238 unused values entries; `viewBinding`, appcompat, material, constraintlayout, itextg removed from app/build.gradle (catalog untouched). lintDebug UnusedResources = 0.
- L18: Merges: PR #3 merged (8e77434); PR #4 was auto-closed by GitHub when its base branch was deleted, replaced by PR #5, merged (cfbbaee). Local and remote branches of this work deleted. User (verbatim): "tambiem haz un limpieza de docs de lo que no se requiera" → finished plan, finished Cafetal logbook and empty AGENTS.md deleted; rules.md and MODERNIZATION_PLAN.md point to legacy in git history (cfbbaee). docs/producto is excluded locally (.git/info/exclude) and was left alone.
- L19: Cleanup PR #6: native review could not start (lens_context_budget_exceeded: 15k lines, almost all deletions; no authority created). Independent verifier: S6 PASS, no blockers (no dangling references, no schema change, lint 0 errors / 0 unused). Release 2.1 APK (R8) smoke-tested on the emulator: first run, all modules, PDF report, credits with photo; no crash.
