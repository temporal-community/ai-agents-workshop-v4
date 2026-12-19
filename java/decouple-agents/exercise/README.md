# Exercise

Work through the `TODO`s in order. They are numbered `1..11` across the whole tree, in the order you
meet them. Each one sits on the code it changes. `mvn compile` passes at every point — a TODO you
have not done yet is a stub that throws at runtime, by name, not a compile error.

Setup, run commands and what to look for in the Temporal UI are in [`../README.md`](../README.md).

## Challenge 1 — a Spring AI agent, made durable

| # | File | What you write |
|---|---|---|
| 1 | `src/main/java/io/temporal/workshop/shared/WeatherActivities.java` | Annotate `getCoordinates` and `getWeather` with `@Tool`. |
| 2 | `src/main/java/io/temporal/workshop/challenge1/WeatherAgentWorkflowImpl.java` | Create the agent with `TemporalChatClient` and `ActivityChatModel`. |
| 3 | `src/main/java/io/temporal/workshop/challenge1/WorkerApp.java` | Register `SpringAiPlugin`. |

## Challenge 2 — human in the loop

| # | File | What you write |
|---|---|---|
| 4 | `src/main/java/io/temporal/workshop/challenge2/TripApprovalWorkflowImpl.java` | Park on `Workflow.await(() -> approved)` before the booking. |
| 5 | `src/main/java/io/temporal/workshop/challenge2/ClientApp.java` | Send the `approve` Signal. |

## Challenge 3 — multi-agent

| # | File | What you write |
|---|---|---|
| 6 | `src/main/java/io/temporal/workshop/challenge3/TriageAgentWorkflowImpl.java` | Run the weather specialist as a Child Workflow. |
| 7 | `src/main/java/io/temporal/workshop/challenge3/TriageAgentWorkflowImpl.java` | Reach the travel specialist through a Nexus service stub. |
| 8 | `src/main/java/io/temporal/workshop/challenge3/TravelPlannerServiceImpl.java` | Start the specialist's Workflow from the Nexus Operation. |

## Challenge 4 — heterogeneous agents

| # | File | What you write |
|---|---|---|
| 9 | `src/main/java/io/temporal/workshop/challenge4/TravelPlannerService.java` | Name the operation to match Python's, byte for byte. |
| 10 | `src/main/java/io/temporal/workshop/challenge4/TriageAgentWorkflowImpl.java` | Point the travel tool at the Nexus Operation. |
| 11 | `src/main/java/io/temporal/workshop/challenge4/ClientApp.java` | Route the endpoint to the Python Worker's Task Queue. |

The Python side in `python-travel-planner/` is finished — read it, run it, do not edit it.

`shared/ModelProvider.java` is finished: it reads `OPENAI_API_KEY`, `OPENAI_BASE_URL` and `OPENAI_MODEL`.

Stuck? The same file in `../solution/` is the answer.
