# AI Usage Policy & Guidelines

AI coding assistants are standard developer tools - like IDEs, linters, compilers, and debuggers. Used thoughtfully, they help contributors move faster on boilerplate, tests, refactoring, and documentation while keeping focus on architecture, reliability, and user experience.

## Accepted Use Cases
- Generating boilerplate UI, models, or test cases.
- Refactoring and cleaning up repetitive code.
- Researching platform APIs and troubleshooting build errors.
- Drafting documentation updates.

## Human Ownership & Review Rules
1. **100% Human Accountability**: Every contributor owns every line in their pull request.
2. **Review & Test Everything**: Inspect generated changes line-by-line and run relevant Gradle tests (and manual verification for UI/runtime changes) before submitting.
3. **Respect Project Architecture**: Follow existing module boundaries (`:core`, `:designsystem`, `:desktop`, `:app`), GPL-3.0 licensing, and Web Admin token rules (`blockforge-m3-tokens.css`).
4. **No Unreviewed Bot PRs**: Unsolicited automated bot pull requests without active human review and participation will be closed.
