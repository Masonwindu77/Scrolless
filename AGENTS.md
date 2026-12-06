# Agent instructions

## Say why
- Every issue, pull request and commit body says why: who hit what, and why it matters to them. Then what changes.
- Write for a person who has not seen the code. Use plain words, and name what the user sees before naming classes or view IDs.
- In pull requests, start with a "Why" section, before "What changes" and "Testing".
- Don't invent a reason. If you don't know why something is wanted, ask the owner.
- Keep the reason out of code comments (see below). The public repo rules in specs/reel-counter/plan.md still apply.

## Comments
- Do not add explanatory comments. Needing one means rename, extract, or add a type, test or lint rule.
- Classify any comment you touch. Restates the code or stale: delete. Explains a workaround: delete it and open an issue to fix the hack. Explains a surprising, hard-to-reverse decision: write an ADR in docs/adr/ and leave a one-line pointer (`// ADR 0042`) with no reasoning.
- Repoint or remove pointers when an ADR is deleted or superseded.
- Full policy, ADR template and audit steps: docs/comments-policy.md

