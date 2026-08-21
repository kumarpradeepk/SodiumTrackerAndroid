---
version: alpha
name: Pinch Sodium Tracker
description: A calm, friendly Android sodium tracker led by Pinch, an expressive salt-shaker mascot. This file describes the Ocean Light reference direction shown in the attached Stitch images.
colors:
  primary: "#1668A8"
  primary-deep: "#0F5288"
  primary-soft: "#E1EDF6"
  on-primary: "#F7FBFE"
  page: "#EDF0F3"
  background: "#F6F8F9"
  surface: "#FFFFFF"
  surface-subtle: "#EFF2F4"
  dock: "rgba(255, 255, 255, 0.88)"
  text-primary: "#0F1E26"
  text-secondary: "#4E6270"
  text-muted: "#8FA1AC"
  outline: "rgba(15, 30, 38, 0.11)"
  coral: "#D96545"
  coral-soft: "#F8E6DE"
  amber: "#C08A1E"
  amber-ink: "#805800"
  amber-soft: "#F5EBD3"
  coral-ink: "#943A20"
  shaker: "#FDFDFB"
  shaker-line: "#DFE4E4"
  grain: "#CFD8DC"
  cap-hole: "#0C3A5C"
  pinch-ink: "#14242E"
typography:
  display-hero:
    fontFamily: Bricolage Grotesque
    fontSize: 46px
    fontWeight: 800
    lineHeight: 50px
    letterSpacing: -0.02em
  display-large:
    fontFamily: Bricolage Grotesque
    fontSize: 42px
    fontWeight: 800
    lineHeight: 46px
    letterSpacing: -0.02em
  headline-large:
    fontFamily: Bricolage Grotesque
    fontSize: 30px
    fontWeight: 700
    lineHeight: 35px
    letterSpacing: -0.015em
  headline-medium:
    fontFamily: Bricolage Grotesque
    fontSize: 24px
    fontWeight: 700
    lineHeight: 29px
  title:
    fontFamily: Bricolage Grotesque
    fontSize: 20px
    fontWeight: 700
    lineHeight: 25px
  body-large:
    fontFamily: Instrument Sans
    fontSize: 15px
    fontWeight: 400
    lineHeight: 21px
  body-medium:
    fontFamily: Instrument Sans
    fontSize: 13px
    fontWeight: 400
    lineHeight: 18px
  caption:
    fontFamily: Instrument Sans
    fontSize: 11px
    fontWeight: 400
    lineHeight: 15px
  label:
    fontFamily: Instrument Sans
    fontSize: 13px
    fontWeight: 700
    lineHeight: 16px
  kicker:
    fontFamily: Instrument Sans
    fontSize: 11px
    fontWeight: 700
    lineHeight: 14px
    letterSpacing: 0.1em
rounded:
  xs: 8px
  sm: 12px
  md: 18px
  lg: 24px
  xl: 30px
  pill: 999px
spacing:
  xxs: 4px
  xs: 8px
  sm: 12px
  md: 16px
  lg: 24px
  xl: 32px
  xxl: 48px
components:
  app-page:
    backgroundColor: "{colors.page}"
    textColor: "{colors.text-primary}"
  app-background:
    backgroundColor: "{colors.background}"
    textColor: "{colors.text-primary}"
  card:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.text-primary}"
    rounded: "{rounded.md}"
    padding: 24px
  card-subtle:
    backgroundColor: "{colors.surface-subtle}"
    textColor: "{colors.text-secondary}"
    rounded: "{rounded.md}"
    padding: 16px
  card-divider:
    backgroundColor: "{colors.outline}"
    height: 1px
  dock:
    backgroundColor: "{colors.dock}"
    textColor: "{colors.text-secondary}"
    rounded: "{rounded.lg}"
    height: 70px
    padding: 8px
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    typography: "{typography.label}"
    rounded: "{rounded.pill}"
    height: 56px
    padding: 16px
  button-primary-pressed:
    backgroundColor: "{colors.primary-deep}"
    textColor: "{colors.on-primary}"
    typography: "{typography.label}"
    rounded: "{rounded.pill}"
  button-secondary:
    backgroundColor: "{colors.primary-soft}"
    textColor: "{colors.primary}"
    typography: "{typography.label}"
    rounded: "{rounded.pill}"
    padding: 12px
  choice-selected:
    backgroundColor: "{colors.primary-soft}"
    textColor: "{colors.primary}"
    rounded: "{rounded.md}"
    padding: 16px
  body-secondary:
    textColor: "{colors.text-secondary}"
    typography: "{typography.body-large}"
  section-kicker:
    textColor: "{colors.text-muted}"
    typography: "{typography.kicker}"
  progress-track:
    backgroundColor: "{colors.grain}"
    rounded: "{rounded.pill}"
    height: 4px
  progress-fill:
    backgroundColor: "{colors.primary}"
    rounded: "{rounded.pill}"
    height: 4px
  warning-chip:
    backgroundColor: "{colors.amber-soft}"
    textColor: "{colors.amber-ink}"
    rounded: "{rounded.pill}"
    padding: 10px
  danger-chip:
    backgroundColor: "{colors.coral-soft}"
    textColor: "{colors.coral-ink}"
    rounded: "{rounded.pill}"
    padding: 10px
  mascot-body:
    backgroundColor: "{colors.shaker}"
    textColor: "{colors.pinch-ink}"
    rounded: "{rounded.xl}"
    size: 128px
  mascot-outline:
    backgroundColor: "{colors.shaker-line}"
    width: 2px
  mascot-cap:
    backgroundColor: "{colors.primary}"
    rounded: "{rounded.sm}"
  mascot-cap-hole:
    backgroundColor: "{colors.cap-hole}"
    size: 5px
  mascot-cap-depth:
    backgroundColor: "{colors.primary-deep}"
    textColor: "{colors.on-primary}"
  mascot-sparkle:
    backgroundColor: "{colors.amber}"
    size: 12px
  mascot-blush:
    backgroundColor: "{colors.coral-soft}"
    rounded: "{rounded.pill}"
  mascot-tongue:
    backgroundColor: "{colors.coral}"
    rounded: "{rounded.pill}"
---

## Overview

Pinch is a sodium tracker that should feel kind, calm, and quietly optimistic. The interface avoids medical harshness, diet-culture guilt, or gamification pressure. It uses generous pale space, crisp rounded surfaces, confident navy typography, one blue interaction color, and a small amount of amber and coral for meaning.

The intended Stitch output is a portrait Android mobile experience. Preserve the information architecture and the character identity rather than redesigning the product into a generic fitness dashboard.

Reference screens supplied with this file:

- `design/stitch/pinch-onboarding-reference.png` — canonical large mascot, onboarding hierarchy, bottom CTA, and bottom progress.
- `design/stitch/pinch-today-reference.png` — canonical compact mascot, sodium progress ring, statistics, and floating dock.

## Colors

The Ocean Light palette is the canonical reference:

- **Primary blue:** reserved for actions, selection, live progress, and Pinch's cap.
- **Deep blue:** pressed states, the lower cap rim, and small character accents.
- **Pale blue:** selected surfaces and gentle branded emphasis.
- **Ink:** nearly navy rather than pure black; use it for headlines and important numbers.
- **Muted slate:** supporting copy, metadata, and inactive navigation.
- **Amber:** streaks, positive sparkles, and approaching-budget warnings. Use the darker amber-ink token for text on amber-soft.
- **Coral:** destructive/error states and Pinch's blush/tongue; never use it as a default CTA. Use coral-ink for text on coral-soft.
- **Surfaces:** use cool whites and very pale gray-blue backgrounds. Avoid gradients across the app background.

Maintain at least WCAG AA contrast for functional text. Muted text is intended for 13px or larger supporting copy; do not use it for critical actions or essential values.

## Typography

Bricolage Grotesque provides warm, slightly playful display shapes. Use it for screen titles, sodium totals, onboarding headings, and major statistics. Instrument Sans is the utility voice for body copy, controls, metadata, and navigation.

Headlines should be short, bold, and left-aligned on product screens. Onboarding hero screens may center the heading. Avoid all-caps except small section kickers with generous tracking. Do not substitute a geometric sci-fi face or a condensed fitness font.

## Layout

- Design on a portrait Android frame with edge-to-edge system bars and explicit safe-area padding.
- Use a 16px horizontal content margin for onboarding and 18–24px on product screens.
- Use an 8px base spacing rhythm; allow 4px only for tightly related text and icon details.
- Keep primary onboarding actions fixed above the bottom progress indicators and navigation safe area.
- Place onboarding progress at the bottom, never at the top.
- Keep content scrollable behind a stable bottom action region, but mask content beneath the floating dock with a soft background scrim.
- The Today hero is vertically centered inside a dotted progress ring: sodium total, remaining chip, then Pinch.
- Cards use comfortable internal padding and clear row separation. Never stack independent questionnaire rows in the same absolute-positioned box.
- Minimum touch target is 48px; primary buttons are 56px tall.

## Elevation & Depth

Depth should be restrained and diffuse. Cards primarily separate through surface color and a 1px low-alpha outline. Use a soft 3–5px visual elevation with low-opacity ink, not dark block shadows. The floating dock may use slightly more depth than cards but must still feel translucent and light.

Pinch is dimensional through a small body highlight, subtle blue lower-body wash, layered cap, moving cap sheen, and a faint ground shadow. Do not add realistic glass reflections, photorealistic salt, hard drop shadows, or 3D rendering.

## Shapes

Use friendly continuous rounded geometry:

- Cards: 18–24px radius.
- Large modal sheets: 30px upper corners.
- Buttons, status chips, and segmented selections: pill geometry.
- Pinch body: a soft tapered shaker silhouette with a rounded base, not a rectangle or bottle.
- Pinch cap: a rounded blue top plus a darker blue lower rim and five evenly spaced holes.
- Icons: rounded stroke or filled Material-style symbols with consistent optical weight.

Avoid sharp corners, angular charts, beveled surfaces, skeuomorphic switches, and decorative borders thicker than 2px.

## Components

### Pinch mascot

Pinch must remain recognizable at both 160px onboarding size and 82–104px dashboard size.

Anatomy:

- Softly translucent tapered salt-shaker body with cool-blue edge tint, a pale gray outline, and a white wave-like inner panel.
- Glossy rounded primary-blue cap with an oval top, darker lower rim, five pale holes, and a subtle animated diagonal sheen.
- Dark navy curved happy eyes at rest, expressive brows for concern, pale coral blush, and a small open smile with a coral tongue.
- Chunkier pale-blue glove-like arms with rounded hands, tiny blue legs/shoes, a faint oval ground shadow, and a small pale-blue diamond crystal on the belly.
- A centered halo of white and blue salt-crystal sparkles appears around Pinch only in the Fresh state.

Mood variants:

- **Fresh:** open smile with a coral tongue, friendly right-hand wave, periodic right-eye wink, bright sparkles.
- **OK:** closed curved smile, relaxed symmetrical arms, calm breathing.
- **Wary:** raised right hand near the cheek, asymmetric brows, small round mouth, one blue sweat drop.
- **Over:** inward worried brows, downturned mouth, drooped arms, one blue sweat drop. Keep the expression compassionate, never scolding.

### Core UI

- Primary button: solid blue pill, bold white label, subtle spring compression when pressed.
- Choice card: white when idle; pale-blue fill and blue outline/checkmark when selected.
- Stat card: white, soft outline, large Bricolage number, muted caption.
- Progress ring: dotted cool-gray track with a rounded blue/amber/coral active arc.
- Dock: translucent white rounded container with five destinations and a larger circular blue Add action centered in the row.
- Paywall: friendly bottom sheet, benefit checks, clear yearly/monthly choices, and honest Google Play loading language when prices are unavailable.

## Do's and Don'ts

### Do

- Keep the tone encouraging: “Fresh page — plenty of room today.”
- Let Pinch communicate state through face and arms rather than intrusive banners.
- Use the primary blue consistently for action and selection.
- Keep motion subtle, interruptible, and spatially coherent.
- Preserve clear fixed CTAs, Android Back behavior, system insets, and 48px touch targets.
- Use natural horizontal slide/fade transitions between questionnaire steps.

### Don't

- Do not turn Pinch into a photorealistic object, plush toy, human, or generic emoji.
- Do not add guilt language, red full-screen warnings, calories, weight-loss imagery, or competitive leaderboards.
- Do not use heavy gray slab shadows or black elevation halos.
- Do not place onboarding indicators at the top.
- Do not obscure content beneath the system navigation bar or floating dock.
- Do not animate every element continuously; reserve continuous motion for Pinch and live progress.

### Motion

- Pinch bob: 1850ms ease-in-out, 0 to -3.8px, reverse repeat.
- Pinch tilt: 2600ms ease-in-out, -1.35° to +1.35°, reverse repeat.
- Pinch breathing: 1550ms ease-in-out, approximately 0.988–1.012 scale, reverse repeat.
- Blink: quick 70–120ms eye close/open after 2.3–2.85 seconds. Fresh adds a 145ms wink later in the cycle.
- Fresh wave: 620ms gentle reverse motion; only the forearm and fingers should read as moving.
- Sparkle pulse: 820ms opacity pulse. Lid sheen: 3600ms slow pass.
- Screen transitions: 220–360ms fade with 8–16px travel. Use a spring only for direct press/select feedback.
- Respect the platform animator-duration scale and reduced-motion preferences. When reduced, stop bob, tilt, wave, sparkle, and sheen; retain only instant mood changes.
