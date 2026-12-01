---
description: Full flow for one module: plan, build, test, review
---
Module: $ARGUMENTS

1. Use the planner agent for this module. Show me its summary and open questions. STOP and wait for my OK.
2. After my OK, use the coder agent to build docs/plan.md.
3. Use the test-runner agent. If tests fail, send the failures to the coder agent. Max 3 loops, then stop and show me the failures.
4. When tests pass, use the reviewer agent.
5. Show me only the reviewer's issues. Do not fix anything without my OK.
