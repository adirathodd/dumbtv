# Top shelf layout — design

## Intent
The owner wants dumbtv home to look and feel like the Apple TV home screen: a big
featured area on top that follows the focused app, one row of apps under it, and a
"grow + white ring" focus. Picked from mockups: layout A (top shelf), focus effect 1.

## Goals
- Options › Layout gains a third choice, **Top shelf** (`layout=shelf` in `home.conf`).
- Top ~55% of the screen is the shelf: the focused app's colour as a flat field, its
  banner large on the right (crisp, not stretched past ~2× its size), its name on the left.
- Library titles, when the owner has any, take the shelf instead (the existing `Hero`).
- Apps in one horizontal row below the shelf; the Inputs row stays below it as today.
- Clock and Options/Settings chips stay at the top, smaller, so the shelf leads.
- Focus in this layout: tiles grow ~14% (today 8%) with the white accent ring.

## Non-goals
- No change to Rows or Grid, or to any other setting's behaviour.
- No app-supplied "top shelf" content (Fire TV apps have no such API).
- No blur, parallax or shine effects (cost on 1.4 GB TVs; blur needs API 31).

## Anti-goals
- A blurry, upscaled banner filling the screen.
- Anything that adds a library, a permission or network access.
- Stutter when moving along the row on a Fire OS 6 TV.

## Constraints
- Plain Java views, compiled against android-25 (`launcher/build.sh`). No new dependencies.
- Apple's logo, fonts and icons are not used.
- Child lock, Move mode, All apps, Home position and Afterglow keep working in this layout.

## Approaches
1. **New layout choice (picked).** Adds `shelf` to `Config.LAYOUT`. Every `"grid".equals(...)`
   check already treats anything else as rows, so the row code is reused; the new part is the
   shelf view at the top of the column and the focus scale. Other users are unaffected.
2. Replace the home screen. Less code to keep, but removes Rows/Grid for everyone. Rejected.
3. Settings only (bottom position + adaptive background + library banner). No code, but no
   real shelf and no restyle. Rejected as the end state; fine as a stop-gap.

## How (decided)
- `Config.LAYOUT`: add `shelf` / "Top shelf".
- New `Shelf` view (in the style of `Hero`): colour from `FocusColor` (already computed per
  item by `Home.focusBackground`), banner drawn large on the right, app name on the left,
  short cross-fade when focus moves. Fed from `Home` on each app tile focus change.
- `Home.build()`: in shelf mode the shelf sits under the head, sized to ~55% of screen height;
  the `Hero` replaces it when it has library entries.
- `Tile`: focus scale 1.14 in shelf mode, 1.08 otherwise.
- README: one row in the Options table and the `layout=` line.

## Left to the builder
- Exact shelf height, text sizes and fade timing (tune on a TV).
- Whether a focused input tile shows its name on the shelf or leaves the last app shown.
- Unit test for the new `Config` choice, next to `ConfigTest`.
