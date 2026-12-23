# Titum's Full Optimizer (TFO)

A client-side Fabric performance optimization mod for Minecraft 26.3.

## Project status

The repository is being set up. The first build is a clean, loadable mod foundation; optimization modules will be added only after their behavior and compatibility are reviewed.

## Build

The project targets Minecraft 26.3, Fabric Loader, Fabric API, and Java 25. GitHub Actions builds the mod on pushes to `main` and publishes tagged releases.

## Design principles

- Do not duplicate optimizations already provided by Sodium, Lithium, FerriteCore, ImmediatelyFast, or Entity Culling.
- Keep each optimization independently configurable.
- Keep risky or unverified optimizations disabled by default.
- Make unavailable features visibly unavailable rather than presenting nonfunctional switches.
- Preserve vanilla behavior when a feature is disabled.
