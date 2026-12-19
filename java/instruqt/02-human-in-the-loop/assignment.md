---
slug: human-in-the-loop
id: kadql1vaxni9
type: challenge
title: Human in the Loop
teaser: The agent proposes something irreversible and stops, mid-tool-call. A Signal
  from a human releases it.
notes:
- type: text
  contents: |-
    # Some tool calls should not happen unsupervised

    Reading an API is one thing. Spending someone's money is another.

    An agent that can book a trip needs a person between the model's
    decision and the side effect - and that person may take five minutes,
    or go to lunch and come back tomorrow.
- type: text
  contents: |-
    # Three pieces, and none of them is a poll

    The `bookTrip` tool is a plain Java object, so it runs on the Workflow
    thread. It records the proposal and parks on `Workflow.await`. The
    Workflow is Running, and it is holding nothing: no thread, no Worker,
    no memory.

    A Query lets the client read the proposal. A Signal carries the human's
    verdict in, and the tool call that was waiting simply returns.
tabs:
- id: bnxxx93xi1ey
  title: Worker
  type: terminal
  hostname: workshop
  workdir: /root/workshop/decouple-agents/exercise
- id: auhswjouwav4
  title: Client
  type: terminal
  hostname: workshop
  workdir: /root/workshop/decouple-agents/exercise
- id: zzuhrvdkec9h
  title: Temporal UI
  type: service
  hostname: workshop
  port: 8233
- id: aob8tf7ybwy4
  title: Editor
  type: service
  hostname: workshop
  path: /?folder=/root/workshop/decouple-agents
  port: 8080
difficulty: basic
timelimit: 2400
enhanced_loading: null
---

# Human in the Loop

> [!NOTE]
> **Your tabs.**
> - [button label="Worker" background="#444CE7"](tab-0) - the Worker for this challenge's Task Queue.
> - [button label="Client" background="#444CE7"](tab-1) - starts the request, and is where you approve it.
> - [button label="Temporal UI" background="#444CE7"](tab-2) - Event History.
> - [button label="Editor" background="#444CE7"](tab-3) - VS Code, open on the whole workshop.

> [!WARNING]
> You work in `exercise/`. `solution/` is the finished copy and is right next to it in the file tree with all the same filenames - check the editor's title bar before you type.

This challenge needs **TODO 1** (`WeatherActivities.java`) from the previous challenge. It is shared by all four challenges, so if you skipped challenge 1, do it now.

## First, watch it misbehave

Change nothing yet. The agent already has a `bookTrip` tool and nobody is supervising it.

Click the [button label="Worker" background="#444CE7"](tab-0) terminal.

```bash,run
./run c2:worker
```

Then the [button label="Client" background="#444CE7"](tab-1) terminal.

```bash,run
./run c2:client "Book me a trip to Barcelona on 2026-09-15."
```

It shows you the agent's proposal and asks `Approve the booking? [y/N]`. Answer **n**.

Now open the [button label="Temporal UI" background="#444CE7"](tab-2) tab and find that Workflow. It is **Completed**. Its history contains a `BookTrip` Activity, with a confirmation number in the result.

You said no. It booked the trip anyway. The prompt was theatre - the client asked you *after* the agent had already acted, because nothing in the Workflow was waiting for your answer.

## The two TODOs

**TODO 4** - `exercise/.../challenge2/TripApprovalWorkflowImpl.java`

One line in the `bookTrip` tool, before the booking: `Workflow.await(() -> approved)`. It is the difference between the two behaviours you are comparing.

Look at what kind of tool this is. The weather tools are Activity stubs, so they run on the Worker as Activities. `ApprovalGatedBooking` is a plain object with a `@Tool` method, and the Temporal Spring AI integration runs a plain tool directly on the Workflow thread - which is exactly what lets it wait. The model asked for a tool call; the tool call does not return until a human has spoken; the conversation is frozen, intact, mid-call.

And `Workflow.await` is not a sleeping thread. The Workflow Task completes and the Worker walks away. Nothing polls, nothing is scheduled, and the state lives on the Temporal server. You could stop every Worker in the fleet and the parked run would be waiting when new ones came up.

**TODO 5** - `exercise/.../challenge2/ClientApp.java`

Deliver the verdict as a Signal. The choice of primitive is the lesson: a Signal is one-way and does not wait for a reply, which is exactly the shape of "I approve this" - a fact, not a question. The proposal travels the other way as a Query, which reads Workflow state and changes nothing.

> Stuck? The same files under `solution/` are the answer.

## Run it properly

Restart the Worker so it picks up your edits. In the [button label="Worker" background="#444CE7"](tab-0) terminal press **Ctrl+C**, then:

```bash,run
./run c2:worker
```

In the [button label="Client" background="#444CE7"](tab-1) terminal:

```bash,run
./run c2:client "Book me a trip to Barcelona on 2026-09-15."
```

This time, before you answer, switch to the [button label="Temporal UI" background="#444CE7"](tab-2) tab. The Workflow is **Running** and there are no pending Activities at all. It has stopped, on purpose, and is costing nothing.

Go back to the [button label="Client" background="#444CE7"](tab-1) terminal and answer **y**. The agent finishes and prints its confirmation.

## Read the Event History

Back in the [button label="Temporal UI" background="#444CE7"](tab-2) tab, open the Workflow you just ran:

- the model calls and the weather tools, as before
- then **nothing**, for however long you took to decide
- `WorkflowExecutionSignaled` - your approval
- the `BookTrip` Activity, running exactly once, *after* the Signal
- one last `CallChatModel` composing the answer

There is no `BookTrip` before the Signal. The tool call that proposed it was waiting the whole time, and when the Signal arrived it carried on from the line after `Workflow.await` and returned the booking to the model.

## Break it: nobody is holding this

**1.** In the [button label="Client" background="#444CE7"](tab-1) terminal, start a fresh request:

```bash,run
./run c2:client "Book me a trip to Tokyo on 2026-11-02."
```

**2.** Answer **n**. The client prints the Workflow ID and the command to release it later. Copy that ID.

**3.** Go to the [button label="Worker" background="#444CE7"](tab-0) terminal and press **Ctrl+C**. There is now no Worker running for this challenge at all.

**4.** Check the [button label="Temporal UI" background="#444CE7"](tab-2) tab. The Workflow is still **Running**.

**5.** Before you bring anything back, answer this:

> There is no process anywhere holding this conversation, and no timer counting down. What exactly is "Running"?

<details>
<summary>Answer</summary>

A row on the Temporal server, and a history of everything that happened up to the pause.

`Workflow.await(...)` is not a sleep and not a poll. When the Workflow reached it, the Worker finished its Workflow Task and was free to forget the Workflow existed. Nothing is scheduled, nothing is waiting on a socket, nothing consumes memory per parked run. That is why a queue of ten thousand pending approvals is unremarkable and a thread-per-pending-approval design is not.

The Signal is what wakes it. When one arrives the server schedules a Workflow Task, and some Worker - any Worker on that Task Queue, not the one that started it - replays the history to rebuild the state, including the half-finished tool call, and carries on from the line after the `await`.

This is also why the human can take as long as they need. Their attention is the one input an agent cannot retry its way around, and a system that gives up on them, or asks twice, stops getting used.

</details>

**6.** Start a Worker again in the [button label="Worker" background="#444CE7"](tab-0) terminal:

```bash,run
./run c2:worker
```

**7.** In the [button label="Client" background="#444CE7"](tab-1) terminal, release the parked run with the ID you copied:

```bash
./run c2:client --approve <workflow-id-from-step-2>
```

Answer **y**. The booking goes through and the answer prints - from a brand new Worker process that has never seen this conversation before.

Click **Check** when you have approved at least one booking.
