# Comment policy

Comments are a last resort. Every comment gets classified and acted on. Decisions live in ADRs, and the code keeps a one-line pointer to the ADR. Nothing in a comment excuses a workaround.

Adapted from Matt Pocock's comment-audit approach. One change: decision comments are reduced to a pointer instead of deleted.

## The four kinds

| Kind | What it is | Action |
|---|---|---|
| Tautology | Restates what the code already says | Delete |
| Stale | No longer true | Delete |
| Excuse | Explains a hack or workaround | Delete the comment, open an issue to fix the hack |
| Decision | Explains why a choice was made | Move the reasoning to an ADR, replace the comment with a pointer |

If a comment fits two kinds, use the stricter action (delete beats keep).

## Pointer format

The pointer is one line and holds no reasoning, so there is nothing in it to go stale.

```
// ADR 0042
// ADR 0042: retry budget
```

Rules:
- No explanation after the number. The ADR is the explanation.
- Place it directly above the code the decision shaped.
- One pointer per decision per location. Do not repeat it on every line.
- If the ADR is deleted or superseded, repoint or remove every pointer to it in the same PR.

## Excuse comments

A comment beside a workaround acts as a fig leaf. It makes the hack feel acceptable, so agents and humans build around it.

1. Delete the comment.
2. Open an issue describing the hack and what a proper fix looks like. Link it in the PR.
3. If on review the workaround is deliberate, surprising and hard to reverse, it is a decision. Treat it as a Decision comment instead.

## ADRs

Write an ADR only for decisions that are both surprising and hard to reverse. Most decisions do not need one.

- Short and sharp. A few lines of context, the decision, the options rejected.
- Location: `docs/adr/NNNN-short-title.md`, numbered in order.
- Supersede instead of editing history. Mark the old one superseded and link the new one.
- Purpose: agents and new humans can see why things are the way they are, and stop re-proposing options already explored.

Minimal template:

```
# NNNN Title

Status: accepted | superseded by NNNN

Context: what forced a choice (2-3 lines)
Decision: what we chose
Rejected: options we ruled out, one line each
```

## Out of scope

Do not classify or touch:
- Generated files
- License headers
- Tool directives (`eslint-disable`, `@ts-expect-error`, `/// <reference>`, and similar)

Doc comments on public APIs (JSDoc and similar) are not covered by this policy. Decide per repo.

## For agents

Writing new code:
- Do not add explanatory comments. Needing one is a signal to rename, extract, add a type, add a test or add a lint rule.
- If the urge is to explain a hack, fix the hack or open an issue.
- If the urge is to record a surprising, hard-to-reverse choice, write the ADR and add the pointer.

Auditing existing code:
1. List every comment in scope, excluding the out-of-scope items above.
2. Classify each as Tautology, Stale, Excuse or Decision.
3. Apply the action from the table.
4. Report counts per kind, the issues opened, and the ADRs created.
5. Be aggressive. When unsure between keep and delete, delete. Git history keeps the old text.

## For review

Reject a PR if it:
- Adds a comment that restates code or excuses a workaround
- Adds a decision comment with reasoning inline instead of an ADR pointer
- Leaves a pointer to an ADR that does not exist or was deleted
