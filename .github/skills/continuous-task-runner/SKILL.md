---
name: continuous-task-runner
description: Create a persistent session using a specified model (default GPT-5.2) that runs continuously until all tasks are completed. Use when you need uninterrupted, long-running task execution that continues even if the main session ends.
---

# Continuous Task Runner

This skill allows you to spawn a background sub-agent session that uses a specified AI model to run tasks continuously until completion. The session persists independently of the main chat session.

## How to Use

1. **Specify the model**: Choose the model to use (default is github-copilot/gpt-5.2). Other options include github-copilot/grok-code-fast-1 or other configured models.
2. **Define the task**: Provide a clear, detailed description of the task or tasks to be completed. The task should be self-contained and include completion criteria.

3. **Set timeout**: Optionally specify a maximum run time in seconds (default is 3600 seconds = 1 hour).

4. **Spawn the session**: Use the `sessions_spawn` tool to create the persistent runner.

## Example Usage

To run a continuous task with GPT-5.2:
- Use the specified model
- Execute the task continuously
- Run in the background
- Complete when the task is done or timeout is reached
- Ping back to this session when finished

## Parameters

- **model**: The AI model to use (e.g., github-copilot/gpt-5.2)
- **task**: Detailed description of what to accomplish
- **runTimeoutSeconds**: Maximum time to run (optional, default 3600)
- **thinking**: Thinking level (optional, default low)

## When to Use This Skill
Use this skill when:
- Tasks require extended processing time
- You need to continue work after ending the current session
- Complex multi-step tasks need uninterrupted execution
- Background processing is needed for data analysis, coding, or research

## Implementation Details

The skill uses OpenClaw's `sessions_spawn` functionality to create an isolated session that runs the task with the specified model. The session operates independently and reports back upon completion.