---
paths:
  - "app/src/main/java/com/rishi/habits/ui/**"
  - "app/src/main/res/values/strings.xml"
  - "app/src/main/res/drawable/**"
---

# UI rules (unslop for Compose)
Adapted from unslop by Damir Sokolovsky (@heydamir), CC BY 4.0. Keep this credit.
Goal: no AI-looking UI. Quiet chrome; color and craft only in 1-2 content moments.

## Direction (DRAFT until owner confirms)
- Product: private offline habit tracker for one student's daily habits and streaks
- Character: stark, steady, a little dry
- World: chalk tally marks on a dark slate
- Moments: the streak figure and the history calendar
- Signature: a done day is a tick, on the done button and in the calendar

## Process for any look change
1. Audit the screen against these rules, one line per problem with its file
2. Many problems: full passes. A few: fix only those. None: say so, max 3 tweaks
3. Show audit and plan, wait for owner OK before editing
4. Passes in order, only on the screen the task names: spacing, color, icons, copy, type, layout, details, motion
5. Re-check, then report a few lines per pass

## Spacing
- 4dp grid. Equal things get equal sizes. Gaps inside a group smaller than between groups
- Screen side padding 16-24dp, card padding 16-20dp, touch targets at least 48dp
- List rows 56dp (one line) or 72dp (two lines). One row height and gap per list

## Color
- Theme.kt: dynamicColor = false. Build light and dark ColorScheme from the graphite ramp
- Dark: background #141415, deepest #0f0f10, card #19191b, raised #232325; text #ededed, secondary #a1a1a6, muted #85858b
- Light: background #fafafa, card #ffffff, raised #f4f4f5; text #171717, secondary #525252, muted #737373
- Hairlines (outlineVariant) = primary text at 8% alpha. Surfaces stay neutral: tonalElevation 0, no surfaceTint
- One accent (orange): #FF7A00 dark, #C2410C light. Text on dark accent = #141415 (7.05:1). Only primary action, selection, done marks, one key figure
- On dark, the primary button can be #ededed with dark text
- Owner approved (M2): one colour per habit from HabitPalette, with a dark and a light shade picked from the theme. Orange #FF7A00/#C2410C, yellow #FFF01F/#876400, green #0FFF50/#15803D, cyan #00E5FF/#007A92, red #FF5252/#C40C2E, pink #FF2BD6/#C4006B (dark/light). Text use >= 4.5:1, icons >= 3:1 on that theme's surfaces (tested)
- Semantic colors only for meaning: positive #4cc38a / #16a34a, error #e5484d / #dc2626 (dark / light)
- Never: hue gradients, gradient text, glows, colored shadows, blobs, neon borders. Dark depth = surface step + hairline

## Icons
- One Material Symbols style (Outlined) as vector drawables via Android Studio Vector Asset. No icon library without asking
- 24dp, 20dp in dense rows. Tint = secondary or muted text color, never their own color, except the per-habit colour
- Same icon box width in every row, 8-12dp gap to the label
- No emoji anywhere in the UI, including fire streaks and sparkles

## Copy
- Sentence case. No exclamation marks. No period on labels, buttons or titles
- No greeting headline. The Today screen title is the date, like "Tue 1 Dec"
- Short labels: "Add habit". A change names its baseline: "+2 vs last week"
- No hype words, no unverified claims, no PRO/New/Beta badges. Mock data looks real

## Type
- Draft: IBM Plex Sans, plus IBM Plex Mono for figures (free, OFL, TTF in res/font, ask first). Until then Roboto
- Weights 400 and 500, 600 rarely. Hierarchy from size and color. No uppercase tracked labels, no italic emphasis
- Sizes (sp): meta 12, secondary 14, body 16, titles 22-28, big figures 32-40
- Numbers: fontFeatureSettings = "tnum", one format everywhere. Letter spacing 0 below 16sp

## Layout and details
- Keep MVP screens and their order. One primary action per screen
- Radius (dp): tags 4-6, buttons/inputs/rows 8-10, cards 12-16, sheets 16-20. Inner = outer - padding, min 4. Buttons are not full pills
- Streak = label, big figure, "best 31". No sparklines, icons or decoration added
- Owner approved (M3): History streak block shows the Material Symbols local_fire_department icon above the figure, outer flame in orange (#FF7A00 / #C2410C), inner flame in yellow (#FFF01F / #876400), same for every habit; the figure is solid orange too. Fire and figure are muted grey at 0. One gentle flicker loop on the fire only (graphicsLayer scale 1.0-1.06 + alpha, 1200ms), off when system animations are off. Nowhere else
- Owner approved (M3.1): each Today row is a card (r12) with a streak badge top-right above the done button: the M3 two-layer fire at 16dp (same colours, no animation) and the current streak figure 14sp tnum weight 500 in fire orange, both muted grey at 0. Below the name a heatmap of the current calendar month, Monday first, 4-6 rows, with a narrow weekday letter row above it (12sp, muted): 12dp cells, 4dp gap, r4; done = habit shade (>= 3:1 on card), due not done (past and today) = faint grey (#3A3A3D / #D4D4D8), future due = 1dp faint grey outline, unscheduled day of a Some days habit = thin X in muted grey, cells before the 1st or before the habit's first day = a small 4dp faint-grey dot (same grey as due), cells after the month's last day = empty; the month label ("Dec 2026", sentence case, 12sp muted) sits above the letters. No intensity, labels beyond the letters, or motion. Rows grow past 56/72dp for this. Nowhere else
- Owner approved (M3.1 completion ring): on each Today card, right of the heatmap and centred on it, one static ring 72dp, 6dp stroke, round caps: arc in the habit shade (>= 3:1 on card and track) for done/live since the habit started, rest a faint grey track (#3A3A3D / #D4D4D8); inside "60%" 16sp weight 500 tnum in primary text and "3/5" 12sp tnum muted under it; "0%" and "0/0" with no arc when nothing counts yet. No other rings or bars, no colour change by value, no motion. Nowhere else
- Owner approved (M3.2 selection): long-press a Today card to select it. A selected card = raised surface (#232325 / #f4f4f5) + 1dp hairline, its habit icon swapped for a tick in the accent; done buttons inactive at 38% alpha. The title row becomes close, "N selected", bin (icons muted). Delete asks "Delete N habits?" and says their history goes too. Nowhere else
- Owner approved (M3.2 reorder): long-press and drag a Today card to move it. The lifted card = raised surface + 1dp hairline above the others, no shadow and no scale, moved by graphicsLayer translationY; other cards slide to their new place in 180ms with the one easing. Nowhere else
- Owner approved (M4 menu): Today title row ends in one 3-dot icon (muted) opening a menu with "Add habit" and "Settings". Menu = raised surface + 1dp hairline, r8, no shadow, 160-220ms fade. The empty state keeps its Add habit button. Nowhere else
- Owner approved (M4 settings): one scrolling list, rows 56dp, Theme / Week starts on / Day ends are rows with the current value on the right that open a dropdown menu (raised surface + 1dp hairline, r8, no shadow, selected item in the accent), haptics switch in the accent when on, hairline between groups only, no icons on rows. Nowhere else
- Owner approved (M5 reminders): Settings has a Reminders group: a Daily reminder switch; when on, the time in the phone's format and two horizontal ruler strips (hours 00-23, minutes in 5s) on the background: numbers in a row over tick marks (major tick under each number in muted, minor ticks as 1dp hairlines), the centre number 24sp weight 500 tnum in the accent, others 16sp tnum muted, one 1dp centre line, swipe to move, snaps to the centre with the one easing, no shadow, glow, lens, gradient or edge fade. Then a Notifications row (On/Off on the right) and a two-line Reminders not arriving? row with a muted tip on where to tap. Nowhere else
- Calendar: accent only on done days, everything else in neutral steps
- Active state = small surface step + hairline. Pressed and focus states visible, inside the palette
- No illustrations or generated images in MVP. Empty state = one line of text + the add button

## Motion
- One easing: tween(easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
- 120-180ms press and toggles, 160-220ms menus, 300-500ms sheets and entrances
- Animate only color, alpha and graphicsLayer scale/translation. No animateContentSize, no size or padding tweens
- No infinite or pulsing animation, no bouncy springs. Press scale 0.97
- At most one entrance per screen: fade plus 6-12dp rise

## Do not
- Rename the product, invent features or data, or replace removed decoration with new decoration
- Swap one trend for another: glass, grain, neon, bento grids
- Template check: if another habit app's name would fit the screen, push the direction harder
