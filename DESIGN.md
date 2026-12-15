# BlueDeck design system (v3, all screens redesigned)

Direction: **inspired by** the Tesla mobile app's calm, dark, content-first layout. Not a copy:
no Tesla assets, wordmarks or screen-for-screen replicas. Hyundai identity comes from the car
itself (real renders, real paint and interior) and our own icon use, not from a brand-color wash.

Surface mode: Operate. A person checks the car and sends commands, usually in seconds, often
one-handed, sometimes in sunlight. Every screen answers "what is the car doing and how fresh
is that" first, then "what can I do".

## Patterns borrowed from the references

1. **Near-black neutral canvas.** No tint. Cards are one tone lighter, no borders, no shadows.
2. **The car is the hero.** Large, centered, uncropped. Charge cable is a thin gradient line.
   No text sits on the car.
3. **Header = name, one glyph, one state line.** Name large; below it battery glyph and range
   in gray; below that one state word ("Parked", "Charging").
4. **Quick actions are a row of four monochrome icons.** Active = brighter, not a colored fill.
5. **Navigation is a plain list.** Icon, title, gray subtitle, chevron. No dividers.
6. **Cards only where a control lives** (charge limit). Nothing else gets a card.
7. **Climate = top-down car + bottom sheet** (grab handle, "Interior . Exterior" line, large
   light-weight temperature with chevrons, power left, mode right, then outlined buttons).
8. **Outlined buttons** with centered label. One filled button per screen at most.
9. **Location = full-bleed map**, dark pill label, dark square map buttons, controls in a sheet.
10. **Settings = flat rows**: title, gray subtitle, trailing chevron, toggle or plus.

## Tokens

### Color

The accent is **neutral**: white in dark theme, near-black in light theme. Hue is reserved for
meaning. This removes the clash between a blue toggle and the blue vent glow that draft v1 had.

| Role | Dark | Light | Use |
|---|---|---|---|
| background | `#0F1012` | `#F4F5F7` | canvas |
| surface | `#0F1012` | `#F4F5F7` | same as background (Material base) |
| surfaceContainer | `#17181B` | `#FFFFFF` | sheets, grouped areas |
| surfaceContainerHighest | `#1F2023` | `#FFFFFF` | cards (Material's default card color) |
| surfaceVariant | `#212226` | `#E9EAED` | pressed, nested |
| outline | `#72757D` | `#767A82` | button and field edges (3.9:1 and 4.0:1) |
| onSurface | `#F2F3F5` | `#15161A` | titles, numbers |
| onSurfaceVariant | `#9A9DA4` | `#5E6168` | subtitles, inactive icons (7.0:1, 5.7:1) |
| accent | `#F2F3F5` | `#15161A` | selected, toggle on, links, primary filled button |
| charging | `#2FD27F` | `#0B7A4B` | cable, slider fill, charging state |
| heat | `#FF8A3D` | `#A84E00` | seat and wheel heat |
| vent | `#5BB8FF` | `#0A6EA8` | seat vent |
| attention | `#F2F3F5` | `#15161A` | open doors, hood, trunk, unlocked: full-strength text and icon, no hue |
| error | `#FF4D6D` | `#B3261E` | failures, low tire pressure |

All meaning colors are 4.9:1 or better against their surface in both themes (checked).

**Separation rule.** Two meaning colors that can share a screen must be 55 degrees apart in hue,
or differ by a second cue (icon or text). Resulting pairs: heat 24, charging 149, vent 206,
attention has no hue, so it can never clash. Error (349) is 35 from heat, so error always carries an icon
and the word ("Low", "Failed"); it is never shown as a bare colored glow.

**Only exceptions are colored.** A closed, locked, idle car is monochrome.

**Dynamic Color** (Settings toggle, off by default) may recolor surfaces and the accent only.
The six meaning colors above never follow the wallpaper.

### Type (Material 3 scale, Roboto)

Map text to roles; never hand-pick a size per screen. Tabular numerals on every changing number.

| Use | Role | Size / weight |
|---|---|---|
| Vehicle name | headlineMedium | 28 / 600 |
| Row title | titleLarge | 22 / 500 (20 allowed in dense lists) |
| Body | bodyLarge | 16 / 400 |
| Subtitle, state line | bodyMedium | 14 / 400, onSurfaceVariant |
| Caption, units, "psi" | labelMedium | 12 / 500 (no smaller; 11 is not used) |
| Climate temperature | displayMedium | 52 / 300 |

All sizes in sp; layouts must hold at font scale 1.3 without clipping.

### Shape and space

4dp grid. Screen margin 20dp. Row min height 64dp. Card radius 12dp, button radius 8dp.
No shadows; tone separates surfaces. Touch targets 48dp minimum with 8dp between them.

### Motion

150ms fades for state changes, spring on sheet drag, cable shimmer while charging. When the
system "Remove animations" setting is on: instant cuts, no shimmer. Predictive Back is enabled.

## States (new in v2, required on every data screen)

Hyundai data is cached unless the car is woken, so freshness is part of the UI.

- **Freshness:** the header state line carries age after "Parked": "Parked . updated 4 min ago".
  Older than 30 min turns the age into onSurfaceVariant with a small refresh icon button.
  A live refresh (wakes the car, costs 12V) is always behind a confirm.
- **Loading:** skeleton shapes (gray blocks) for header and rows; never a blank screen or a
  spinner over content. Pull to refresh = cached refresh only.
- **Command in progress:** the tapped control shows a progress ring and is disabled; a snackbar
  appears on result. Success is quiet (state changes), failure is a snackbar with a Retry action
  and the reason in plain words.
- **Offline / API error:** keep the last known state visible and dim it; one inline banner at
  the top: "No connection. Showing data from 4 min ago." Controls are disabled, not hidden.
- **Empty:** features the car lacks (no remote start, no charge port) are removed, not grayed.
- **Destructive or security actions** (unlock, remote start, valet): confirm dialog with the
  action named in the button ("Unlock", not "OK").

## Accessibility rules

- Icon-only quick actions get a contentDescription and a stateDescription ("Doors, locked"),
  48dp targets, and a label tooltip on long-press.
- Every tappable row sets `Role.Button`; toggles use `toggleable`.
- Anything shown only as color on the car (glow, highlight) is also in a text line and in the
  screen reader description.
- Screens hold at font scale 1.3 and display size large; test in dark and light.

## Layout and adaptivity

- Compact width (phones): single column as in the references.
- Medium/expanded width and landscape: hero car left (max 480dp), content right; never a
  stretched phone layout. Use window size classes.
- Keyboard: every screen with a text field applies IME insets.
- Edge-to-edge with system bar insets (already in place).

## Components (build once)

`VehicleHeader`, `HeroCar` (exists), `QuickActionRow`, `NavRow`, `InlineCard`, `OutlinedAction`,
`ChargeSlider`, `StateGlyph` (battery), `BottomSheet`, `StatusPill`, `FreshnessLine`,
`StaleBanner`, `MapScaffold`, `SettingsRow`, `Skeleton`. All colors come from theme tokens; no
raw hex in screens. Heat/vent/attention/charging are defined once, in `BlueDeckDynamicColors`.

## Patterns as built (v3)

**Color is a signal, not decoration.** Neutral text and icons are the default. Color appears only for:
- `AttentionColor` (no hue: full-strength text and icon, with the wording carrying the meaning): something needs a look (open or unlocked door, low washer fluid, missing phone requirement). Open panels on the top-down car get a white tint.
- `ErrorRed`: a fault (low tire pressure, battery 10% or less, low fuel, connection or diagnostics error).
- `ChargingGreen`: the car is charging right now.
- `HeatColor` / `VentColor`: seat and wheel heat or ventilation that is running.
Healthy, ready, installed, connected and synced states stay neutral. Never use green for "OK".

**Screen anatomy.** Top bar with the screen name, then a `headlineMedium` line that states the state
("All good", "Parked", "Key is set up", "Not connected"), then `FreshnessLine` where data has an age,
then content. Content is flat rows (icon, label, value) separated by `outlineVariant` hairlines, grouped
under a `titleMedium` heading (`SettingsSection`). A tonal card (`ControlSection`) is used only where a
control lives, such as a stepper or slider. Never nest cards.

**Rows and icons.** One icon per meaning, from the filled Material set, 22dp, tinted
`onSurfaceVariant` unless the value is a signal. No generic Info icon on a row; pick one that names the thing.
Minimum row height 52 to 56dp. Tappable rows set `Role.Button` (or `Role.RadioButton` in pickers).
Numbers use tabular figures. The steering wheel is `SteeringWheelIcon`.

**Actions.** `ActionButton`: full width, 56dp minimum, 8dp corners. Filled for the one recommended
action per section, outlined for the rest. Loading shows a spinner in the button, not a separate overlay.

**Command tiles** (Controls): equal-height tiles showing the live state, tap to run, confirm only when
the action is risky (unlock). **Limit sliders** (EV charging): thin green track, round thumb, snap to
steps of 10, an apply button appears only when the value changed. **Plug-in cable** (`HeroCar`): the cable
draws in over about 1.1s when plugged and pulses only while charging; both honor the system animator scale.

**Width.** Content columns cap at 560dp (debug 720dp, Climate sheet 640dp, biometric 480dp) and center on
wider windows. Location uses a side-by-side map and panel in landscape. Lists use `LazyColumn`.

**Map.** OpenStreetMap through osmdroid, tiles flattened to greys (inverted in dark theme). An offline
chip appears over the map when the device has no internet. The panel shows "Facing <direction>" from the
car's last heading when the car reports one.

**Retired.** The classic Dashboard is gone. Remote or climate start settings live under Home, More.

## Screen map and order

1. Tokens and shared components (`Theme.kt`, `Type.kt`, components above).
2. Home (rework of HomeV2).
3. Climate (rework of ClimateV2).
4. Controls, EV Charging, Status (top-down stays), Location (adds the map).
5. Schedules and Presets.
6. Rarely used: Settings, Digital Key, OBD, Login, Valet, Profiles.
7. Classic Dashboard retired (done).

## Open items

- Map: OpenStreetMap via osmdroid (no Google key).
- Dashcam/Sentry screen in the reference has no BlueDeck equivalent. Skipped.
- 3D car deferred; first try a 36-frame drag-to-rotate hero after the redesign.
- Walk-away lock retry: separate release.
