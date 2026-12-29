# Project status

## Workout engine upgrade · 27 December 2026

- Keep all three programs in preview. Beginner and Intermediate await complete day and session-block prescriptions. Advanced awaits exact exercises, sets, reps and rest. Only the supplied weekday layouts and known targets are shown. Three-, five- and six-gym-day schedules still need separate approval. Existing rests appear where available. The four newly prescribed lifts still need an approved rest period.
- Keep the 23 existing exercises and add 12 guides. Reuse the existing muscle atlas. New exercises use a generic mark until their individual thumbnails and demonstrations are approved. The guides use standard exercise variants and still await professional review. Technique references were checked on 27 December 2026. See [ACE exercise library](https://www.acefitness.org/resources/everyone/exercise-library/), [NSCA training manual](https://www.nsca.com/contentassets/de9aebfe7a7340b69217b99bb13862a7/basics_of_strength_and_conditioning_manual.pdf), and [Mayo Clinic strength-training guide](https://cancereducation.mayoclinic.org/wp-content/uploads/2019/10/mc2972.pdf).
- The session estimate accounts for working sets, rest and transitions. There is no 60-minute promise on incomplete or recovery days. Workout swaps move complete prescriptions and preserve dated records. The swap and progression controls require an active approved program. Automated fixtures cover those rules. No provider calls or changes to stored profile fields.

- Automated debug checks: all 30 passed, including exact plan targets, activation restrictions, three- through six-day availability, time estimates, equipment, swaps, history, lower performance, skipped sets, progression, journal migration, and Light and Dark screen simulations.
- Physical Android: installed Fitness 0.2 over the existing main app and matched the profile and workout file states before and after launch. Checked all four tabs, Weekly Plan activation, Workout history entry, the two new Barbells results, and the missing-image placeholder. Used the existing app and kept the owner's profile and workout answers.
- Signed release: Fitness 0.2 (2), release/Fitness-0.2-release.apk. All 30 release tests and release lint passed. Verified app ID, APK alignment and the original release certificate with v2 and v3 signatures. SHA-256 `f884ab7cbc529c2535413586492f228112ae8501f9cf18267623961bbcee96c0`. The phone ran the debug variant.

## Foundation completed

- Inspected the initially empty HIT THE GYM folder. Created a local Git repository, ignore rules, four project documents and empty android/ and backend/ directories.
- Confirmed Sideby was formerly Close. Extracted its Android design system read-only in DESIGN.md. The dark palette is a proposal.
- Created and verified the public GitHub target in AGENTS.md. The fitness repository has independent history.
- Completed owner-approved hosted retirement in SARVAM HACK. Sideby source and GitHub were untouched. The free project had no managed backup. A private encrypted logical backup of affected resources passed isolated restoration in PGlite with simulated platform services. A fresh preflight export matched. This was not a full hosted platform restore.
- Verified removal of the prior application schema, tables, routines, Realtime membership, account and dependent sessions. Preserved managed schemas, project settings, API keys and migration history.
- Deployed `20261226132416_fitness_access_baseline` for per-user language preferences. Local PGlite and hosted SQL with simulated identities passed owner insert/read/update, anonymous read/write denial, cross-account isolation, blocked owner reassignment and blocked client deletion. Hosted test transaction rolled back. Confirmed zero users, sessions, refresh tokens and preference rows. Security and performance advisors returned no findings.
- Open verification covers real client sign-in, JWTs and old public-key access. Existing clients may still contact Auth. API key rotation was excluded from retirement. No Android build, Sarvam call or device test yet.

## Phase 1 · Android

- Owner delegated Android stack selection and specified the onboarding sequence. Implemented in Kotlin and Compose. Fitness is a temporary launcher label. Only the four setup steps and temporary Home are approved. Final navigation and branding remain open.
- One private, versioned Preferences DataStore file under noBackupFilesDir holds the current local profile, progress, completion and theme. No network integration or runtime permission requests. Room and cloud sync are deferred. Local-only data cannot be recovered after device loss.
- Development diagnosis: two Gradle invocations overlapped for 26 seconds. Idle Gradle and Kotlin processes held roughly 1.3 GB combined. No CPU sample at the reported peak. Stopped the idle processes. Limited the project to two workers, two JVM processors, one test fork and in-process Kotlin with incremental compilation, caching and a two-minute Gradle idle timeout. Use incremental ADB updates when Live Edit is unavailable. A locked APK during an overlapping install caused one packaging failure. Keep test transfers separate from build output.

- Automated checks: the limited final build succeeded with 31 of 46 tasks up to date. Three profile tests and one simulated Compose test passed. The latter used Robolectric at 360 × 740 dp. Earlier lint had no errors, with dependency notices and a backup configuration warning. Backup is disabled and profile storage is excluded. No emulator, provider or hosted database used. Verified Java build processes exited after development.
- Physical Android 15 phone: observed four steps, both palettes, measurement confirmation and unit conversion, multiple goals and locations, experience and frequency selection, optional Other fields, keyboard open and dismissal, Back, individual skips, restored unfinished setup, direct Home and Home after restart. No visible overflow or crashes in observed flows. Initial streamed install stalled. Direct APK transfer worked. USB preview reconnected and was left open. Separate Fitness QA holds synthetic answers, Fitness opens at Welcome.
- Not verified on phone: Welcome skip-all (profile test only), a timed 30-second run, large text, TalkBack, Telugu entry, storage failures or exhaustive screen sizes. Owner approved both palettes. The resource limits were verified through successful builds, not a measured peak CPU reduction.

## Architecture beyond Phase 1 · proposal

Use **native Kotlin and Jetpack Compose** for the Android-only client. This keeps UI, audio, lifecycle and accessibility in one platform stack. Start with one app module organized by feature. Share theme, domain rules and data access. Use screen state holders to separate UI from plan edits.

Use **Room** for local profiles, scheduled sessions, exercises and workout logs. Store theme and small settings in **DataStore**. Keep durable session IDs and separate completed performance from mutable plans. Save a snapshot of performed exercises so editing a future template cannot rewrite history. Local-first supports offline workouts and manual logging. Without sync, device loss can mean lost history. Decide backup and sensitive-data handling before collecting real profiles.

Use **Supabase Postgres and Auth** in the approved project, with TypeScript Edge Functions proposed for Sarvam calls. Keep keys server-side, validate requests, limit usage and exclude raw voice and health details from routine logs. Decide registration and offline sync behavior before client integration. Separate private preferences, upcoming sessions and completed logs. Use owner-bound foreign keys, server-checked revisions and per-user request IDs. Ensure old clients and sessions cannot access fitness records.

**Suggested action flow** — Voice goes through Saaras, typed input enters directly. Sarvam 105B returns a constrained intent such as move session or shorten workout. The app resolves dates and exercises from saved availability and a reviewed exercise library. Reject unknown actions, invalid parameters and unsafe substitutions. Show a preview. On confirmation recheck the plan revision and save the change and request ID in one transaction. Read back the result before acknowledging it. Bulbul can speak the verified response. If speech or network fails, keep manual editing and logging available. Verify official documentation before implementing any provider call.

## Roadmap and checkpoints

0. **Infrastructure** — Database baseline deployed. Review client keys and sign-in settings before connecting Android.
1. **Design and setup** — Confirm stack, establish both themes and build skippable onboarding. Verify restart, editing and skipped fields.
2. **First complete workout** — Build Today, a beginner plan, guided exercises, rest, manual logging and history. Verify offline completion and recovery after interruption.
3. **Plan changes** — Build scheduling, adaptation and rest rules. Test the holiday scenario in PRODUCT.md, cancellation, duplicate requests, stale plans, pain constraints and history preservation.
4. **Assistant** — Verify Sarvam contracts, connect text actions first, then Telugu and mixed speech, responses and exercise replay. Test denied permissions, provider errors and real phone audio separately.
5. **Food and release checks** — Add practical food guidance and performance comparison. Test allergy handling, both themes, accessibility and end-to-end flows on a physical phone.

## Decisions

- **Next** — Review Home on the physical phone.
- **Approved navigation** — Today, Category and Timer. The three-line icon opens Menu directly.
- **Later** — Confirm Edge Functions and brand before implementation of those decisions.

## Onboarding refinement

- Owner approved both themes. About You now requires all three confirmed measurements for Continue. Show missing fields after an incomplete attempt. Skip remains available and discards only that step. Goals and Routine now use smaller wrapping choices with 48 dp touch targets.
- All five automated tests passed, including all eight measurement combinations and a simulated four-step UI flow with Skip, Back, incomplete and complete submissions and compact choices.
- The updated build installed and launched on the physical phone. Verified that Continue with partial measurements stayed on About You and showed the missing-fields message. Left existing answers intact. The owner approved the compact choices. No provider calls.

## Goals and Routine validation

- Continue requires a goal and experience. Get Started on Routine requires a location and weekly preference. Not sure and Other are valid without typing. Skip still clears just the current step. Incomplete attempts show a live list of missing answers.
- Five profile tests and one simulated Android flow passed. Covered all four answer combinations on each step, skipping, restoring earlier choices, optional Other text and completing with Not sure. No provider calls.
- Physical phone update and launch succeeded. Existing completed setup reopened Home. Preserved the profile, so the new prompts were verified in simulation only. Next check them on a fresh onboarding session.

## Home and appearance · 26 December 2026

- Replaced temporary Home with Today, Category and Timer. Tabs keep saveable state. Today uses the local date with date, clock, time zone and resume listeners. Category and Timer have headings only. Search and Notifications are disabled placeholders.
- Light is the default. Menu → Settings → Appearance is the only theme control. Existing preferences and answers use the same local store. Removed setup theme buttons. No new dependencies or provider calls.
- Physical CPH2527, Android 15. Updated Fitness in place. Observed saved Dark, Saturday 26 December matching device time, header icons, default Today, all tabs, Settings, Back to Timer, immediate Light and Dark changes and cold starts in each. No visible overflow or crashes in these checks. Restored Dark and left Today open with the existing USB preview running.
- Separate Fitness First Launch debug copy opened Welcome in Light under system Dark. It was already on Home when the next check ran. Remaining setup steps checked in simulation only this round. Kept both test installations and existing data. No live midnight rollover, time zone change, large text, preview reconnect or TalkBack test this round.
- Incremental debug build and all six automated tests passed. Five profile tests and one simulated four-step Compose flow covered setup controls, validation, tab selection, inactive actions, Settings and theme changes. Next review the live Home layout.

## Fitness Profile · 26 December 2026

- Added Menu → Settings → Fitness Profile and a dismissible Today reminder. Shared the existing Profile, onboarding controls, validation rules and private DataStore. Edits save automatically, including partial answers. Dismissal persists independently of completion.
- Incremental debug builds passed. Six model tests and one simulated Compose flow passed, including reading completed onboarding answers in Settings, clearing and restoring height, and checking every missing field, explicit Not sure, Other and dismissal.
- Physical CPH2527, isolated Fitness Profile Test installation with synthetic answers. Skipped About, Goals and Routine individually. Opened the reminder and saw seven Not set fields. Added all answers through Settings. Verified automatic card removal, restart, changes to age, experience and weekly days, and restored selections after another restart. Clearing days brought the reminder back. Dismissing it kept it hidden after a cold start. Checked both palettes. No visible overflow or crashes in observed flows.
- Updated main Fitness in place and verified Settings in Dark. Left preview open. Test copy remains installed. No real profile edits, provider calls or cloud changes. Storage failure, large text and accessibility testing remain open. Next review the profile on the main installation.

## Phone testing policy

Removed the three separate test apps from the owner's phone and verified the main profile was unchanged. Future phone updates must use the main Fitness app in place and preserve all saved data. See AGENTS.md.

## Direct Menu and compact date

- Removed the Settings dropdown. The three-line button opens Menu with Fitness Profile and Appearance directly. Today displays a short underlined day number and abbreviated month in the header. The existing date refresh behavior remains.
- All seven automated tests passed, including direct Menu access and returning to the active tab. Verified the main APK ID, updated in place and confirmed identical saved profile contents. On CPH2527 in Dark, observed 26 Dec matching the device, one tap to Menu and Back to Today. Installation was slow but succeeded. Light layout and midnight rollover were not rechecked on the phone. Next review the date styling.

## Calendar and Appearance

- The Today date opens a read-only month sheet with local week order, a circle on today and previous/next arrows. Menu now has matching Fitness Profile and Appearance rows. Light and Dark appear only inside Appearance.
- Incremental build and all seven tests passed. The simulated flow checks separate Appearance controls, Back to Menu and Timer, opening the date and browsing both directions.
- Updated only main Fitness on CPH2527. Checked the APK ID and identical profile contents across installation. Observed December 26 highlighted, navigation into January 2027, outside dismissal and reopening in December. Tested both themes through Menu → Appearance and returned to Dark. Left the calendar open for review. No external calendar access. Large text, other locales and midnight rollover remain untested.

## Calendar date selection

- Tapping a date closes the sheet and updates Home. The selected date stays across tabs and Menu. The Today shortcut restores local date tracking. A fresh launch starts on today.
- Incremental build and automated suite passed, including selection across months, tab switching, reopening and reset. Updated only main Fitness and verified identical saved profile contents.
- Physical CPH2527 in Dark: selected 17 Dec, reopened to see 17 filled and 26 outlined, selected 14 Jan, then restored 26 Dec with Today. Left Home on today. Light, large text and live midnight rollover were not rechecked this round. Next review the shortcut.

## Offline personal trainer · 26 December 2026

- Read the supplied knowledge base v1. Checked the linked guidance and research using indexed excerpts, abstracts and publisher pages where direct NCBI requests encountered a browser challenge. See [evidence notes](android/EVIDENCE.md). The app uses 23 original English exercise entries, movement icons and shared descriptions. No demonstration media or professional review is claimed. Romanian deadlifts are educational only. The planner never assumes coached hinge technique.
- Reused Compose, the existing profile and three tabs. The app owns two private Preferences DataStore files. The profile path and keys are unchanged. The versioned workout journal stores screening preferences, dated plans, changes, set logs, resistance, form, effort, elapsed rest and active state. No network permission, server work, paid requests, sign-in, Sarvam or Supabase changes. The typed actions are local. No chatbot, voice, food or supplement flow.
- The schedule previews three weeks and extends near the end. Planning uses chosen weekdays, goal emphasis, location, equipment, activity and experience. Tired starts, shorter sessions, home changes, missed workouts, swaps, skips and rescheduling use user confirmation. Named dates outside regular availability require explicit one-time confirmation. A holiday is never inferred. Start requires a readiness choice. Pain stops the session. Suspected medical issues block all personal programming. End an interrupted workout explicitly if the day or key profile settings changed.
- Automated development findings included an extra novice accessory, duplicated primary-goal labels, isolated test apps sharing state in the same JVM and a simulated tap below the visible area. Addressed with a novice movement cap, grouped preferences, application-owned storage, one test class at a time in a separate JVM and semantic button actions. No emulator or separate phone test application.
- Physical phone, first trainer build. Reused the running mobile-preview USB mirror and checked the app through ADB. Verified main package, approved in-place installation, matching profile checksum, cold start, safety prompt, 23 library results, squat detail and Back, four search matches for squat, cleared search, rest timer across tab changes, pause and reset. The owner’s safety questions were left unanswered. No synthetic logs on the phone.
- Final incremental debug build passed. All 22 local tests passed, including 6 profile tests, 14 planner and action tests and 2 simulated Compose flows. Exercised all 127 nonempty weekday combinations for novices, equipment and time limits, comparable levels, prior advanced logs, revised goals and experience, safety, missed sessions, rescheduling, stale changes, progression, form, return after a gap, partial saves and validated replacements. Simulated a full ten-minute home plan offline with actual input fields, rest adjustments, a second store reading the active journal, explicit finish, filters and history. Simulation used synthetic profiles, a 360 × 740 dp Android environment and no provider. Reopening storage was simulated without killing the whole process.
- Final main APK ID and in-place update verified again. The saved profile checksum matched the original after cold launch. Observed Today with the safety check and approved header and tabs. USB preview was already running and responsive. Mirror controls and reconnect were not independently tested. No real health data or device identifiers were added to Git.
- Remaining checks include a real user completing a workout and returning after interruption, timer sound and long background sleep, device restart, live timezone changes, large fonts, TalkBack, real browser link opening, narrow devices, sustained performance and storage failure. Test both themes on the new screens in person. Local tests cover theme changes. The current journal rewrites one file on every edit and needs long-history benchmarking before broad release. Device loss or removal loses local history. No medical clearance, individual rehabilitation, verified videos or complete translation. Get qualified exercise and clinical review before public release.


## Final Notion workout plans · 29 December 2026

- Retrieved the current Hit the Gym Notion page and transcribed the final Beginner 3-day, Intermediate 4-day and Advanced 5-day weekly schedules into a dedicated offline Kotlin plan catalogue.
- Added all prescribed exercises, set/rep ranges, per-side targets and rest intervals. The beginner preview includes the two-set technique phase for weeks 1–2, then the listed prescription from week 3 when recovery is good.
- Preserved the agreed weekday layouts and recovery days. All prescribed exercise IDs are checked against the existing exercise library by a new local unit test.
- Activation intentionally remains blocked. The Notion page still marks exercise-specific warm-ups, cooldown/session blocks, alternatives, equipment-availability adjustments and professional review as pending. The app shows the plans as previews rather than allowing a user to start a routine before those items are resolved. This avoids silently inventing missing prescriptions.
- Added NotionWorkoutPlansTest.kt for weekly-day coverage, library coverage, target/rest checks and the inactive safety gate. Tests have been authored but not executed in this connector-only environment. No Gradle build, APK build or physical-device test is claimed.
- Next: resolve the remaining warm-up/cooldown, alternative and equipment-availability decisions with the owner, then implement activation and run the full Android test/build suite.
