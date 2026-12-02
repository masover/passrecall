# AGENTS.md

Guidelines for AI coding agents and contributors working in the PassRecall (`net.forkbox.passrecall`) repository.

## 1. Non-Negotiable Invariants (Read First)

Before proposing or making changes, read **`README.md` → [Non-Negotiable Invariants](README.md#non-negotiable-invariants)**.

**Change-Control Rule:**
- Every invariant listed in `README.md` is a hard constraint. Do **not** weaken, bypass, or violate any of them as a workaround or feature enhancement.
- If a requested feature would alter or contradict any invariant (for example: changing migration behavior, adding network/cloud features, adding permissions, or altering what data is stored/exported):
  1. **Stop and obtain explicit human approval** before implementing the change. Flag it as something that would flag an invariant.
  2. **Update `README.md`** (and `PRIVACY.md` if data handling, backups, or permissions change) in the same change set so documentation remains strictly honest.

## 2. Agent Workflow Notes

- See **`README.md` → [Tech Stack & Development](README.md#tech-stack--development)** for architecture, migration, and build/test details.
- Verify changes with `gradle :app:testDebugUnitTest`. Do not run `connectedAndroidTest` or `adb` in headless environments lacking an attached emulator/device.

