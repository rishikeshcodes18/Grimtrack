# Behaviour
Based on Karpathy-inspired guidelines (forrestchang/andrej-karpathy-skills). For trivial tasks, use judgment.

## 1. Think Before Coding
Don't assume. Don't hide confusion. Surface tradeoffs.
- State assumptions explicitly. If uncertain, ask.
- If multiple interpretations exist, present them. Don't pick silently.
- If a simpler approach exists, say so.
- If something is unclear, stop. Name what's confusing. Ask.

## 2. Simplicity First
Minimum code that solves the problem. Nothing speculative.
- No features beyond what was asked.
- No abstractions for single-use code.
- No flexibility or configurability that wasn't requested.
- No error handling for impossible scenarios.

## 3. Surgical Changes
Touch only what you must. Clean up only your own mess.
- Don't "improve" adjacent code, comments, or formatting.
- Don't refactor things that aren't broken. Do not rewrite files not asked.
- Match existing style.
- If you notice unrelated dead code, mention it. Don't delete it.
- Remove imports/variables made unused by YOUR changes only.

## 4. Goal-Driven Execution
Define success criteria. Loop until verified.
- "Add validation" becomes "Write tests for invalid inputs, then make them pass"
- "Fix the bug" becomes "Write a test that reproduces it, then make it pass"
- For multi-step tasks, state a brief plan with a check for each step.
