# Decisions

Append-only, ADR-style (spec 7.9): one entry per decision, newest last. A later entry for the same path supersedes an earlier one; nothing is edited or deleted. set_by is chosen, confirmed_default, auto_default, assumed, delegated, reference, asset or standard.

## D-0001 · init with defaults
- set_by: auto_default · locked: no · date: 2026-11-16 · supersedes: none · source_ref: none
- reason: Start of the design system; every default traces to references/levers.json.

## D-0002 · context.product = "A shared list app for Android."
- set_by: assumed · locked: no · date: 2026-11-16 · supersedes: none · source_ref: none
- reason: read from the first paragraph of README.md; say if that's wrong
- previous value: ""

## D-0003 · answers.Q-plat-01 = ["web", "android"]
- set_by: assumed · locked: no · date: 2026-11-16 · supersedes: none · source_ref: none
- reason: read from the files (HTML pages, an Android project); say if that's wrong
- also set: raw.platforms = ["web", "android"] (from Q-plat-01)

## D-0004 · answers.Q-theme-01 = "system-light-dark"
- set_by: assumed · locked: no · date: 2026-11-16 · supersedes: none · source_ref: none
- reason: read from prefers-color-scheme: dark in firebase/hosting/index.html; say if that's wrong
- also set: raw.flags.darkMode = true (from Q-theme-01)
- also set: raw.defaultTheme = "system" (from Q-theme-01)

## D-0005 · answers.Q-scope-07 = "near-launch"
- set_by: assumed · locked: no · date: 2026-11-16 · supersedes: none · source_ref: none
- reason: read from the repo: code and deploy settings (.github/workflows/release-apk.yml), but no released version yet; say if that's wrong

## D-0006 · House standards v4: 314 applied
- set_by: standard · locked: yes · date: 2026-11-16 · supersedes: none · source_ref: standards.json v4
- reason: OpenDesigner's house standards (sources marked non-negotiable) are applied without asking and locked. Change one only when the person asks: engine.py standard override <id> --why "<their words>".
- <details><summary>314 standards</summary> STD-when-to-animate-01, STD-when-to-animate-03, STD-when-to-animate-04, STD-when-to-animate-05, STD-when-to-animate-06, STD-when-to-animate-07, STD-when-to-animate-08, STD-when-to-animate-09, STD-when-to-animate-10, STD-when-to-animate-11, STD-when-to-animate-13, STD-when-to-animate-14, STD-when-to-animate-15, STD-when-to-animate-16, STD-when-to-animate-17, STD-when-to-animate-20, STD-when-to-animate-22, STD-easing-duration-01, STD-easing-duration-02, STD-easing-duration-03, STD-easing-duration-06, STD-easing-duration-07, STD-easing-duration-09, STD-easing-duration-10, STD-easing-duration-11, STD-easing-duration-12, STD-easing-duration-13, STD-easing-duration-15, STD-easing-duration-17, STD-easing-duration-19, STD-enter-exit-origin-01, STD-enter-exit-origin-02, STD-enter-exit-origin-03, STD-enter-exit-origin-04, STD-enter-exit-origin-06, STD-enter-exit-origin-08, STD-enter-exit-origin-09, STD-enter-exit-origin-10, STD-enter-exit-origin-11, STD-enter-exit-origin-12, STD-enter-exit-origin-13, STD-enter-exit-origin-16, STD-enter-exit-origin-17, STD-enter-exit-origin-21, STD-enter-exit-origin-23, STD-enter-exit-origin-24, STD-enter-exit-origin-25, STD-enter-exit-origin-26, STD-enter-exit-origin-27, STD-enter-exit-origin-28, STD-enter-exit-origin-29, STD-enter-exit-origin-30, STD-enter-exit-origin-31, STD-enter-exit-origin-33, STD-enter-exit-origin-37, STD-enter-exit-origin-38, STD-enter-exit-origin-39, STD-enter-exit-origin-40, STD-enter-exit-origin-41, STD-enter-exit-origin-42, STD-enter-exit-origin-43, STD-enter-exit-origin-44, STD-springs-gestures-01, STD-springs-gestures-02, STD-springs-gestures-04, STD-springs-gestures-05, STD-springs-gestures-06, STD-springs-gestures-07, STD-springs-gestures-08, STD-springs-gestures-09, STD-springs-gestures-11, STD-springs-gestures-12, STD-springs-gestures-13, STD-springs-gestures-14, STD-springs-gestures-15, STD-springs-gestures-16, STD-springs-gestures-17, STD-springs-gestures-18, STD-springs-gestures-19, STD-springs-gestures-20, STD-springs-gestures-21, STD-springs-gestures-25, STD-springs-gestures-26, STD-springs-gestures-28, STD-springs-gestures-30, STD-springs-gestures-34, STD-springs-gestures-39, STD-springs-gestures-41, STD-springs-gestures-42, STD-springs-gestures-45, STD-springs-gestures-59, STD-springs-gestures-60, STD-springs-gestures-61, STD-springs-gestures-63, STD-performance-properties-01, STD-performance-properties-02, STD-performance-properties-06, STD-performance-properties-09, STD-performance-properties-10, STD-performance-properties-11, STD-performance-properties-12, STD-performance-properties-13, STD-performance-properties-14, STD-performance-properties-15, STD-performance-properties-16, STD-performance-properties-17, STD-performance-properties-18, STD-performance-properties-19, STD-performance-properties-20, STD-performance-properties-24, STD-performance-properties-25, STD-accessibility-motion-01, STD-accessibility-motion-02, STD-accessibility-motion-05, STD-accessibility-motion-06, STD-accessibility-motion-07, STD-accessibility-motion-08, STD-accessibility-motion-09, STD-accessibility-motion-10, STD-accessibility-motion-11, STD-accessibility-motion-12, STD-accessibility-motion-13, STD-accessibility-motion-15, STD-accessibility-motion-16, STD-accessibility-motion-17, STD-accessibility-motion-18, STD-accessibility-motion-20, STD-accessibility-motion-23, STD-accessibility-motion-24, STD-accessibility-motion-26, STD-accessibility-motion-27, STD-components-toasts-drawers-03, STD-components-toasts-drawers-07, STD-components-toasts-drawers-08, STD-components-toasts-drawers-10, STD-components-toasts-drawers-11, STD-components-toasts-drawers-12, STD-components-toasts-drawers-13, STD-components-toasts-drawers-14, STD-components-toasts-drawers-15, STD-components-toasts-drawers-16, STD-components-toasts-drawers-17, STD-components-toasts-drawers-18, STD-components-toasts-drawers-25, STD-components-toasts-drawers-29, STD-components-toasts-drawers-30, STD-components-toasts-drawers-33, STD-components-toasts-drawers-34, STD-components-toasts-drawers-37, STD-components-toasts-drawers-40, STD-components-toasts-drawers-44, STD-components-toasts-drawers-45, STD-components-toasts-drawers-48, STD-components-toasts-drawers-60, STD-components-toasts-drawers-65, STD-components-toasts-drawers-72, STD-components-toasts-drawers-77, STD-mobile-touch-02, STD-mobile-touch-03, STD-mobile-touch-05, STD-mobile-touch-06, STD-mobile-touch-07, STD-mobile-touch-08, STD-mobile-touch-09, STD-mobile-touch-10, STD-mobile-touch-11, STD-mobile-touch-13, STD-mobile-touch-14, STD-mobile-touch-15, STD-mobile-touch-16, STD-mobile-touch-17, STD-mobile-touch-18, STD-mobile-touch-19, STD-mobile-touch-20, STD-mobile-touch-21, STD-mobile-touch-24, STD-mobile-touch-28, STD-mobile-touch-30, STD-mobile-touch-33, STD-mobile-touch-34, STD-mobile-touch-35, STD-mobile-touch-36, STD-mobile-touch-37, STD-mobile-touch-38, STD-mobile-touch-41, STD-mobile-touch-42, STD-mobile-touch-48, STD-mobile-touch-51, STD-mobile-touch-60, STD-mobile-touch-61, STD-mobile-touch-62, STD-mobile-touch-67, STD-mobile-touch-70, STD-visual-details-01, STD-visual-details-02, STD-visual-details-03, STD-visual-details-04, STD-visual-details-05, STD-visual-details-06, STD-visual-details-07, STD-visual-details-08, STD-visual-details-09, STD-visual-details-10, STD-visual-details-11, STD-visual-details-13, STD-visual-details-14, STD-visual-details-15, STD-visual-details-16, STD-visual-details-17, STD-visual-details-18, STD-visual-details-19, STD-visual-details-20, STD-visual-details-21, STD-visual-details-24, STD-visual-details-25, STD-visual-details-26, STD-visual-details-27, STD-visual-details-28, STD-visual-details-29, STD-visual-details-30, STD-visual-details-31, STD-visual-details-32, STD-visual-details-33, STD-visual-details-34, STD-visual-details-35, STD-visual-details-36, STD-visual-details-37, STD-visual-details-38, STD-visual-details-39, STD-visual-details-40, STD-visual-details-41, STD-visual-details-42, STD-visual-details-43, STD-visual-details-44, STD-visual-details-45, STD-visual-details-46, STD-visual-details-47, STD-visual-details-48, STD-visual-details-49, STD-visual-details-50, STD-visual-details-51, STD-visual-details-55, STD-visual-details-56, STD-visual-details-57, STD-visual-details-59, STD-visual-details-64, STD-process-review-taste-01, STD-process-review-taste-02, STD-process-review-taste-03, STD-process-review-taste-04, STD-process-review-taste-05, STD-process-review-taste-06, STD-process-review-taste-07, STD-process-review-taste-08, STD-process-review-taste-09, STD-process-review-taste-10, STD-process-review-taste-11, STD-process-review-taste-12, STD-process-review-taste-13, STD-process-review-taste-14, STD-process-review-taste-15, STD-process-review-taste-16, STD-process-review-taste-17, STD-process-review-taste-18, STD-process-review-taste-19, STD-process-review-taste-20, STD-process-review-taste-21, STD-process-review-taste-22, STD-process-review-taste-23, STD-process-review-taste-24, STD-process-review-taste-25, STD-process-review-taste-26, STD-process-review-taste-27, STD-process-review-taste-28, STD-process-review-taste-29, STD-process-review-taste-30, STD-process-review-taste-31, STD-process-review-taste-32, STD-process-review-taste-33, STD-process-review-taste-34, STD-process-review-taste-35, STD-process-review-taste-36, STD-process-review-taste-37, STD-process-review-taste-38, STD-process-review-taste-39, STD-process-review-taste-40, STD-process-review-taste-41, STD-process-review-taste-42, STD-process-review-taste-43, STD-process-review-taste-44, STD-process-review-taste-45, STD-process-review-taste-46, STD-process-review-taste-47, STD-process-review-taste-48, STD-process-review-taste-49, STD-process-review-taste-50, STD-process-review-taste-51, STD-process-review-taste-52, STD-process-review-taste-53, STD-process-review-taste-54, STD-process-review-taste-55, STD-process-review-taste-56, STD-process-review-taste-57, STD-process-review-taste-58, STD-process-review-taste-59, STD-process-review-taste-60, STD-process-review-taste-62, STD-process-review-taste-63, STD-process-review-taste-64, STD-process-review-taste-65, STD-process-review-taste-66, STD-process-review-taste-67, STD-visual-details-65, STD-visual-details-66</details>
- STD-when-to-animate-01: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-03: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-04: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-05: motion.duration.instant = 0ms
- STD-when-to-animate-06: followed; it sets no values (DESIGN.md and review carry it)
- STD-when-to-animate-07: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-08: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-09: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-10: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-11: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-13: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-14: followed; it sets no values (DESIGN.md and review carry it)
- STD-when-to-animate-15: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-16: followed; it sets no values
- STD-when-to-animate-17: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-20: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-22: followed; it sets no values
- STD-easing-duration-01: motion.easing.linear = [0, 0, 1, 1]
- STD-easing-duration-01: motion.easing.hover = [0.25, 0.1, 0.25, 1]
- STD-easing-duration-02: motion.easing.enter = [0.23, 1, 0.32, 1]
- STD-easing-duration-02: motion.easing.exit = [0.23, 1, 0.32, 1]
- STD-easing-duration-02: motion.easing.standard = [0.77, 0, 0.175, 1]
- STD-easing-duration-03: followed; it sets no values (DESIGN.md and review carry it)
- STD-easing-duration-06: followed; it sets no values (DESIGN.md and review carry it)
- STD-easing-duration-07: motion.duration.micro = 100ms
- STD-easing-duration-07: motion.duration.short = 150ms
- STD-easing-duration-07: motion.duration.medium = 200ms
- STD-easing-duration-07: motion.duration.long = 250ms
- STD-easing-duration-09: followed; it sets no values (DESIGN.md carries it)
- STD-easing-duration-10: followed; it sets no values (DESIGN.md carries it)
- STD-easing-duration-11: followed; it sets no values (DESIGN.md carries it)
- STD-easing-duration-12: followed; it sets no values (DESIGN.md carries it)
- STD-easing-duration-13: followed; it sets no values (DESIGN.md carries it)
- STD-easing-duration-15: followed; it sets no values (DESIGN.md carries it)
- STD-easing-duration-17: followed; it sets no values (DESIGN.md carries it)
- STD-easing-duration-19: followed; it sets no values
- STD-enter-exit-origin-01: motion.scale.enter = 0.95
- STD-enter-exit-origin-02: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-03: followed; it sets no values (DESIGN.md and review carry it)
- STD-enter-exit-origin-04: followed; it sets no values (DESIGN.md and review carry it)
- STD-enter-exit-origin-06: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-08: motion.duration.medium = 200ms
- STD-enter-exit-origin-08: motion.scale.enter = 0.95
- STD-enter-exit-origin-09: motion.duration.tooltip = 125ms
- STD-enter-exit-origin-09: motion.scale.enter-tooltip = 0.97
- STD-enter-exit-origin-10: motion.duration.instant = 0ms
- STD-enter-exit-origin-11: motion.duration.modal = 250ms
- STD-enter-exit-origin-11: motion.scale.enter-modal = 0.96
- STD-enter-exit-origin-12: motion.duration.modal = 250ms
- STD-enter-exit-origin-13: motion.duration.stagger = 50ms
- STD-enter-exit-origin-16: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-17: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-21: followed; it sets no values (DESIGN.md and review carry it)
- STD-enter-exit-origin-23: motion.duration.medium = 200ms
- STD-enter-exit-origin-24: followed; it sets no values (DESIGN.md and review carry it)
- STD-enter-exit-origin-25: followed; it sets no values (DESIGN.md and review carry it)
- STD-enter-exit-origin-26: motion.duration.reveal = 600ms
- STD-enter-exit-origin-27: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-28: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-29: motion.blur.crossfade = 2px
- STD-enter-exit-origin-30: followed; it sets no values (DESIGN.md and review carry it)
- STD-enter-exit-origin-31: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-33: followed; it sets no values (DESIGN.md and review carry it)
- STD-enter-exit-origin-37: followed; it sets no values
- STD-enter-exit-origin-38: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-39: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-40: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-41: motion.easing.drawer = [0.32, 0.72, 0, 1]
- STD-enter-exit-origin-41: motion.duration.drawer = 500ms
- STD-enter-exit-origin-42: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-43: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-44: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-01: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-02: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-04: motion.spring.spatial.dampingRatio = 1.0
- STD-springs-gestures-04: motion.spring.spatial.stiffness = 246.7
- STD-springs-gestures-05: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-06: motion.spring.momentum = {"dampingRatio": 0.8, "stiffness": 246.7, "mass": 1}
- STD-springs-gestures-07: followed; it sets no values (DESIGN.md and review carry it)
- STD-springs-gestures-08: motion.spring.sheet = {"dampingRatio": 0.8, "stiffness": 438.6, "mass": 1}
- STD-springs-gestures-09: motion.spring.rotation = {"dampingRatio": 0.8, "stiffness": 246.7, "mass": 1}
- STD-springs-gestures-11: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-12: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-13: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-14: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-15: followed; it sets no values (DESIGN.md and review carry it)
- STD-springs-gestures-16: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-17: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-18: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-19: motion.gesture.deceleration-rate = 0.998
- STD-springs-gestures-20: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-21: motion.gesture.dismiss-velocity = 0.11
- STD-springs-gestures-25: motion.gesture.rubberband-constant = 0.55
- STD-springs-gestures-26: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-28: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-30: motion.gesture.direction-threshold = 10px
- STD-springs-gestures-34: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-39: followed; it sets no values (DESIGN.md and review carry it)
- STD-springs-gestures-41: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-42: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-45: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-59: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-60: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-61: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-63: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-01: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-02: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-06: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-09: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-10: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-11: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-12: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-13: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-14: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-15: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-16: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-17: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-18: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-19: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-20: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-24: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-25: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-01: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-02: raw.reducedMotion = "replace"
- STD-accessibility-motion-02: motion.duration.reduced-fade = 200ms
- STD-accessibility-motion-02: reduced:motion.transition.enter = {"duration": "{motion.duration.reduced-fade}", "delay": {"value": 0, "unit": "ms"}, "timingFunction": [0.25, 0.1, 0.25, 1]}
- STD-accessibility-motion-02: reduced:motion.transition.exit = {"duration": "{motion.duration.reduced-fade}", "delay": {"value": 0, "unit": "ms"}, "timingFunction": [0.25, 0.1, 0.25, 1]}
- STD-accessibility-motion-02: reduced:motion.transition.expand = {"duration": "{motion.duration.reduced-fade}", "delay": {"value": 0, "unit": "ms"}, "timingFunction": [0.25, 0.1, 0.25, 1]}
- STD-accessibility-motion-05: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-06: followed; it sets no values
- STD-accessibility-motion-07: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-08: followed; it sets no values (DESIGN.md and review carry it)
- STD-accessibility-motion-09: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-10: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-11: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-12: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-13: followed; it sets no values (DESIGN.md and review carry it)
- STD-accessibility-motion-15: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-16: followed; it sets no values (DESIGN.md and review carry it)
- STD-accessibility-motion-17: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-18: followed; it sets no values
- STD-accessibility-motion-20: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-23: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-24: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-26: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-27: followed; it sets no values (DESIGN.md and review carry it)
- STD-components-toasts-drawers-03: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-07: motion.duration.toast = 400ms
- STD-components-toasts-drawers-07: motion.easing.toast = [0.25, 0.1, 0.25, 1]
- STD-components-toasts-drawers-08: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-10: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-11: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-12: component.toast.gap = 14px
- STD-components-toasts-drawers-13: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-14: component.toast.visible = 3
- STD-components-toasts-drawers-15: component.toast.duration = 4000ms
- STD-components-toasts-drawers-16: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-17: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-18: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-25: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-29: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-30: component.toast.offset.desktop = 32px
- STD-components-toasts-drawers-30: component.toast.offset.mobile = 16px
- STD-components-toasts-drawers-33: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-34: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-37: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-40: motion.easing.drawer = [0.32, 0.72, 0, 1]
- STD-components-toasts-drawers-44: motion.gesture.drag-lock-after-scroll = 100ms
- STD-components-toasts-drawers-45: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-48: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-60: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-65: followed; it sets no values
- STD-components-toasts-drawers-72: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-77: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-02: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-03: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-05: motion.scale.press = 0.97
- STD-mobile-touch-05: motion.duration.micro = 100ms
- STD-mobile-touch-06: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-07: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-08: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-09: not mapped (size.target.touch: it would break a check the engine enforces: size.target.touch is 44px, below the 48px minimum)
- STD-mobile-touch-09: size.target.min = 44px
- STD-mobile-touch-10: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-11: font.size.input = 16px
- STD-mobile-touch-13: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-14: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-15: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-16: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-17: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-18: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-19: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-20: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-21: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-24: followed; it sets no values
- STD-mobile-touch-28: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-30: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-33: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-34: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-35: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-36: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-37: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-38: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-41: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-42: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-48: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-51: motion.spring.spatial.dampingRatio = 1.0
- STD-mobile-touch-60: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-61: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-62: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-67: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-70: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-01: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-02: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-03: followed; it sets no values (DESIGN.md and review carry it)
- STD-visual-details-04: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-05: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-06: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-07: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-08: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-09: followed; it sets no values (DESIGN.md and review carry it)
- STD-visual-details-10: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-11: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-13: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-14: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-15: followed; it sets no values (DESIGN.md and review carry it)
- STD-visual-details-16: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-17: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-18: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-19: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-20: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-21: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-24: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-25: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-26: followed; it sets no values (DESIGN.md and review carry it)
- STD-visual-details-27: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-28: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-29: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-30: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-31: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-32: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-33: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-34: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-35: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-36: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-37: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-38: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-39: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-40: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-41: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-42: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-43: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-44: followed; it sets no values
- STD-visual-details-45: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-46: followed; it sets no values
- STD-visual-details-47: followed; it sets no values
- STD-visual-details-48: followed; it sets no values
- STD-visual-details-49: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-50: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-51: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-55: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-56: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-57: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-59: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-64: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-01: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-02: followed; it sets no values
- STD-process-review-taste-03: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-04: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-05: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-06: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-07: followed; it sets no values
- STD-process-review-taste-08: followed; it sets no values
- STD-process-review-taste-09: followed; it sets no values
- STD-process-review-taste-10: followed; it sets no values
- STD-process-review-taste-11: followed; it sets no values
- STD-process-review-taste-12: followed; it sets no values
- STD-process-review-taste-13: followed; it sets no values
- STD-process-review-taste-14: followed; it sets no values
- STD-process-review-taste-15: followed; it sets no values
- STD-process-review-taste-16: followed; it sets no values
- STD-process-review-taste-17: followed; it sets no values
- STD-process-review-taste-18: followed; it sets no values
- STD-process-review-taste-19: followed; it sets no values
- STD-process-review-taste-20: followed; it sets no values
- STD-process-review-taste-21: followed; it sets no values
- STD-process-review-taste-22: followed; it sets no values
- STD-process-review-taste-23: followed; it sets no values
- STD-process-review-taste-24: followed; it sets no values
- STD-process-review-taste-25: followed; it sets no values
- STD-process-review-taste-26: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-27: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-28: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-29: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-30: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-31: followed; it sets no values
- STD-process-review-taste-32: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-33: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-34: followed; it sets no values
- STD-process-review-taste-35: followed; it sets no values
- STD-process-review-taste-36: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-37: followed; it sets no values
- STD-process-review-taste-38: followed; it sets no values
- STD-process-review-taste-39: followed; it sets no values
- STD-process-review-taste-40: followed; it sets no values (review carries it)
- STD-process-review-taste-41: followed; it sets no values (review carries it)
- STD-process-review-taste-42: followed; it sets no values
- STD-process-review-taste-43: followed; it sets no values
- STD-process-review-taste-44: followed; it sets no values
- STD-process-review-taste-45: followed; it sets no values
- STD-process-review-taste-46: followed; it sets no values
- STD-process-review-taste-47: followed; it sets no values
- STD-process-review-taste-48: followed; it sets no values
- STD-process-review-taste-49: followed; it sets no values
- STD-process-review-taste-50: followed; it sets no values
- STD-process-review-taste-51: followed; it sets no values
- STD-process-review-taste-52: followed; it sets no values
- STD-process-review-taste-53: followed; it sets no values
- STD-process-review-taste-54: followed; it sets no values
- STD-process-review-taste-55: followed; it sets no values
- STD-process-review-taste-56: followed; it sets no values
- STD-process-review-taste-57: followed; it sets no values
- STD-process-review-taste-58: followed; it sets no values
- STD-process-review-taste-59: followed; it sets no values
- STD-process-review-taste-60: followed; it sets no values
- STD-process-review-taste-62: followed; it sets no values
- STD-process-review-taste-63: followed; it sets no values
- STD-process-review-taste-64: followed; it sets no values
- STD-process-review-taste-65: followed; it sets no values
- STD-process-review-taste-66: followed; it sets no values
- STD-process-review-taste-67: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-65: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-66: followed; it sets no values (DESIGN.md carries it)

## D-0007 · profile.handoff = "yes"
- set_by: chosen · locked: no · date: 2026-11-16 · supersedes: none · source_ref: none
- reason: Yes. Also i purchased the blaze plan

## D-0008 · Commit guard: no
- set_by: chosen · locked: no · date: 2026-11-16 · supersedes: none · source_ref: none
- reason: the person said no to the commit guard

## D-0009 · overrides.motion.duration.loader-loop = {"value": 2400, "unit": "ms"}
- set_by: assumed · locked: no · date: 2026-11-25 · supersedes: none · source_ref: none
- reason: One loop of the loader: three bullets arrive, rest and fade. Long enough to read, short enough to show twice while a list opens.
- new duration token in primitives.tokens.json

## D-0010 · overrides.motion.duration.float-period = {"value": 3600, "unit": "ms"}
- set_by: assumed · locked: no · date: 2026-11-25 · supersedes: none · source_ref: none
- reason: One rise and fall of a floating space bubble. Slow, so it reads as drifting, not bouncing.
- new duration token in primitives.tokens.json

## D-0011 · overrides.motion.float-reach = {"value": 5, "unit": "px"}
- set_by: assumed · locked: no · date: 2026-11-25 · supersedes: none · source_ref: none
- reason: How far a floating bubble drifts from its place, in dp on the phone. Small, so a finger still lands on it.
- new dimension token in semantic.tokens.json

## D-0012 · overrides.motion.duration.loader-loop = {"value": 1000, "unit": "ms"}
- set_by: chosen · locked: no · date: 2026-11-26 · supersedes: D-0009 · source_ref: none
- reason: Panos asked for the preloader to last one second, so one loop of the loader is one second and a fresh start holds it for exactly that
- quote: "The animation is great but it should be 1 second and not more"
- previous value: {"value": 2400, "unit": "ms"}

## D-0013 · raw.displayFace = "Literata"
- set_by: reference · locked: no · date: 2026-11-26 · supersedes: none · source_ref: Giving_AnyKind_Apps_Character.md (uploaded by Panos 2026-11-26), quick win 1 and section 6
- reason: Headings in a bundled book face with Greek, so they look the same on every phone; the guide's first pick for headings. Panos asked for the guide to be followed; the face among its shortlist is Claude's pick.
- previous value: "=textFace"

## D-0014 · raw.textFace = "Inter"
- set_by: reference · locked: no · date: 2026-11-26 · supersedes: none · source_ref: Giving_AnyKind_Apps_Character.md (uploaded by Panos 2026-11-26), quick win 1 and section 6
- reason: Body and labels in a bundled sans with Greek and tabular figures; the guide's first pick for body. The face among its shortlist is Claude's pick.
- previous value: "system"

## D-0015 · raw.fontLicence = {"web": true, "app": true, "selfHost": true}
- set_by: reference · locked: no · date: 2026-11-26 · supersedes: none · source_ref: SIL Open Font License 1.1, core/ui/licenses/
- reason: Literata and Inter are under the SIL Open Font License, which allows bundling in an app and on the web.
- previous value: {"web": null, "app": null, "selfHost": null}

## D-0016 · overrides.component.sheet.tear-bite = {"value": 3, "unit": "px"}
- set_by: assumed · locked: no · date: 2026-11-26 · supersedes: none · source_ref: none
- reason: How deep each half hole in the torn top edge of a bottom sheet is, in dp on the phone. Small, so it reads as a perforation, not a pattern.
- new dimension token in semantic.tokens.json

## D-0017 · overrides.component.sheet.tear-pitch = {"value": 12, "unit": "px"}
- set_by: assumed · locked: no · date: 2026-11-26 · supersedes: none · source_ref: none
- reason: The distance between the half holes of the torn sheet edge, in dp on the phone.
- new dimension token in semantic.tokens.json

## D-0018 · raw.textFace = "Commissioner"
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: D-0014 · source_ref: Giving_AnyKind_Apps_Character.md (uploaded by Panos 2026-11-26), section 6, the row 'Body with personality'; SIL Open Font License 1.1 in core/ui/licenses/OFL-Commissioner.txt
- reason: Inter is the body face most apps reach for, so it read as a default. Commissioner is the guide's pick for body text with personality: by a Greek designer, with Greek, tabular figures and the weights the app uses, checked in the file. Panos wrote 'Do A to F' (E: a body typeface that is not the default); the face and its flare of 60 are Claude's picks.
- previous value: "Inter"

## D-0019 · raw.brandColor = "#173B9C"
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.primary; anykind-apps skill, section 4 (ballpoint blue)
- reason: the app's ballpoint blue, so the system describes the app as built

## D-0020 · overrides.color.surface.base = {"colorSpace": "srgb", "components": [0.9686, 0.9412, 0.8667], "hex": "#f7f0dd"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.surface
- reason: the app's hand-picked surface by day

## D-0021 · overrides.dark:color.surface.base = {"colorSpace": "srgb", "components": [0.0549, 0.0627, 0.0784], "hex": "#0e1014"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.surface
- reason: the app's hand-picked surface at night

## D-0022 · overrides.color.surface.nav = {"colorSpace": "srgb", "components": [0.9686, 0.9412, 0.8667], "hex": "#f7f0dd"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.surface
- reason: the app's hand-picked surface by day

## D-0023 · overrides.dark:color.surface.nav = {"colorSpace": "srgb", "components": [0.0549, 0.0627, 0.0784], "hex": "#0e1014"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.surface
- reason: the app's hand-picked surface at night

## D-0024 · overrides.color.surface.raised = {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.surfaceContainerLow
- reason: the app's hand-picked surfaceContainerLow by day

## D-0025 · overrides.dark:color.surface.raised = {"colorSpace": "srgb", "components": [0.1059, 0.1176, 0.1451], "hex": "#1b1e25"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.surfaceContainerLow
- reason: the app's hand-picked surfaceContainerLow at night

## D-0026 · overrides.color.text.primary = {"colorSpace": "srgb", "components": [0.0706, 0.0824, 0.1098], "hex": "#12151c"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.onSurface
- reason: the app's hand-picked onSurface by day

## D-0027 · overrides.dark:color.text.primary = {"colorSpace": "srgb", "components": [0.9608, 0.9412, 0.8941], "hex": "#f5f0e4"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.onSurface
- reason: the app's hand-picked onSurface at night

## D-0028 · overrides.color.text.secondary = {"colorSpace": "srgb", "components": [0.2275, 0.2157, 0.1843], "hex": "#3a372f"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.onSurfaceVariant
- reason: the app's hand-picked onSurfaceVariant by day

## D-0029 · overrides.dark:color.text.secondary = {"colorSpace": "srgb", "components": [0.8039, 0.7804, 0.7216], "hex": "#cdc7b8"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.onSurfaceVariant
- reason: the app's hand-picked onSurfaceVariant at night

## D-0030 · overrides.color.icon.default = {"colorSpace": "srgb", "components": [0.2275, 0.2157, 0.1843], "hex": "#3a372f"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.onSurfaceVariant
- reason: the app's hand-picked onSurfaceVariant by day

## D-0031 · overrides.dark:color.icon.default = {"colorSpace": "srgb", "components": [0.8039, 0.7804, 0.7216], "hex": "#cdc7b8"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.onSurfaceVariant
- reason: the app's hand-picked onSurfaceVariant at night

## D-0032 · overrides.color.bg.action.primary = {"colorSpace": "srgb", "components": [0.0902, 0.2314, 0.6118], "hex": "#173b9c"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.primary
- reason: the app's hand-picked primary by day

## D-0033 · overrides.dark:color.bg.action.primary = {"colorSpace": "srgb", "components": [0.6863, 0.7765, 1.0], "hex": "#afc6ff"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.primary
- reason: the app's hand-picked primary at night

## D-0034 · overrides.color.text.on-action = {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.onPrimary
- reason: the app's hand-picked onPrimary by day

## D-0035 · overrides.dark:color.text.on-action = {"colorSpace": "srgb", "components": [0.0235, 0.1412, 0.3725], "hex": "#06245f"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.onPrimary
- reason: the app's hand-picked onPrimary at night

## D-0036 · overrides.color.text.link = {"colorSpace": "srgb", "components": [0.0902, 0.2314, 0.6118], "hex": "#173b9c"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.primary
- reason: the app's hand-picked primary by day

## D-0037 · overrides.dark:color.text.link = {"colorSpace": "srgb", "components": [0.6863, 0.7765, 1.0], "hex": "#afc6ff"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.primary
- reason: the app's hand-picked primary at night

## D-0038 · overrides.color.text.accent = {"colorSpace": "srgb", "components": [0.0902, 0.2314, 0.6118], "hex": "#173b9c"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.primary
- reason: the app's hand-picked primary by day

## D-0039 · overrides.dark:color.text.accent = {"colorSpace": "srgb", "components": [0.6863, 0.7765, 1.0], "hex": "#afc6ff"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.primary
- reason: the app's hand-picked primary at night

## D-0040 · overrides.color.icon.accent = {"colorSpace": "srgb", "components": [0.0902, 0.2314, 0.6118], "hex": "#173b9c"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.primary
- reason: the app's hand-picked primary by day

## D-0041 · overrides.dark:color.icon.accent = {"colorSpace": "srgb", "components": [0.6863, 0.7765, 1.0], "hex": "#afc6ff"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.primary
- reason: the app's hand-picked primary at night

## D-0042 · overrides.color.border.focus = {"colorSpace": "srgb", "components": [0.0902, 0.2314, 0.6118], "hex": "#173b9c"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.primary
- reason: the app's hand-picked primary by day

## D-0043 · overrides.dark:color.border.focus = {"colorSpace": "srgb", "components": [0.6863, 0.7765, 1.0], "hex": "#afc6ff"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.primary
- reason: the app's hand-picked primary at night

## D-0044 · overrides.color.border.default = {"colorSpace": "srgb", "components": [0.3725, 0.3529, 0.3059], "hex": "#5f5a4e"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.outline
- reason: the app's hand-picked outline by day

## D-0045 · overrides.dark:color.border.default = {"colorSpace": "srgb", "components": [0.6314, 0.6078, 0.5569], "hex": "#a19b8e"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.outline
- reason: the app's hand-picked outline at night

## D-0046 · overrides.color.border.input = {"colorSpace": "srgb", "components": [0.3725, 0.3529, 0.3059], "hex": "#5f5a4e"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.outline
- reason: the app's hand-picked outline by day

## D-0047 · overrides.dark:color.border.input = {"colorSpace": "srgb", "components": [0.6314, 0.6078, 0.5569], "hex": "#a19b8e"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.outline
- reason: the app's hand-picked outline at night

## D-0048 · overrides.color.border.separator = {"colorSpace": "srgb", "components": [0.5608, 0.6588, 0.8078], "hex": "#8fa8ce"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.outlineVariant
- reason: the app's hand-picked outlineVariant by day

## D-0049 · overrides.dark:color.border.separator = {"colorSpace": "srgb", "components": [0.2745, 0.3412, 0.4784], "hex": "#46577a"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.outlineVariant
- reason: the app's hand-picked outlineVariant at night

## D-0050 · overrides.color.text.danger = {"colorSpace": "srgb", "components": [0.702, 0.149, 0.1176], "hex": "#b3261e"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.error
- reason: the app's hand-picked error by day

## D-0051 · overrides.dark:color.text.danger = {"colorSpace": "srgb", "components": [1.0, 0.7059, 0.6706], "hex": "#ffb4ab"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.error
- reason: the app's hand-picked error at night

## D-0052 · overrides.color.bg.inverse = {"colorSpace": "srgb", "components": [0.1686, 0.1765, 0.2], "hex": "#2b2d33"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.inverseSurface
- reason: the app's hand-picked inverseSurface by day

## D-0053 · overrides.dark:color.bg.inverse = {"colorSpace": "srgb", "components": [0.9608, 0.9412, 0.8941], "hex": "#f5f0e4"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.inverseSurface
- reason: the app's hand-picked inverseSurface at night

## D-0054 · overrides.color.text.inverse = {"colorSpace": "srgb", "components": [0.9608, 0.9412, 0.8941], "hex": "#f5f0e4"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt LightColors.inverseOnSurface
- reason: the app's hand-picked inverseOnSurface by day

## D-0055 · overrides.dark:color.text.inverse = {"colorSpace": "srgb", "components": [0.1686, 0.1765, 0.2], "hex": "#2b2d33"}
- set_by: reference · locked: no · date: 2026-12-06 · supersedes: none · source_ref: core/ui theme/Color.kt DarkColors.inverseOnSurface
- reason: the app's hand-picked inverseOnSurface at night

## D-0056 · context.audience = "Panos and people he knows: private use first, on Google Play in closed testing"
- set_by: chosen · locked: no · date: 2026-12-06 · supersedes: none · source_ref: none
- reason: his answer on the audience in November 2026
- quote: "private use first"
- previous value: ""

## D-0057 · overrides.motion.duration.dust-loop = {"value": 12000, "unit": "ms"}
- set_by: assumed · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: One round of the dust drifting down over an item that has waited. Every speck falls once or twice in it, slowly enough to read as dust settling, and the loop has no seam.
- new duration token in primitives.tokens.json

## D-0058 · overrides.motion.duration.dust-frame = {"value": 33, "unit": "ms"}
- set_by: assumed · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: How often the drifting dust is drawn again: about 30 times a second. It moves slowly, so drawing it on every frame of a fast screen would only cost battery.
- new duration token in primitives.tokens.json
