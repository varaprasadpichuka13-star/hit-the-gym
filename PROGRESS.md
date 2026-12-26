# Project status

## Foundation completed

- Inspected the initially empty HIT THE GYM folder. Created a local Git repository, ignore rules, four project documents and empty android/ and backend/ directories.
- Confirmed Sideby was formerly Close. Extracted its Android design system read-only in DESIGN.md. The dark palette is a proposal.
- Created and verified the public GitHub target in AGENTS.md. The fitness repository has independent history.
- The owner selected the existing SARVAM HACK project for reuse and requested hosted Sideby retirement only. Verified project identity and the old client dependency. Inventory and an encrypted logical snapshot are stored privately outside Git. Decryption and row counts checked. Managed backup access was denied. Full recovery and restore testing remain pending.
- No hosted cleanup, fitness deployment, Android build, Sarvam call or device test yet. Hold app development until infrastructure is settled.
- Prepared the first fitness migration for per-user language preferences. Local PGlite 0.6.4 with simulated Auth passed owner insert/read/update, anonymous read/write denial, cross-account read/insert/update isolation, blocked owner reassignment and blocked client deletion. Hosted RLS and actual JWT behavior remain unverified.

## Recommended architecture · pending owner approval

Use **native Kotlin and Jetpack Compose** for the Android-only client. This keeps UI, audio, lifecycle and accessibility in one platform stack. Start with one app module organized by feature. Share theme, domain rules and data access. Use screen state holders to separate UI from plan edits.

Use **Room** for local profiles, scheduled sessions, exercises and workout logs. Store theme and small settings in **DataStore**. Keep durable session IDs and separate completed performance from mutable plans. Save a snapshot of performed exercises so editing a future template cannot rewrite history. Local-first supports offline workouts and manual logging. Without sync, device loss can mean lost history. Decide backup and sensitive-data handling before collecting real profiles.

Use **Supabase Postgres and Auth** in the approved project, with TypeScript Edge Functions proposed for Sarvam calls. Keep keys server-side, validate requests, limit usage and exclude raw voice and health details from routine logs. Decide registration and offline sync behavior before client integration. Separate private preferences, upcoming sessions and completed logs. Use owner-bound foreign keys, server-checked revisions and per-user request IDs. Ensure old clients and sessions cannot access fitness records.

**Suggested action flow** — Voice goes through Saaras, typed input enters directly. Sarvam 105B returns a constrained intent such as move session or shorten workout. The app resolves dates and exercises from saved availability and a reviewed exercise library. Reject unknown actions, invalid parameters and unsafe substitutions. Show a preview. On confirmation recheck the plan revision and save the change and request ID in one transaction. Read back the result before acknowledging it. Bulbul can speak the verified response. If speech or network fails, keep manual editing and logging available. Verify official documentation before implementing any provider call.

## Roadmap and checkpoints

0. **Infrastructure** — Resolve backup limitations and obtain itemized cleanup approval. Retire only approved resources, verify old-client isolation, then apply and test versioned fitness migrations and RLS.
1. **Design and setup** — Confirm stack, establish both themes and build skippable onboarding. Verify restart, editing and skipped fields.
2. **First complete workout** — Confirm navigation first. Build Today, a beginner plan, guided exercises, rest, manual logging and history. Verify offline completion and recovery after interruption.
3. **Plan changes** — Build scheduling, adaptation and rest rules. Test the holiday scenario in PRODUCT.md, cancellation, duplicate requests, stale plans, pain constraints and history preservation.
4. **Assistant** — Verify Sarvam contracts, connect text actions first, then Telugu and mixed speech, responses and exercise replay. Test denied permissions, provider errors and real phone audio separately.
5. **Food and release checks** — Add practical food guidance and performance comparison. Test allergy handling, both themes, accessibility and end-to-end flows on a physical phone.

## Decisions

- **Next** — Review hosted retirement scope and recovery options. Confirm the Android stack and local-first approach before building.
- **Before navigation** — Review and approve the destination layout. One candidate is Today, Schedule and Progress, with workouts on Today, food via the assistant and preferences in a profile menu.
- **Later** — Confirm Edge Functions and brand before implementation of those decisions.
