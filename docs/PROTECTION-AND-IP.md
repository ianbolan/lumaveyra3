# LUMAVEYRA — Source Protection and Intellectual Property Record

Last updated: 2026-12-21

## Canonical source repository
- Repository: https://github.com/ianbolan/lumaveyra3
- Owner: ianbolan GitHub account
- Primary development branch: `main`

## Preservation rules
1. Commit every meaningful source change with a descriptive message.
2. Do not force-push, rewrite, or delete published history.
3. Before risky or broad changes, create a dated backup branch from the current known-good commit.
4. Keep stable release tags for tested milestones and retain build artifacts where available.
5. Build and test changes before describing them as working or release-ready.
6. Keep secrets, signing keys, passwords, private customer data, and API credentials out of source control. Store them in appropriate secure secret storage and maintain secure offline recovery copies of signing material.
7. Review dependencies and record their versions and licences. Do not assume third-party components are owned by LUMAVEYRA.
8. Preserve assessment logic, system-setting integrations, and existing working behaviour when adding new capabilities. Use focused changes and verify regressions.

## Intellectual property
LUMAVEYRA's original source code, original designs, assessment logic, algorithms, documentation, brand assets, and technical know-how should be tracked as project intellectual property, subject to applicable law and any third-party rights or licences. Maintain dated commits and design records as evidence of development history. This record is not a legal registration or a substitute for legal advice.

## Release and recovery
For each stable milestone:
- Record the exact commit SHA.
- Create a versioned Git tag.
- Retain the matching source state and successful build artifact.
- Keep an additional independent backup outside the live working branch/repository where practical.
- Test restoration from backups periodically.

## Product boundary
The Android app and any future licensable SDK/platform technology are related but distinct deliverables. Document reusable technology interfaces and dependencies separately as they mature. Do not claim cross-app text replacement or other capabilities until implemented and tested on supported devices.
