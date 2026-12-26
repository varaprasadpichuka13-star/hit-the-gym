# Fitness interface

## Confirmed rules

Keep the interface spacious, minimal and easy to scan on a phone. Use short labels and clear actions. Avoid decorative cards, redundant tabs and repeated explanations. Show the next useful action first.

Use Light by default, including setup. Honor saved appearance choices. Persist the selected theme across restarts and restore it before drawing the first screen. Every screen, dialog, sheet and error state must use shared tokens and components.

## Reference status

The owner confirmed Sideby was formerly Close. Read-only review of CLOSE TO FAMILY covered MOBILE_DESIGN.md and Android source under `app/src/main/java/com/ammaclose/app/`. The values below follow the current Compose code where its notes differ. No assets or implementation files were copied.

### Sideby tokens observed in ui/Design.kt

| Role | Light | Proposed fitness dark |
| --- | --- | --- |
| Background / surface / raised | #FCFCFC / #F5F5F5 / #FFFFFF | #121316 / #1B1C20 / #23252B |
| Primary / on primary | #2A2C33 / #FFFFFF | #ECEEF4 / #191A1E |
| Text / secondary / muted | #1F1F1F / #3D3D3D / #666666 | #F5F5F5 / #D2D3D8 / #ACAEB8 |
| Border / subtle | #E6E6E6 / #F0F0F0 | #40434B / #303239 |
| Recording or caution / link and focus / danger | #C4733D / #3333CC / #A21913 | #F2AA79 / #AFB9FF / #FFAAA3 |

Sideby defines a light theme. The initial blue-grey dark proposal above was rejected. Preserve the approved white version. The approved dark theme uses charcoal #151715, warm white #F1F0E9, muted text #B0B4AA, surface #20231F, outline #363B34 and a soft sage primary #C1D2BA on #182216. Selected controls use #303C2E with #D8E9CF text. Both themes are approved. The dumbbell mark remains temporary.

- Lora medium headings use 24/32 sp with −0.56 sp tracking, 21/28 and 18/24. DM Sans uses 16/24 regular body or medium title, 14/20 supporting copy, 15/22 medium controls and 12/18 medium navigation. Noto Sans Telugu supports Telugu input and labels. Weights are 400 and 500. Source licensed fonts independently and retain notices.
- Use a 4 dp grid, 20 dp gutters, 12 dp paired-action gaps and at least 48 dp touch targets. Item rows start at 52 dp. Fields use 12 dp corners and padding, 1 dp outlines and blue focus. Sheets use 20 dp top corners.
- Action uses a full-width pill, dark primary or pale secondary, 12 dp horizontal and 8 dp vertical padding. Round is a circular icon button with a spoken label. Glyph uses 24-unit paths, rounded 1.75 strokes and 20 dp inline icons. Item supports whole-row selection or toggles.
- The example card in ui/Tour.kt uses a neutral surface, 20 dp corners, 16 dp padding and 184 dp minimum inner height. Use this treatment selectively for demonstrations.

### Motion and flow

- ui/Motion.kt uses 70 ms press to 96% scale, 160 ms release and state feedback, 220 ms fade and 8 dp entry with linear-out slow-in easing. Respect disabled animation. Tour examples run for six seconds with a static alternative.
- MainActivity.kt uses a safe, scrollable step with Back, numeric progress, Skip tour and one main action. Language appears on the first lesson, voice practice at the end. Steps enter horizontally by 16 dp according to direction. For fitness, replace the lessons with editable questions and request microphone access only on voice use.
- Sideby uses three equal bottom destinations, 60 dp minimum height, icon and label, top divider and a 32 × 3 dp indicator moving over 240 ms. Secondary routes use a drawer or sheet. Back cancels recording or dismisses the drawer before leaving a destination. Use Today, Category and Timer with the sliding indicator and safe bottom inset.

## Proposed token structure

Use the reference as the starting point for these semantic roles.

| Group | Shared roles and behavior |
| --- | --- |
| Color | Canvas, surface, primary text, supporting text, divider, action, on-action, focus, recording, caution, error. Define each for both themes. Pair state colors with text or icons. |
| Typography | Screen title, question, body, control, caption, timer. Check Telugu vowel marks, mixed English text, large system fonts and stable timer digits. |
| Layout | Screen inset, section spacing, row spacing, control padding, touch target, readable width. Respect keyboard and system insets. |
| Shape and icons | Field, action, panel and sheet radii. Consistent icon sizes and strokes, with accessible labels for icon-only actions. |
| Motion | Press, selection, step transition and content change. Respect reduced motion and preserve focus across transitions. |

## Proposed reusable patterns

- **Question step** — Four progress segments, Skip and one main action. On About You, Goals and Routine, show missing answers above the main button after an incomplete attempt. Update the message as answers change and hide it when complete. Keep Skip available. Back restores answers. Keep content scrollable on smaller phones. Theme switching is exclusive to Menu → Appearance.
- **Today** — Lead with session name and duration, then Start, Change and Reschedule. For a rest day show the next planned session. For no plan offer setup. Keep completed activity visible without pressuring the user to do more.
- **Change preview** — One compact panel showing current and proposed dates or workout details. Confirm once, disable duplicate submissions, allow cancellation and show a recoverable error if needed.
- **Guided exercise** — Demonstration, concise cue, sets and reps, rest countdown, replay, alternative and manual logging. Keep the current set visible when audio fails.
- **Voice and text input** — Distinguish listening, processing, review and failure. Keep typing available when microphone access is denied. Use a visible stop control.

Before accepting UI, check both themes, restart persistence, narrow screens, large text, Telugu, focus order, contrast, touch targets and motion on Android. Home uses a plain outline menu on the left and Search and Notifications on the right. Open Menu in one tap with no dropdown. On Today, put the day number and short month next to the menu icon. Underline the day with a short rounded stroke. Omit the weekday and year.

### Trainer surfaces

- Keep Today, Category and Timer. Use the same local date for the calendar, recovery day, planned session and history. Show primary work first, a slim animated bar with actual set counts, and compact expandable controls for changes, weekly totals and history.
- Present missing health questions one at a time. Keep health and equipment editing together under Fitness Profile. Pair safety color with clear written instructions.
- Reuse the same movement row in the plan and searchable library. Original single-color movement icons identify patterns. A check and text identify completed exercises. Label unavailable demos and pending review. Use a single detail page with setup, movement, mistakes, alternatives and expandable evidence links.
- Keep manual inputs separate from suggested reps and past loads. Use the shared rest clock on Today and Timer. Countdown expiry never logs a set or advances the workout. Preview changes before confirmation.

The date has a 48 dp minimum tap height. Open a rounded calendar sheet with one month, local week order, quiet weekday labels and two outline arrows. Fill the selected day and outline today when different. Use the full day cell as the tap target. Selecting closes the sheet. Back, swipe down or tap outside cancels browsing. Show a compact Today action next to the header date only when away from today.

Menu uses matching 60 dp minimum rows with trailing chevrons for Fitness Profile and Appearance. Keep the Light and Dark radio controls on the dedicated Appearance screen.

### Compact setup choices

Fitness Profile uses the same controls in three vertically scrolling sections below a fixed Back header. Show “Not set” in empty measurement rows and above unanswered choice groups. On Today use a compact neutral reminder with a separate 48 dp dismiss target.

Goals, experience, locations and weekly preferences use text-sized outlined choices with the page background, 14/20 regular labels, 12 dp horizontal padding and 36 dp default visible height. Wrap onto another row as needed. Retain at least 48 dp touch targets, clear selected colors and the approved About You layout.
