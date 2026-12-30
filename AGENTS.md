# Working agreement

This repository is exclusively for the new Android fitness project for Sarvam Year-End Hackathon Resolution 02. The folder name is a challenge identifier. The product owner directs development in English or Telugu. Translate intent into small, testable changes and keep replies concise.

## Before each change

1. Read [PRODUCT.md](PRODUCT.md), [DESIGN.md](DESIGN.md) and [PROGRESS.md](PROGRESS.md). Check the working tree and preserve unrelated edits.
2. Apply the latest owner instruction. Record confirmed changes in the relevant documents and update progress in the same task. Keep proposals separate. Avoid asking about settled choices.
3. Obtain owner approval before settling the brand, stack, major architecture or final navigation. Do not implement navigation before confirmation. Work on the requested increment only. Flag changes to approved behavior first.

## Boundaries

- Work only in this repository. Reserve `android/` for the client and `backend/` for server code. These are empty placeholders. No shared builds, credentials, application IDs, data stores or infrastructure with other projects.
- Sideby (formerly Close, local CLOSE TO FAMILY) is a read-only UI reference. Never modify its files or call-family-more repository. Its hosted application resources have been retired. Never replay its old migrations into the fitness backend.
- Keep provider credentials server-side. Never commit secrets, recordings or personal health records. Minimize information sent to providers. Verify current official API docs before integration and record the verification date and links.
- Use shared theme tokens and components on every screen. Keep dependencies justified. Handle loading, empty, offline, permission denial and recoverable failure wherever applicable.
- Treat AI output as a proposal. Validate allowed actions and current state in application code. Require confirmation before applying assistant changes. Preserve history and user data through edits, retries, migrations and updates. Never report success without evidence of completion.

## Approved infrastructure

- The only Git target is the public repository https://github.com/varaprasadpichuka13-star/hit-the-gym.git on main. Verify the workspace root and every fetch and push URL before each commit or push. Stop on mismatch. Review staged files for secrets and personal data. Push fitness changes exclusively to this target.
- The only approved Supabase target is SARVAM HACK in eu-west-1. Match the exact project ref against the private owner inventory before any operation. Never assume a CLI default. Never delete the project or alter other projects. Keep backups, credentials, private identifiers and cleanup inventories out of Git.
- Before irreversible operations verify backup coverage, review the exact affected resources and consequences with the owner, obtain explicit confirmation and recheck for drift. Preserve system schemas, managed infrastructure and migration history. No broad schema resets. Use supported Auth administration for account retirement.
- Keep reviewed SQL in `supabase/migrations/` and access tests in `supabase/tests/`. Keep the Data API closed by default. Enable RLS on exposed tables, limit grants to required operations, enforce ownership on reads and writes and test unauthenticated, owner and cross-account cases. Never give AI database credentials.
- The first hosted fitness migration is `20261226132416_fitness_access_baseline`. Three earlier hosted history entries belong to the retired application. Preserve them. Compare versions before deploying, never reset or repair history automatically, and never run disposable database fixtures on hosted Supabase.
- Project API keys and Auth configuration were retained. Before connecting the Android client, review old client access and agree on any key changes with the owner. Separate app credentials from the old client. A public key alone never establishes user identity.

## Finish each increment

Use the physical phone, no emulator. Run one Gradle command at a time with the project worker limits. Use Compose Live Edit when an attached Android Studio session supports it, otherwise use incremental debug builds. Avoid clean builds unless diagnosing a specific issue. Finish ADB transfers before rebuilding the same APK. Keep checks sequential and allow idle build processes to exit.

On the owner's phone, update only the existing main Fitness app (`dev.resolution02.fitness`) in place. Never install separate test apps. Verify the APK application ID before updating. Preserve all saved data. Never uninstall the main app, clear its data or overwrite real answers for testing. If an update cannot preserve data, stop and report the issue. Use local automated tests for scenarios that require a fresh profile.

Run relevant tests. For Android changes check `adb devices -l` and test important flows on an authorized physical phone when available. Record automated tests, simulations, provider results and device observations separately. Document failures, untested paths, open issues and the next step in PROGRESS.md.
