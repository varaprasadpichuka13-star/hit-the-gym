# Fitness still library

[Contact sheet](contact-sheet.png) · [Mobile comparison](mobile-check.png) · [Catalogue](catalogue.csv) · [Visual rules](../FITNESS_VISUALS.md)

The CSV lists the category or exercise path and display name in sheet order. Append the path to the appropriate folder and add the extension. Exercise names and IDs come from Exercise.kt. Category filenames use the lower-case Category.kt names.

| Folder | Contents |
| --- | --- |
| masters | Original transparent PNGs, 1254 px square for new renders and 1024 px square for the three approved samples |
| png | Transparent 1024 px square PNGs |
| webp | Transparent 288 px square thumbnails, 520,760 bytes total |

## Review notes

Chest, Machines and Machine chest press reuse the approved files. All other subjects use the built-in ImageGen tool with approved reference images. The bodyweight category uses an unhighlighted high plank to represent equipment-free training. Walking shows the quadriceps as a visible example of leg activity. Shoulder rolls show the elevated phase. The standing band row uses an overhead view to separate the two bands.

The mobile comparison shows each decoded WebP twice in a 72 × 64 baseline slot, light then dark. Thin lines, dark equipment and smaller red regions lose detail. Use the labelled sheet to distinguish static movement phases. The renders are individual stills, so facial detail and muscle definition vary slightly. File checks cover full-resolution alpha and edges. Human-form and equipment review was visual at preview scale. No phone test, medical sign-off or mechanical validation.

## Reference material

Use the [original sample references](../FITNESS_VISUALS.md) alongside [Kenhub's musculoskeletal overview](https://www.kenhub.com/en/library/anatomy/the-musculoskeletal-system) and [quadriceps anatomy](https://www.kenhub.com/en/library/anatomy/the-quadriceps-femoris-muscle). The [ACE library](https://www.acefitness.org/resources/everyone/exercise-library/) and [NHS strength exercises](https://www.nhs.uk/live-well/exercise/strength-exercises/) supplement the local exercise cues. [Life Fitness pulldown and low row](https://www.lifefitness.com/en-us/catalog/cybex/cybex-products/cybex-ion-series-lat-pulldown-low-row) provides an equipment reference. No manufacturer endorsement is implied.

## Current anatomical library · 27 December 2026

The original comparison sheets above predate the updated pulldown, band row and Romanian deadlift. The current masters and exports for these demonstrations use the same exercise IDs. The 20 dedicated muscles have matching names in masters/muscles, png/muscles and webp/muscles. Android packages the 640 px alpha WebPs with a muscle_ prefix. The side views locate the hips over clothing. Deep structures use a simplified projection. The pictures show locations, not exact anatomical boundaries. [Generation prompts](MUSCLE_PROMPTS.md) and [exercise audit](../android/EVIDENCE.md).
