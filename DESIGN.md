# Fitness interface

### Text trainer

Reserve the right edge of the main screen headers for a movable 48 dp AI circle. Start above the bottom controls during setup. On first open ask “How would you like me to talk to you?” with తెలుగు, English and Tenglish. The current language opens Trainer settings with a confirmed Clear conversation action. Open chat over the current screen with a Back header and a language control. Keep user messages in the theme’s selected fill, trainer replies on the page background and input above the keyboard. Show local test mode explicitly. In the private pilot build, the test notice explains how to check the Supabase connection. Keep the draft on failure and offer Retry.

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
- Sideby uses three equal bottom destinations, 60 dp minimum height, icon and label, top divider and a 32 × 3 dp indicator moving over 240 ms. Secondary routes use a drawer or sheet. Back cancels recording or dismisses the drawer before leaving a destination. Use the approved bottom tabs with the sliding indicator and safe bottom inset.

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

- **Question step** — Four progress segments, Skip and one main action. Welcome sits outside progress. On each question page, show missing answers above the main button after an incomplete attempt. Update the message as answers change and hide it when complete. Keep Skip available. Back restores answers. Keep content scrollable on smaller phones. Theme switching is exclusive to Menu → Appearance.
- **Today** — Keep the current day's exercise checklist, with rest beside reps. Show only Rest day on a day off. If planning is incomplete, link to Fitness Profile.
- **Change preview** — One compact panel showing current and proposed dates or workout details. Confirm once, disable duplicate submissions, allow cancellation and show a recoverable error if needed.
- **Guided exercise** — Demonstration, concise cue, sets and reps, rest countdown, replay, alternative and manual logging. Keep the current set visible when audio fails.
- **Voice and text input** — Distinguish listening, processing, review and failure. Keep typing available when microphone access is denied. Use a visible stop control.

Before accepting UI, check both themes, restart persistence, narrow screens, large text, Telugu, focus order, contrast, touch targets and motion on Android. Home uses a plain outline menu on the left and Search and Notifications on the right. Open Menu in one tap with no dropdown. On Today, put the day number and short month next to the menu icon. Underline the day with a short rounded stroke. Omit the weekday and year.

### Trainer surfaces

Keep the existing Menu and Back headers. Weekly plan has a single local seven-day strip with short weekday names, dates, dumbbells for training, moons for rest, and a filled selection. Select today when scheduled or the next training weekday. Show one exercise list with approved exercise WebPs, names and targets. Keep the existing Start control only on the current training day. Do not repeat the session below.

Workout history shows three compact totals, a month grid with a dot for activity and a separate filled date selection. Show the selected date’s actual work below the grid. A checked exercise without set logs is labelled “Checked off”. A dash means time is unavailable. Use 160 ms color and content transitions, theme colors, 20 dp gutters and quiet dividers.

Today hides workout variant letters in display names. Keep estimated time where available. Pair a 3 dp rounded progress line with a compact checked / total count on the same row. Use theme outline and primary colors, with no card or explanatory copy. Exercise rows still open instructions. Menu holds the weekly routine and history. Setup questions live in Fitness Profile and the existing starting flow.

- Keep Today, Food, Category and Timer. Category pairs Menu with a search field. Use two compact three-column grids with short labels, falling back to two columns for narrow layouts or larger text. Use the 12 dedicated category images, including Barbells. Keep future thumbnails and motion assets keyed by category name or exercise ID. Fade between grid and results over 160 ms. Back restores the previous view. Use the local date for Today. Calendar selection replaces the body in place. Keep history and future targets read-only. Today and the previous seven dates show available weekly targets with thumbnails and guide links. A check mutes and strikes through the exercise name and updates checklist progress. Unchecking reverses this. Keep actual set entry in Workout log, with separate set progress and completion based on recorded sets. Preserve rest and pending days.
- Present missing health questions one at a time. Keep health checks in Fitness Profile. Omit equipment and scheduling controls. Pair safety color with clear written instructions.
- Keep the main Category grids unchanged. Pair result tiles in two equal columns with 20 dp gutters. Fit the approved illustrations on contrasting neutral surfaces. Wrap exercise names without truncation and align paired captions. Keep workout rows compact.
- Use the exercise name in the Back header. Lead with the full-resolution approved PNG, then Muscles worked, equipment and any workout target. Use dedicated muscle WebPs, never exercise demonstrations. Fit whole cards across the available width, with a range indicator and horizontal snapping for overflow. Label primary and supporting muscles and open location and function in a bottom sheet. Show a short location caption on each card. Omit difficulty from results, detail and alternatives. Use sage numbered Before you start instructions with inline safety guidance. Keep the Common mistakes disclosure. Pair each red cross with a green check and separate pairs with fine rules. Show Alternative exercises in a horizontal row only when available. Retain records. Keep form text for guided training and sources for internal review only. The media slot supports a future looping player with slow motion and fullscreen. Keep stills free of playback controls.
- Keep manual inputs separate from suggested reps and past loads. Use the shared rest clock on Today and Timer. Countdown expiry never logs a set or advances the workout. Confirm an explicit request for a new weekly plan. Profile edits save automatically.

The date has a 48 dp minimum tap height. Open a rounded calendar sheet with one month, local week order, quiet weekday labels and two outline arrows. Fill the selected day and outline today when different. Use the full day cell as the tap target. Selecting closes the sheet. Back, swipe down or tap outside cancels browsing. Show a compact Today action next to the header date only when away from today.

Menu uses matching 60 dp minimum rows with trailing chevrons for Fitness Profile and Appearance. Keep the Light and Dark radio controls on the dedicated Appearance screen.

### Compact setup choices

Follow [Fitness visual guidelines](FITNESS_VISUALS.md) for every fitness image and animation. Use the approved local WebPs in Category, weekly plans and exercise rows. Fit without cropping on rounded theme surfaces. Lift dark thumbnail backgrounds to keep equipment visible. No animations approved.

Fitness Profile uses the same controls in vertically scrolling sections below a fixed Back header. Show “Not set” in empty measurement rows and above unanswered choice groups. On Today use one compact setup action when a weekly plan is unavailable.

Goals and locations use text-sized outlined choices with the page background, 14/20 regular labels, 12 dp horizontal padding and 36 dp default visible height. Wrap onto another row as needed. Retain at least 48 dp touch targets, clear selected colors and the approved About You layout.


Use a heading and question on each of the four pages. Keep the existing measurement wheel and explicit Set action. Age, height and weight share About You. On Your Goals, place the choices directly under “What do you want to achieve?” without a second heading or hint. Each muscle is a full-width checkbox row with a 56 dp dedicated anatomical image on the left and an outlined plus on the right that fills and turns into a check when selected. Keep the accessible checkbox role on the entire row. Apply ivory shading and orange highlights only to these thumbnails. Keep the existing atlas masks. Use single-select radio rows for experience with a short description and live weekly frequency on the selected row. Omit muscle summaries after selection. Keep Coach clear of the last control when scrolled to the bottom.

## Gym program upgrade

Use the existing Today checklist, Weekly Plan calendar, exercise guide, shared theme and Timer. Keep Food as a placeholder tab. Show all seven weekdays, shortening labels on narrow screens. Use a check for completed days, a ring for ongoing or partial work, a dumbbell for scheduled training and a moon for recovery. Pair icons with accessible status and show the selected workout's details. Keep the starting week choice separate from the read-only set preview. Label seconds, reps per side or leg and rest explicitly. List timing goals separately from any estimate and explain why starts are blocked. Show actual estimated minutes and completion status only where a complete workout exists. Keep rest and recovery labels short. Use a generic mark for exercises without approved thumbnails and show an image-pending state in their guides. Use the shared confirmation dialog for workout swaps and skipped sets.
