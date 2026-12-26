# Resolution 02 · Hit the Gym

## Confirmed direction

Missing the gym should not mean abandoning fitness. Help someone decide what they can do today, adapt their plan and return after interruptions without guilt. Prioritize a complete beginner experience. The Android app has no final name.

## Experience requirements

- **Setup** — Target about 30 seconds, offline, with no required typing, sign-in or permissions. Use four skippable steps and go directly to Home. No completion page. Save answers and progress privately on the phone. Restore unfinished setup, preserve answers on Back and open Home after completion. Support future profile edits.
- **Today** — Show the planned session, duration, Start and a direct way to change or reschedule it. Provide the weekly schedule, progress and history here. Food and voice assistance remain future work.
- **Adaptation** — Consider available time, location, equipment, experience, energy, recovery and limitations. A 30-minute gym plan can become a 10-minute hostel routine. Offer easier substitutions, shorter sessions, rest or a manageable restart. Never stack missed workouts as a penalty. Pause potentially affected exercises when pain or injury is reported. Do not diagnose.
- **Guidance** — Include demonstrations, instructions, target muscles, sets, reps, rest timers, alternatives, replayable Telugu voice instructions and manual logging. Support comparison with previous performance for intermediate users. Retain completed sets and sessions when plans change.
- **Food** — Accept text or speech about available food. Consider cost, preferences, allergies, hostel mess and home cooking. Avoid unsafe dieting advice, invented nutrition data and unsupported calorie claims.
- **Personal assistant** — Support text and voice for plan changes, rest, restarting, practical food guidance and safe fitness questions. Use saved context and relevant schedule information. Proactively offer useful alternatives while leaving decisions with the user.

## Phase 1 · First open

1. Welcome with temporary mark, Get Started and Skip straight to Home.
2. About You with age, height (cm or feet/inches) and weight (kg or lb). Scroll and explicitly confirm a number. Continue requires all three confirmed measurements. If any are missing, stay on the step and name them. Skip bypasses all three. Unit changes alone never set measurements.
3. Continue requires at least one goal (lose weight, build muscle, gain strength, improve fitness, stay consistent or Other) and one experience level (beginner, intermediate or advanced).
4. Get Started opens Home only after choosing at least one workout location (gym, home, outdoors, anywhere or Other) and a weekly preference (1–7 or Not sure).

On Goals and Routine, stay on the current screen and name any missing answers when the main button is tapped. Other counts without typing. Skip remains available regardless of selections.

On steps 2–4 Skip clears that step only. Back allows changes. Other reveals optional text on both questions. Only tapping the field opens the keyboard. Remove the text when Other is deselected. Unanswered fields remain unknown. Home opens on Today.

Ask later about equipment, duration, limitations and injuries before relevant exercise guidance, dietary preferences, allergies and budget before food advice, and scheduling details when planning. Defer motivation and assistant language until relevant. All features below are outside Phase 1.

## Home and appearance

- Open on Today. The only bottom tabs are Today, Category and Timer. Category filters the shared library and Search opens it. Timer shares the current set rest clock. Notifications remain inactive.
- The three-line icon opens Menu directly. Show the local day number and short month in the Today header. Refresh on date, clock and time zone changes and when returning to the app.
- Tap the date to browse months. Tapping a day closes the calendar and shows that date on Home. Keep the choice across tabs and Menu, and reopen on its month. Dismissing without choosing leaves the date unchanged. A Today shortcut appears beside any other date and restores automatic local date updates. A fresh launch starts on today. This selection does not change saved data.
- Start in Light regardless of device theme. Keep existing explicit choices. Menu lists Fitness Profile and Appearance as separate destinations. Only the Appearance screen offers Light and Dark. Apply immediately and save locally across launches. Back returns to Menu. No setup theme controls.

## Fitness Profile

- Open Menu → Fitness Profile at any time after setup. About You holds age, height and weight. Fitness Goals holds goals and workout experience. Workout Routine holds locations and days per week.
- Show saved answers immediately and “Not set” for each unanswered question. Reuse setup pickers, unit controls and choices. Only Other offers optional typing. A picker’s starting position is not an answer until Set is tapped.
- Save individual changes automatically on the phone, even when other answers are missing. Setup, Menu and future personalization use one profile. Keep unknown values unknown. Not sure is an explicit answer, not a number of workout days.
- On Today, show “Complete your fitness profile” only while any of the seven answers are missing and the reminder has not been dismissed. Open the same editor directly. Remember dismissal across launches. No popups or required completion.

## Offline personal trainer

- Keep the original setup. Ask for missing planning and health information on Today. Edit under Fitness Profile → Training preferences & health. Adult age, activity, health answers, goal, experience, place, time, equipment and available weekdays are required. Body measurements never determine lifting resistance. A health concern stops personal recommendations and prompts professional guidance.
- Show a preview before accepting the schedule. Keep three weeks locally, extend when less than a week remains and refresh upcoming plans after confirmed profile changes. Never stack missed sessions. Use the calendar for planned sessions and logs. Preserve partial work and require an explicit finish.
- Use manageable full-body practice for beginners, full-body or upper/lower work for regular trainees and optional push/pull/legs scheduling for established advanced lifters. Choose by available days, experience, activity, equipment and records. Apply lighter work after difficulty or a gap. Allow optional load progression from repeated controlled performances only.
- Show written coaching, original movement icons, limitations and source links. Exercise demos and professional review remain open. See [evidence notes](android/EVIDENCE.md) for the basis and limits of planning choices.
- All workout data stays in private local storage without cloud backup. The future assistant can propose constrained actions. No provider calls, automated medical advice, nutrition or supplement features are part of this increment.

## Acceptance scenario

“I’m going out. Move today’s workout to my next available holiday.”

1. Identify the intended session and inspect existing plans and known availability. A free calendar slot alone does not establish a holiday. Ask for a date if needed.
2. Show one short response and a compact preview with session, duration, original date and proposed date. Offer Confirm and Cancel.
3. Cancel leaves the plan intact. On confirmation recheck availability and session state. If another edit conflicts, refresh the proposal for review.
4. Move only the selected planned session. Preserve past logs and in-progress work. Verify the saved result before reporting success. Retrying must not duplicate a session. If saving fails, show the actual state and a recovery action.

## AI priorities

Target Saaras for Telugu and mixed-language speech recognition, Sarvam 105B for intent, adaptation, scheduling and food guidance, and Bulbul for Telugu responses and instructions. Validate structured actions. No direct model access to database writes. Additional services need a demonstrated purpose. API availability and contracts remain unverified.

## Deferred

Food photos, detailed nutrition analysis, advanced analytics and professional training features are later possibilities. No cloud account, calendar connection or background notification flow is assumed.
