# Top Shelf Layout Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a third home layout, Top shelf (`layout=shelf`): a big shelf showing the focused app above one row of apps, with a stronger focus grow.

**Architecture:** `shelf` is a new value of `Config.LAYOUT`. Every existing `"grid".equals(cfg.get(Config.LAYOUT))` check already treats non-grid as rows, so rows code is reused unchanged. A new `Shelf` view sits in `Home`'s column where the library `Hero` sits, is fed the focused app on each tile focus, and gives way to `Hero` when the library has titles.

**Tech Stack:** Plain Java 8 + Android framework views, compiled against android-25 by `launcher/build.sh`. Host tests are `main()`-based classes in `launcher/tests/`, run by `.github/workflows/validate.yml`.

**Spec:** `docs/superpowers/specs/2026-12-20-top-shelf-layout-design.md`

## Global Constraints

- No new dependencies, permissions or network access.
- Only android.* APIs present in API 25 (build fails otherwise); java.* limited to JDK 8 (`--release 8`).
- No blur, parallax or shine effects.
- No Apple logo, fonts or icons.
- Rows and Grid layouts behave exactly as before.
- Focus grow: 1.14 in shelf layout, 1.08 otherwise (`Tile.FOCUS_SCALE`).
- The ring keeps using the accent colour (owner picks White under Options › Accent for the mockup look).
- Shelf banner is never drawn larger than 2× its intrinsic size.

## Review Focus

1. **App without a banner** (only an icon, e.g. Appstore): shelf shows the icon, not an empty box. Test in Task 2 (`fit` with icon size).
2. **Background mode not adaptive** (black, image): shelf still gets the app's colour, because colour is today only computed in adaptive modes. Covered by Task 3 Step 2 and its manual check.
3. **Focus on an input tile or the Options/Settings chips**: shelf keeps showing the last app, no flicker to empty. Manual check in Task 3.
4. **Library has titles, then they are removed**: Hero hides, Shelf reappears in its place. Manual check in Task 3.
5. **Switching layout in Options while home is open**: shelf appears/disappears on return without a restart (`apply()` path). Manual check in Task 3.

---

### Task 1: `shelf` layout choice and focus grow

**Files:**
- Modify: `launcher/src/tv/dumbtv/home/Config.java:80-82`
- Modify: `launcher/src/tv/dumbtv/home/Tile.java:18,103-106`
- Test: `launcher/tests/ConfigTest.java`

**Interfaces:**
- Produces: `Config.LAYOUT` values `{"rows", "grid", "shelf"}`, names `{"Rows", "Grid", "Top shelf"}`. Options picks it up automatically (it cycles `Choice.values`).
- Produces: `static boolean Config.shelf(Config cfg)` → `"shelf".equals(cfg.get(LAYOUT))`.

- [ ] **Step 1: Add failing checks at the end of `ConfigTest.main`**

```java
check(Arrays.asList(Config.LAYOUT.values).contains("shelf"), "layout offers shelf");
check("Top shelf".equals(Config.LAYOUT.name("shelf")), "shelf is named Top shelf");
check("rows".equals(Config.LAYOUT.fallback), "rows stays the default");
```

- [ ] **Step 2: Run, expect `AssertionError: layout offers shelf`**

```bash
cd launcher && rm -rf /private/tmp/claude-501/s/398170650172/scratchpad/cfg && javac --release 8 -Xlint:all -Werror -d /private/tmp/claude-501/s/398170650172/scratchpad/cfg tests/stubs/android/*/*.java src/tv/dumbtv/home/Config.java tests/ConfigTest.java && java -cp /private/tmp/claude-501/s/398170650172/scratchpad/cfg tv.dumbtv.home.ConfigTest
```

- [ ] **Step 3: Add `shelf`/"Top shelf" to `Config.LAYOUT` and `Config.shelf(Config)`**

- [ ] **Step 4: In `Tile`, replace the constant with a per-tile `focusScale` field set in the constructor: `Config.shelf(Config.get(c)) ? 1.14f : 1.08f`; use it in `onFocusChanged`.**

- [ ] **Step 5: Re-run Step 2's command, expect no output and exit 0. Then `./launcher/build.sh`, expect `dumbtv-home.apk` built.**

- [ ] **Step 6: Commit** — `feat(launcher): Top shelf layout choice and larger focus grow`

---

### Task 2: `Shelf` view

**Files:**
- Create: `launcher/src/tv/dumbtv/home/Shelf.java`
- Create: `launcher/tests/ShelfTest.java`
- Modify: `.github/workflows/validate.yml` (add ShelfTest next to FocusColorTest, same `$jar` classpath pattern)

**Interfaces:**
- Produces: `final class Shelf extends View`
  - `Shelf(Context c)`
  - `void show(Item it)` — sets colour (`it.backgroundColor`, or `FocusColor.FALLBACK` while 0), art (`it.banner`, else `it.icon`), name (`it.label`); 250 ms cross-fade from the previous app; `null` is ignored (keeps last).
  - `void refresh(Item it)` — redraw if `it` is the item shown (colour arrived later).
  - `static int[] fit(int artW, int artH, int boxW, int boxH)` → `{w, h}`: largest size keeping aspect ratio that fits `boxW×boxH` and is at most `2×artW` by `2×artH`; `{0,0}` for any non-positive input.
- Drawing (`onDraw`, one pass, no child views): flat colour fill, rounded corners `Ui.dp(14)` like `Hero`; art on the right half, `fit` into right 50% width × 80% height, vertically centred; name on the left, `Ui.LIGHT`, ~40sp, colour `Ui.ink(color)`, left padding 56dp, ellipsized to the left half.

- [ ] **Step 1: Write `ShelfTest` with these checks**

```java
check(Arrays.equals(Shelf.fit(320, 180, 900, 500), new int[] {640, 360}), "banner capped at 2x");
check(Arrays.equals(Shelf.fit(1280, 720, 900, 500), new int[] {888, 500}), "big art fits the box height");
check(Arrays.equals(Shelf.fit(192, 192, 900, 500), new int[] {384, 384}), "square icon capped at 2x");
check(Arrays.equals(Shelf.fit(0, 180, 900, 500), new int[] {0, 0}), "missing art draws nothing");
```

- [ ] **Step 2: Run, expect compile failure (`Shelf` missing)**

```bash
jar=$(ls ${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}/platforms/android-25/android.jar); d=/private/tmp/claude-501/s/398170650172/scratchpad/shelf; rm -rf $d; javac -d $d -cp "$jar" launcher/src/tv/dumbtv/home/{Shelf,FocusColor,Ui,Item,Config,Library,Recent}.java launcher/tests/ShelfTest.java && java -cp "$d:$jar" tv.dumbtv.home.ShelfTest
```
(Add any further source file javac names as missing; keep the same list in validate.yml.)

- [ ] **Step 3: Implement `Shelf` per the Interfaces block.** Cross-fade: keep previous colour/art/name, animate a `float mix` 0→1 with `ValueAnimator`, skip animation when `animator_duration_scale` is 0 (as `Home.focusBackground` does).

- [ ] **Step 4: Re-run Step 2, expect exit 0. Run `./launcher/build.sh`, expect success.**

- [ ] **Step 5: Commit** — `feat(launcher): Shelf view for the top shelf layout`

---

### Task 3: Wire the shelf into `Home`

**Files:**
- Modify: `launcher/src/tv/dumbtv/home/Home.java` — `build()` (~790-800), `apply()` (~912), `loadLibrary()` (~972), tile focus listener in `render()` (~1035), `focusBackground()` (~1140)

**Interfaces:**
- Consumes: `Config.shelf(Config)` (Task 1); `Shelf(Context)`, `show(Item)`, `refresh(Item)` (Task 2).

- [ ] **Step 1: `build()`** — create `shelf = new Shelf(this)` and add it to `column` right after `hero`, `MATCH` width, same 56dp side margins, height `Math.round(screenHeight * 0.55f)` where `screenHeight = getResources().getDisplayMetrics().heightPixels`. Not focusable.

- [ ] **Step 2: Colour without adaptive mode** — move the `colorRequested` block out of `focusBackground` into `private void requestColor(Item it)`, called from `focusBackground` *before* its early return. Its UI-thread callback calls both `focusBackground(it)` (when still focused, as now) and `shelf.refresh(it)`.

- [ ] **Step 3: Visibility** — in `apply()` and at the end of `loadLibrary()`'s UI post: `shelf.setVisibility(Config.shelf(cfg) && !heroShown() ? VISIBLE : GONE)`. In shelf mode also shrink the head: clock 28sp instead of 52sp, column top padding 24dp; restore 52sp/40dp (or the existing hero 26dp rule) otherwise.

- [ ] **Step 4: Feed it** — in the tile focus listener in `render()`, when `Catalog.isApp(tile.kind)` call `shelf.show(tile.item)`. Inputs and chips don't call it (shelf keeps the last app). In `onResume` path where focus is restored, call `shelf.show(focusedItem())` if non-null so the shelf is never blank on return home.

- [ ] **Step 5: Build and install on the TV (or a Fire TV emulator)**

```bash
./launcher/install.sh --build
```
Expect "installed" and HOME switched. Then set `layout=shelf` via Options › Layout.

- [ ] **Step 6: Manual check, each line must hold**
  - Shelf fills top ~55%; one apps row and the Inputs row below; small clock and chips top.
  - Moving along apps: shelf colour/banner/name cross-fade, no visible stutter.
  - Background › Black: shelf still shows each app's colour (Review Focus 2).
  - Focus an input or Options: shelf keeps the last app (Review Focus 3).
  - App with icon only: icon drawn, not stretched past 2× (Review Focus 1).
  - `./scripts/library.sh` with one title → Hero replaces Shelf; remove the folder → Shelf returns (Review Focus 4).
  - Options › Layout → Rows → back to home: no shelf, original clock size; back to Top shelf: shelf returns without restart (Review Focus 5).
  - Child lock on: chips hidden, shelf still follows focus.

- [ ] **Step 7: Commit** — `feat(launcher): top shelf layout on the home screen`

---

### Task 4: Docs

**Files:**
- Modify: `launcher/README.md` — Options table `Layout` row: "rows, a grid that wraps to as many columns as fit, or Top shelf: a large panel with the focused app's colour, banner and name above one row of apps (library titles take the panel when there are any)"; settings-file block: comment above `layout=rows` becomes `# rows grid shelf`.

- [ ] **Step 1: Edit README as above.**
- [ ] **Step 2: Commit** — `docs(launcher): Top shelf layout`
