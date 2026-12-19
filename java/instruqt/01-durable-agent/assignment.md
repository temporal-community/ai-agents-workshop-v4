---
slug: durable-agent
id: 7cfeuwa9yylj
type: challenge
title: A Spring AI Agent, Made Durable
teaser: An ordinary Spring AI agent, running inside a Temporal Workflow. Every LLM
  call and every tool call becomes an Activity.
notes:
- type: text
  contents: |-
    # A plain agent loses everything when it fails

    A Spring AI agent runs a loop: ask the model, run the tool it asked
    for, feed the result back, repeat. It is a powerful loop, but it's
    also entirely in memory.

    If the JVM dies on step four, then you lose the three steps you already
    paid the model for (and any record of tool calls that already mutated
    state elsewhere).
- type: text
  contents: |-
    # What Temporal changes

    You build the `ChatClient` on `ActivityChatModel` instead of the real
    model. The loop is the same, but every model call and every tool call
    now runs as a Temporal Activity. Each one is recorded in the Event
    History, retried if it fails, and after a crash it is read back from
    history instead of being run again.

    The agent code itself barely changes.
tabs:
- id: pxvu2skdgba7
  title: Worker
  type: terminal
  hostname: workshop
  workdir: /root/workshop/decouple-agents/exercise
- id: yybdt1yok1dx
  title: Client
  type: terminal
  hostname: workshop
  workdir: /root/workshop/decouple-agents/exercise
- id: umexjsiozh63
  title: Temporal UI
  type: service
  hostname: workshop
  port: 8233
- id: uwxrybqh2a38
  title: Editor
  type: service
  hostname: workshop
  path: /?folder=/root/workshop/decouple-agents
  port: 8080
difficulty: basic
timelimit: 2400
enhanced_loading: null
---

# A Spring AI Agent, Made Durable

> [!NOTE]
> **Your tabs.**
> - [button label="Worker" background="#444CE7"](tab-0) - runs the Worker process. It blocks while it polls; that means it is working.
> - [button label="Client" background="#444CE7"](tab-1) - where you start Workflows.
> - [button label="Temporal UI" background="#444CE7"](tab-2) - the Event History of everything you run.
> - [button label="Editor" background="#444CE7"](tab-3) - VS Code, open on the whole workshop.

## Finding your way around

The [button label="Editor" background="#444CE7"](tab-3) tab opens `decouple-agents`, which holds two copies of the code:

- `exercise/` - **you work here.**
- `solution/` - the same code, finished. Open it from the file tree when you are stuck.

**To open a file, press Ctrl+P** (**⌘P** on a Mac) and type part of its name, such as `WeatherActivities`. Quick Open and search only show files in `exercise/`, so you won't land in the solution by accident. To jump straight to a TODO, press **Ctrl+Shift+F** (**⌘⇧F**) and search for it, for example `TODO 2`.

The editor saves as you type. There is no separate build step: `./run` compiles before it starts anything, and a compile error names the file and line.

## The three TODOs

Do them in order. Each one is a comment on the line it changes, describing what to write. If you get stuck, the same file in `solution/` has the answer.

**TODO 1** - `WeatherActivities.java`
<br>`exercise/src/main/java/io/temporal/workshop/shared/WeatherActivities.java`

Two of the four weather Activities already have a `@Tool` annotation. Add it to the other two. `@ActivityInterface` makes each method a Temporal Activity, and `@Tool` is what the model sees. The model picks a tool by its description, and when it calls one, the Workflow schedules the Activity and the Worker runs it.

**TODO 2** - `WeatherAgentWorkflowImpl.java`
<br>`exercise/src/main/java/io/temporal/workshop/challenge1/WeatherAgentWorkflowImpl.java`

Create the agent. If you have used Spring AI, this is the `ChatClient` you already know, with one difference: it starts from `TemporalChatClient` and uses `ActivityChatModel` as its model. Workflow code can't call a model directly, because that is network I/O and Workflow code has to replay the same way every time. `ActivityChatModel` sends each model call to an Activity instead.

**TODO 3** - `WorkerApp.java` (in `challenge1`)
<br>`exercise/src/main/java/io/temporal/workshop/challenge1/WorkerApp.java`

Register `SpringAiPlugin` on the client the Worker is built from. TODO 2 sends model calls to an Activity, and the plugin is what provides that Activity, backed by the real model. Without it, the Workflow sends model calls and no Worker is there to run them.

## Start the Worker

Click the [button label="Worker" background="#444CE7"](tab-0) terminal.

```bash,run
./run c1:worker
```

It prints `Challenge 1 Worker polling c1-durable-agent-tq` and then waits. That is correct - it is polling for work. Leave it running and move on.

> **If it exits instead:** read the error. `[ERROR]` lines from Maven mean an edit did not compile, and the message gives the file and line number.

## Run it

Click the [button label="Client" background="#444CE7"](tab-1) terminal.

```bash,run
./run c1:client "What is the weather in Barcelona?"
```

A few seconds later you get Barcelona's current conditions in plain text.

> **If the client just waits:** look at the [button label="Worker" background="#444CE7"](tab-0) terminal. If `TODO 2` keeps repeating there, the Workflow code is throwing, and Temporal keeps retrying it instead of failing your run. Fix the TODO, restart the Worker, and the waiting client gets its answer.
>
> **If the client fails with `Activity Type "CallChatModel" is not registered with a worker`:** TODO 3 is still open. The Workflow asked for a model call and no Worker offers one.
>
> **If the agent says it cannot look up the weather:** TODO 1 is still open. It can find your location, because those two tools were already annotated, but it has no way to look up a city or get a forecast.

## Read the Event History

Click the [button label="Temporal UI" background="#444CE7"](tab-2) tab and open the Workflow you just ran.

The agent's loop is all there:

- one `CallChatModel` Activity for each time the agent asked the model something
- one Activity for each tool the model called - `GetCoordinates`, then `GetWeather`
- the two alternate, because that is what an agentic loop does

You didn't write any code to schedule these. `ActivityChatModel` and the plugin did it.

## Who retries a failed model call?

Press **Ctrl+P**, open `ModelProvider.java`, and find this line:

```java
.maxRetries(0)
```

Spring AI's HTTP client normally retries failed requests on its own. This line turns that off.

> Suppose the model API returns a 503. With `maxRetries(0)`, what happens, and where can you see it? What would change if this line said `maxRetries(3)`?

<details>
<summary>Answer</summary>

With `maxRetries(0)`, the request fails, so the `CallChatModel` Activity fails, and Temporal retries the Activity using its retry policy. You can watch it happen: the Temporal UI shows the pending Activity with its attempt count and the last error.

With `maxRetries(3)`, the HTTP client retries inside a single Activity attempt, where Temporal can't see it. The Activity just looks slow. Worse, the two retry loops multiply: every Activity attempt makes up to four HTTP calls. They also share the Activity's timeout, which can run out partway through the client's retries.

Rule of thumb: when code runs inside an Activity, let Temporal own the retries.

</details>

## Break it

The claim is that this agent survives losing its process. Test it.

**1.** In the [button label="Client" background="#444CE7"](tab-1) terminal, ask a question that needs several steps:

```bash,run
./run c1:client "Compare the weather in Barcelona, Tokyo and Reykjavik right now."
```

**2.** While it is still working, go to the [button label="Worker" background="#444CE7"](tab-0) terminal and stop the Worker with **Ctrl+C**. That is the only process running your agent.

**3.** Switch to the [button label="Temporal UI" background="#444CE7"](tab-2) tab and find the Workflow. Its status is still **Running**, and the Client in tab-1 is still waiting. Nothing has failed.

**4.** Before you bring the Worker back, think about this:

> The process that was running the conversation is gone. When a new Worker picks it up, will the model be asked the first few questions again - and will you pay for them twice?

<details>
<summary>Answer</summary>

No. Every model call and tool call that finished is already in this Workflow's Event History, with its result.

When a Worker picks the Workflow up again, it *replays* it: it runs your Workflow code from the top, and whenever the code reaches a call that already has a result in history, Temporal returns that result instead of making the call again. Replay is fast and costs nothing. The first real call is the one that was in progress when you stopped the Worker.

That is what "durable agent" means. Crashes still happen, but a crash only costs you the step that was running.

</details>

**5.** Restart the Worker in the [button label="Worker" background="#444CE7"](tab-0) terminal:

```bash,run
./run c1:worker
```

Within a few seconds the conversation picks up where it stopped, and the [button label="Client" background="#444CE7"](tab-1) terminal prints the comparison. It is the same Workflow Execution you started before the crash.

## What you built

| | Plain Spring AI | With Temporal |
|---|---|---|
| Where the conversation lives | JVM memory | Event History on the server |
| Cost of a crash mid-run | the whole run | the one step in progress |
| Retries on a failing tool | you write them | the Activity's retry policy |
| Agent code changed | - | the model the `ChatClient` is built on |

## Where MCP would fit

Every tool here is a Java method with `@Tool` on it, and what you pass to `defaultTools(...)` decides how it runs: an Activity stub runs as Activities. An MCP server is just another source of tools. The Temporal Spring AI integration's `McpPlugin` runs each MCP call as an Activity too, so an MCP server's tools would show up in this history the same way `GetWeather` does.

Click **Check** when your agent has answered at least one question.
