# Project status

## Foundation completed

- Inspected the initially empty HIT THE GYM folder. Created a local Git repository, ignore rules, four project documents and empty android/ and backend/ directories.
- Confirmed Sideby was formerly Close. Extracted its Android design system read-only in DESIGN.md. The dark palette is a proposal.
- Created and verified the public GitHub target in AGENTS.md. The fitness repository has independent history.
- Completed owner-approved hosted retirement in SARVAM HACK. Sideby source and GitHub were untouched. The free project had no managed backup. A private encrypted logical backup of affected resources passed isolated restoration in PGlite with simulated platform services. A fresh preflight export matched. This was not a full hosted platform restore.
- Verified removal of the prior application schema, tables, routines, Realtime membership, account and dependent sessions. Preserved managed schemas, project settings, API keys and migration history.
- Deployed `20261226132416_fitness_access_baseline` for per-user language preferences. Local PGlite and hosted SQL with simulated identities passed owner insert/read/update, anonymous read/write denial, cross-account isolation, blocked owner reassignment and blocked client deletion. Hosted test transaction rolled back. Confirmed zero users, sessions, refresh tokens and preference rows. Security and performance advisors returned no findings.
- Open verification covers real client sign-in, JWTs and old public-key access. Existing clients may still contact Auth. API key rotation was excluded from retirement. No Android build, Sarvam call or device test yet.

## Recommended architecture · pending owner approval

Use **native Kotlin and Jetpack Compose** for the Android-only client. This keeps UI, audio, lifecycle and accessibility in one platform stack. Start with one app module organized by feature. Share theme, domain rules and data access. Use screen state holders to separate UI from plan edits.

Use **Room** for local profiles, scheduled sessions, exercises and workout logs. Store theme and small settings in **DataStore**. Keep durable session IDs and separate completed performance from mutable plans. Save a snapshot of performed exercises so editing a future template cannot rewrite history. Local-first supports offline workouts and manual logging. Without sync, device loss can mean lost history. Decide backup and sensitive-data handling before collecting real profiles.

Use **Supabase Postgres and Auth** in the approved project, with TypeScript Edge Functions proposed for Sarvam calls. Keep keys server-side, validate requests, limit usage and exclude raw voice and health details from routine logs. Decide registration and offline sync behavior before client integration. Separate private preferences, upcoming sessions and completed logs. Use owner-bound foreign keys, server-checked revisions and per-user request IDs. Ensure old clients and sessions cannot access fitness records.

**Suggested action flow** — Voice goes through Saaras, typed input enters directly. Sarvam 105B returns a constrained intent such as move session or shorten workout. The app resolves dates and exercises from saved availability and a reviewed exercise library. Reject unknown actions, invalid parameters and unsafe substitutions. Show a preview. On confirmation recheck the plan revision and save the change and request ID in one transaction. Read back the result before acknowledging it. Bulbul can speak the verified response. If speech or network fails, keep manual editing and logging available. Verify official documentation before implementing any provider call.

## Roadmap and checkpoints

0. **Infrastructure** — Database baseline deployed. Review client keys and sign-in settings before connecting Android.
1. **Design and setup** — Confirm stack, establish both themes and build skippable onboarding. Verify restart, editing and skipped fields.
2. **First complete workout** — Confirm navigation first. Build Today, a beginner plan, guided exercises, rest, manual logging and history. Verify offline completion and recovery after interruption.
3. **Plan changes** — Build scheduling, adaptation and rest rules. Test the holiday scenario in PRODUCT.md, cancellation, duplicate requests, stale plans, pain constraints and history preservation.
4. **Assistant** — Verify Sarvam contracts, connect text actions first, then Telugu and mixed speech, responses and exercise replay. Test denied permissions, provider errors and real phone audio separately.
5. **Food and release checks** — Add practical food guidance and performance comparison. Test allergy handling, both themes, accessibility and end-to-end flows on a physical phone.

## Decisions

- **Next** — Confirm the Android stack and local-first approach before building.
- **Before navigation** — Review and approve the destination layout. One candidate is Today, Schedule and Progress, with workouts on Today, food via the assistant and preferences in a profile menu.
- **Later** — Confirm Edge Functions and brand before implementation of those decisions.
