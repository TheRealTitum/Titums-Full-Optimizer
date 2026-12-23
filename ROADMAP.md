# TFO development roadmap

## Phase 1 — Project foundation
- [x] Create the Fabric 26.3 client-side project.
- [x] Add Java 25 / Gradle build configuration.
- [x] Add automated GitHub Actions build and tagged-release workflow.
- [ ] Confirm the first CI build succeeds.

## Phase 2 — Configuration and diagnostics
- [ ] Add persistent client configuration.
- [ ] Add an in-game settings screen.
- [ ] Add opt-in diagnostics for identifying expensive client operations.
- [ ] Ensure every setting has a real implementation and a clear availability state.

## Phase 3 — Optimization modules
- [ ] Audit existing Minecraft, Sodium, Lithium, and installed optimization-mod behavior.
- [ ] Select only measurable, non-duplicated optimization targets.
- [ ] Implement modules independently, disabled by default until validated.
- [ ] Verify that disabling each module restores the original behavior.

## Release policy
A downloadable release is published only after a successful build. Experimental or unverified optimizations will not be presented as proven FPS improvements.
