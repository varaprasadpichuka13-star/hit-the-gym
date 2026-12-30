# Resolution 02 · Hit the Gym

## Text assistant · Phase 1

The floating AI button opens a read-only trainer during setup and on the main screens. Ask for Telugu, English or Tenglish on the first chat launch. Save this choice locally and allow changes in chat. Use recent conversation, the displayed day and screen, saved training preferences, checklist progress, logged sets and exercise guides. Never change plans or prescribe new targets. Show the last 24 exchanges while the app session lasts, include up to four recent exchanges per submission and support confirmed clearing without resetting the language. Keep pending messages across chat dismissal. A failed message stays editable and can be retried manually. Show recovery guidance and approved facts only. The private test account can verify Supabase by sending “check connection” in a configured debug build. Ordinary mock messages stay offline. No voice or cloud chat history. Only the owner-approved 100-token test account may be used for initial calls, after explicit approval.

## Confirmed direction

Missing the gym should not mean abandoning fitness. Help someone decide what they can do today, adapt their plan and return after interruptions without guilt. Prioritize a complete beginner experience. The Android app has no final name.

## Experience requirements

- **Setup** — Target about 30 seconds, offline, with no required typing, sign-in or permissions. Use four skippable steps and go directly to Home. No completion page. Save answers and progress privately on the phone. Restore unfinished setup, preserve answers on Back and open Home after completion. Support future profile edits.
- **Today** — Show the planned session, estimated duration and exercise checklist with a compact completion count. Hide variant letters on Today only. Preserve the original workout names in Weekly Plan and history. Food and voice assistance remain future work.
### Future ideas outside the recurring plan

- **Adaptation** — Consider available time, location, equipment, experience, energy, recovery and limitations. A 30-minute gym plan can become a 10-minute hostel routine. Offer easier substitutions, shorter sessions, rest or a manageable restart. Never stack missed workouts as a penalty. Pause potentially affected exercises when pain or injury is reported. Do not diagnose.
- **Guidance** — Include demonstrations, instructions, target muscles, sets, reps, rest timers, alternatives, replayable Telugu voice instructions and manual logging. Support comparison with previous performance for intermediate users. Retain completed sets and sessions when plans change.
- **Food** — Accept text or speech about available food. Consider cost, preferences, allergies, hostel mess and home cooking. Avoid unsafe dieting advice, invented nutrition data and unsupported calorie claims.
- **Personal assistant** — Support text and voice for plan changes, rest, restarting, practical food guidance and safe fitness questions. Use saved context and relevant schedule information. Proactively offer useful alternatives while leaving decisions with the user.

## Phase 1 · First open

Welcome retains the temporary mark, Get Started and Skip straight to Home. The questionnaire that follows has four steps. This is a men's fitness app. Do not ask for or save gender.

1. **About You** asks for age, height (cm or feet/inches) and weight (kg or lb). Confirm each number with Set. Switching units never confirms a value or changes the underlying measurement.
2. **Your Goals** asks for one or more goals. Keep lose weight, build muscle, gain strength, improve fitness, stay consistent and Other. Other counts without typing. Tap the field to type. Deselecting Other removes its text.
3. **Target Muscle Groups** asks for one or more priorities. Chest, Triceps, Lats, Biceps, Shoulders, Abs, Forearms, Traps, Glutes, Quads, Hamstrings and Calves toggle independently.
4. **Your Experience** asks for Beginner, Intermediate or Advanced. Show the frequency from the existing Notion program. Get Started opens Today. No availability question here.

The main action names missing answers and stays on the page. Back retains answers. Skip clears only the current question page and advances. Missing experience leaves the plan unset until chosen in Fitness Profile. Save each edit and the current page locally. A completed profile stays complete. An unfinished legacy Routine resumes at muscle selection with its answers intact.

Ask later about equipment, duration, limitations and injuries before relevant exercise guidance, dietary preferences, allergies and budget before food advice, and scheduling details when planning. Defer motivation and assistant language until relevant. All features below are outside Phase 1.

## Home and appearance

- Open on Today. The bottom tabs are Today, Food, Category and Timer. Food is a placeholder. Timer shares the current set rest clock. Search is available in Category only. Notifications are inactive.
- Category browses the existing exercises offline. Search by exercise, muscle or equipment. Browse Chest, Back, Shoulders, Arms, Legs and Core under Muscle groups. Equipment offers Machines, Dumbbells, Barbells, Cables, Cardio and Bodyweight. Show an empty state where no exercise exists. Open instructions without changing the plan or logging activity.
- The three-line icon opens Menu directly. Show the local day number and short month in the Today header. Refresh on date, clock and time zone changes and when returning to the app.
- Tap the date to browse months. Tapping a day closes the calendar and selects that date on Home. Stay on Home. Today and the previous seven dates show a separate editable checklist for assigned exercises. Every box starts unchecked. Keep checks locally per date, plan and exercise. Never treat a check as a set or a workout. Earlier dates show dated records, actual sets, reps or time, optional resistance and explicit skips in a separate history section. Future dates show the weekly schedule read-only. Never infer an exercise was skipped from a missing record. Keep the choice across tabs and Menu, and reopen on its month. Dismissing without choosing leaves the date unchanged. A Today shortcut appears beside any other date and restores automatic local date updates. A fresh launch starts on today. This selection does not change saved data.
- Start in Light regardless of device theme. Keep existing explicit choices. Menu lists Fitness Profile and Appearance as separate destinations. Only the Appearance screen offers Light and Dark. Apply immediately and save locally across launches. Back returns to Menu. No setup theme controls.

### Exercise library and guide

Show category results and search matches in two columns. Open the shared read-only guide from Category, Today and Weekly plan. Show the exercise name, full-size approved still, Muscles worked with primary and supporting roles, equipment where useful, three to five numbered preparation steps with safety guidance, expandable mistake and correction pairs and a horizontal strip of same-pattern alternatives. Tap a muscle to learn where it is and how it helps. Hide difficulty on results, detail and alternatives. Keep internal levels, matching rules, workout targets and records. Alternatives open guides without editing the plan. Hide alternatives if no movement matches. Show dedicated illustrations for all muscle entries. Keep sources and review status internal. Exercise Detail has no separate form or review sections.

## Fitness Profile

- Open Menu → Fitness Profile at any time after setup. Use the four setup sections in order, then Workout Routine for Gym, Home and Outdoor. Keep the health and training checks available separately. Remove manual frequency, duration, weekdays and equipment questions. Retain legacy values privately.
- Show saved answers immediately and “Not set” for each unanswered question. Reuse setup pickers, unit controls and choices. Only Other offers optional typing. A picker’s starting position is not an answer until Set is tapped.
- Save individual changes automatically on the phone, even when other answers are missing. Setup, Menu and future personalization use one profile. Keep unknown values unknown. Not sure is an explicit answer, not a number of workout days.
- On Today, show one link to Fitness Profile when the weekly plan needs setup. Keep health checks inside Fitness Profile.

In debug builds, Menu → Preview onboarding opens Welcome using temporary answers. Finishing, skipping Welcome or backing out of Welcome discards the draft and returns to the saved profile.

## Gym programs

- Experience selects a program preview. Only recommend to adults without a safety warning. Keep actual availability separate, including Not sure. Explain saved conflicts without asking for a new schedule. Do not infer available time, weekdays or equipment from experience. Use muscle priorities and goal guidance without changing prescriptions, recovery, equipment or screening requirements. Retain measurements for later personalization. Never rewrite dated logs after an edit.
- Use the owner-supplied Notion schedules. Beginner trains Monday, Wednesday and Friday (Full Body A, B, C). Intermediate trains Monday, Tuesday, Thursday and Friday (Upper Body A, Lower Body A, Upper Body B, Lower Body B). Advanced trains Monday, Tuesday, Wednesday, Friday and Saturday (Push, Pull, Legs, Upper Body, Lower Body). Every other day is recovery. Require the exact days and frequency. Never combine or drop workouts to match availability.
- Beginner users choose their starting week. Weeks 1 and 2 use two sets throughout. Starting in week 3 the prescribed sets require good recovery. Keep 2–3 reps in reserve, focus on technique and add reps before weight without forcing failure. Intermediate and Advanced keep 1–3 reps in reserve and only increase load gradually after controlled upper targets. Respect recovery days, allow extra rest and reduce advanced volume when recovery is poor.
- Beginner and Intermediate target 8 minutes of warm-up, 42 of strength including rests, 5 of light cardio and 5 of cooldown. Advanced targets 10 minutes of warm-up including lighter sets, 45 of strength with rests and 5 of cooldown. Show 60 minutes as a goal, with estimates only for complete sessions.
- All strength targets are supplied. Keep guided starts disabled until the exact supporting routines, exercise reviews and technique checks are approved. Heavy barbell lifts also require suitable racks and trained spotting. Never activate an old generated week. Preserve saved records and checklist versions.
- Keep exercise definitions, prescriptions and scheduling separate. Equipment and existing safety checks gate activation. Plans run entirely offline.
- Swap two complete workouts this week or every week. Check nearby sessions for muscle recovery, including across weeks. Keep dated records intact and reject changes to started or finished workouts. The swap control appears when an approved active program has two eligible days.
- Record the actual sets, reps and load, including skipped sets and partial workouts. Suggest a small future weight increase only after comparable sets meet the upper target with controlled form. Never change the load automatically.
- Keep workout history and profile data in the same private local stores. No new provider, sign-in or Food feature.

### Today set tracking

Use the same schedule and supplied targets as Weekly plan. Keep guided programs inactive while prescriptions are pending. On the current date, a completed gym profile with clear screening can record actual sets for published exercises using available equipment. Do not add missing exercises, guess rest or start a guided session. Save each entry and explicit skip against its date. Only the last required set checks an exercise. Earlier checkmarks remain readable without invented sets. Preserve the dated snapshot across profile changes.

### Workout history

Use only saved checkmarks and logged sets. Count completed workouts, recorded minutes from timed exercises and distinct active dates across all months. A partial workout counts as activity. The store has no overall session duration. Do not use planned time or gaps between logs as actual time. Show a dash for activity without timed logs. Highlight activity on the month grid and show the selected date’s recorded exercises. Keep the calendar and an empty state when there are no records.

## Future acceptance scenario (deferred)

“I’m going out. Move today’s workout to my next available holiday.”

1. Identify the intended session and inspect existing plans and known availability. A free calendar slot alone does not establish a holiday. Ask for a date if needed.
2. Show one short response and a compact preview with session, duration, original date and proposed date. Offer Confirm and Cancel.
3. Cancel leaves the plan intact. On confirmation recheck availability and session state. If another edit conflicts, refresh the proposal for review.
4. Move only the selected planned session. Preserve past logs and in-progress work. Verify the saved result before reporting success. Retrying must not duplicate a session. If saving fails, show the actual state and a recovery action.

## Future AI priorities (deferred)

Target Saaras for Telugu and mixed-language speech recognition, Sarvam 105B for intent, adaptation, scheduling and food guidance, and Bulbul for Telugu responses and instructions. Validate structured actions. No direct model access to database writes. Additional services need a demonstrated purpose. API availability and contracts remain unverified.

## Deferred

Food photos, detailed nutrition analysis, advanced analytics and professional training features are later possibilities. No cloud account, calendar connection or background notification flow is assumed.
