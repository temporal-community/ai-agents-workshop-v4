---
slug: multi-agent
id: wipj18ic7jyd
type: challenge
title: Multi-Agent
teaser: A triage agent that answers nothing itself. Two specialists, two Workflow
  Executions, two different ways of reaching them.
notes:
- type: text
  contents: |-
    # One agent with twelve tools is a monolith

    Give one agent every tool you own and you get a long system prompt, a
    model that picks the wrong tool, a deploy that touches everything, and
    an Event History nobody can read.

    Split it. A triage agent that routes, and specialists that each know
    one domain and own their own tools.
- type: text
  contents: |-
    # Two boundaries, deliberately different

    The weather specialist is reached as a Child Workflow. The caller
    names the Workflow interface and the Task Queue it runs on - a tight
    coupling, and fine inside one team.

    The travel specialist is reached over a Nexus Operation. The caller
    names an endpoint and an operation, and nothing else. It does not know
    the Workflow type, the Namespace, the Task Queue - or, as the next
    challenge shows, the language.
tabs:
- id: xsmyvspm6zfk
  title: Workers
  type: terminal
  hostname: workshop
  workdir: /root/workshop/decouple-agents/exercise
- id: sz5we3tk05r8
  title: Client
  type: terminal
  hostname: workshop
  workdir: /root/workshop/decouple-agents/exercise
- id: oflwrvxjo76o
  title: Temporal UI
  type: service
  hostname: workshop
  port: 8233
- id: gryycsyxcnze
  title: Editor
  type: service
  hostname: workshop
  path: /?folder=/root/workshop/decouple-agents
  port: 8080
difficulty: basic
timelimit: 2400
enhanced_loading: null
---

# Multi-Agent

> [!NOTE]
> **Your tabs.**
> - [button label="Workers" background="#444CE7"](tab-0) - one process, two Workers, two Task Queues.
> - [button label="Client" background="#444CE7"](tab-1) - registers the Nexus endpoint, then asks a question.
> - [button label="Temporal UI" background="#444CE7"](tab-2) - Event History. This is where the challenge pays off.
> - [button label="Editor" background="#444CE7"](tab-3) - VS Code, open on the whole workshop.

> [!WARNING]
> You work in `exercise/`. `solution/` sits beside it with identical filenames - check the editor's title bar before you type.

This challenge needs **TODO 1** (`WeatherActivities.java`) from challenge 1.

## The shape you are building

Three Workflow Executions per question, on two Task Queues:

| Agent | Task Queue | Reached by | Event in the caller's history |
|---|---|---|---|
| Triage orchestrator | `c3-orchestrator-tq` | the client | - |
| Weather specialist | `c3-specialists-tq` | Child Workflow | `StartChildWorkflowExecution` |
| Travel specialist | `c3-specialists-tq` | Nexus Operation | `NexusOperationScheduled` |

The orchestrator's agent code cannot tell the two apart. Both are just tools it can call.

## The three TODOs

**TODO 6** - `exercise/.../challenge3/TriageAgentWorkflowImpl.java`

Make the weather tool start a Child Workflow. `WeatherSpecialistTool` is a plain object with a `@Tool` method, so - like challenge 2's booking tool - it runs on the Workflow thread, and Workflow code may start a Child Workflow. Every call the model makes here becomes a full Workflow Execution with its own history, its own retries and its own Task Queue.

Note the Workflow ID: `Workflow.randomUUID()`, not `UUID.randomUUID()`. Workflow code must produce the same values on replay as it did the first time, so a fresh random UUID is a correctness bug, not a style preference.

**TODO 7** - `exercise/.../challenge3/TriageAgentWorkflowImpl.java`

The caller side of Nexus: a Nexus service stub for `TravelPlannerService`. Open that interface and look at its one method - it has a Nexus `@Operation` annotation *and* a Spring AI `@Tool` annotation. Hand the stub to `defaultTools(...)` and the model sees a tool; call it and Temporal runs a Nexus Operation.

Compare TODO 7 with TODO 6 line by line. TODO 6 names a Workflow interface and a Task Queue. TODO 7 names an endpoint and an operation. That difference is the whole point, and the next challenge cashes it in.

**TODO 8** - `exercise/.../challenge3/TravelPlannerServiceImpl.java`

The callee side of the contract. A Workflow-run Operation starts a Workflow and completes when that Workflow does - however long it takes - and the caller sees a single scheduled/completed pair for the whole thing.

> Stuck? The same files under `solution/` are the answer.

Read `exercise/.../challenge3/WorkerApp.java` while you are there. It builds two Workers on two Task Queues: the orchestrator's, and the specialists', which carries the specialists' Activities and the Nexus handler. They share a process here only for convenience - they are separate deployments in every way that matters.

## Start the Workers

Click the [button label="Workers" background="#444CE7"](tab-0) terminal.

```bash,run
./run c3:worker
```

It prints `Challenge 3 Workers polling c3-orchestrator-tq and c3-specialists-tq` and then keeps running.

> **If it exits with `TODO 8: start TravelSpecialistWorkflow`:** Java asks each Nexus handler for its operations when the Worker registers it, so an unfinished handler stops the Worker before it starts.

## Run it

Click the [button label="Client" background="#444CE7"](tab-1) terminal.

```bash,run
./run c3:client "What's the weather in Monaco, and what should I know about visiting?"
```

The client first prints `Created Nexus endpoint c3-travel-planner -> c3-specialists-tq`. An endpoint is server-side routing: a name callers use, resolved to a Namespace and a Task Queue. Creating it is normally an operator action - the client does it here so you do not have to leave the terminal.

Then you get one answer combining conditions in Monaco and what the place is like.

> **If the answer says the weather specialist is unavailable:** TODO 6 is still open. Spring AI hands a tool's exception message back to the model as the tool's result, so the model read `TODO 6: run WeatherSpecialistWorkflow as a Child Workflow` and did its best without it. The same thing happens to any tool that fails - a failing tool is information for the model, not a crash.
>
> **If the client waits and the Workers terminal repeats `TODO 7`:** the orchestrator throws before its first model call, and Temporal keeps retrying it. Fix it, restart the Workers, and the waiting client gets its answer.

> **Predict before you look:** you are about to see three Workflow Executions. One specialist will appear in the orchestrator's history as a Child Workflow and one as a Nexus Operation. Which is which - and could you tell from the orchestrator's agent code?

## Read the Event History

Click the [button label="Temporal UI" background="#444CE7"](tab-2) tab. There are **three** Executions from that one question.

Open the orchestrator's history:

- `StartChildWorkflowExecution` -> `ChildWorkflowExecutionStarted` -> `ChildWorkflowExecutionCompleted` for the weather specialist
- `NexusOperationScheduled` -> `NexusOperationStarted` -> `NexusOperationCompleted` for the travel specialist
- the `CallChatModel` Activities that decided to route, and the one that composed the final answer

Then open the two specialist Executions. Each has its own complete history: its own model calls, its own tool Activities, its own retry behaviour. A failure inside the weather specialist is a fact about the weather specialist, not about the request.

## Break it: how far does a failure spread?

**1.** In the [button label="Client" background="#444CE7"](tab-1) terminal, ask something that needs both specialists:

```bash,run
./run c3:client "What's the weather in Reykjavik, and what should I know about visiting Iceland?"
```

**2.** While it is running, go to the [button label="Workers" background="#444CE7"](tab-0) terminal and press **Ctrl+C**. Both Workers die at once - orchestrator and specialists.

**3.** Look at the [button label="Temporal UI" background="#444CE7"](tab-2) tab. Every Execution that had started is still **Running**, each frozen at whatever step it had reached. They stopped at different points, because they are genuinely independent.

**4.** Before you restart anything:

> The orchestrator is waiting on a Child Workflow that is itself waiting on an Activity. Several histories, several positions. When Workers come back, who tells the orchestrator where to resume?

<details>
<summary>Answer</summary>

Nobody has to. Each Execution carries its own answer.

Every one of them is resumed the same way and independently: a Worker picks up its Workflow Task, replays that Execution's own history to rebuild its state, and continues from the first step that has no recorded result. The orchestrator does not need to know how far the child got, only that it has not completed yet - and when it does, that completion arrives as an event in the orchestrator's history like any other.

Which is the operational argument for splitting agents across Workflow boundaries, on top of the architectural one. Written as three method calls in one JVM, a failure anywhere unwinds the whole request and the model calls you already paid for go with it. Here the blast radius of a failure is the specialist that owns the thing that failed.

</details>

**5.** Restart both Workers in the [button label="Workers" background="#444CE7"](tab-0) terminal:

```bash,run
./run c3:worker
```

Every Execution resumes, the orchestrator gets both answers, and the [button label="Client" background="#444CE7"](tab-1) terminal prints the combined reply.

## Try more prompts

Click the [button label="Client" background="#444CE7"](tab-1) terminal.

```bash,run
./run c3:client "What should I know about visiting Suzuka Circuit?"
```

That one needs only the travel specialist. Check the orchestrator's history: no `StartChildWorkflowExecution` at all. The triage agent routed to one specialist because that is all the question needed.

Click **Check** when you have run at least one question through both specialists.
