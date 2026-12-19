# Python travel planner

A [Strands Agents SDK](https://strandsagents.com/) travel planner, put behind a Temporal
**Nexus Operation** so the Java orchestrator in challenge 4 can call it.

| File | What it is |
|---|---|
| `travel_planner.py` | The Strands agent. Zero Temporal imports — another team's code. |
| `travel_planner_service.py` | The Nexus contract, the Workflow, the Activity that runs the agent, and the Operation handler. |
| `worker.py` | A plain Temporal Python Worker on `c4-python-travel-planner-tq`. |

## The contract

Java and Python share no code. These strings are the entire agreement:

| | Java (`src/main/java/io/temporal/workshop/challenge4/TravelPlannerService.java`) | Python (`travel_planner_service.py`) |
|---|---|---|
| Service name | `@Service(name = "TravelPlannerService")` | `@nexusrpc.service class TravelPlannerService` |
| Operation name | `@Operation(name = "ask_travel_planner")` | attribute `ask_travel_planner` |
| Request | `record AskRequest(String question)` | `@dataclass class AskRequest: question: str` |
| Response | `record AskResponse(String answer)` | `@dataclass class AskResponse: answer: str` |
| Endpoint → queue | endpoint `c4-travel-planner` | Worker on `c4-python-travel-planner-tq` |

## Run

```bash
uv sync
export OPENAI_API_KEY=...      # injected by the lab
export OPENAI_BASE_URL=...     # optional; any OpenAI-compatible endpoint
export OPENAI_MODEL=gpt-6-luna     # optional
uv run python worker.py
```

## Durability, honestly

Strands has no Temporal integration, so the whole agent loop runs inside a single Activity.
Temporal retries that Activity if the Worker dies, but every LLM and tool call inside it re-runs.
Compare with the Java specialists, where the Temporal Spring AI plugin makes each model call its
own Activity. Coarse durability from an agent nobody wrote with Temporal in mind is still a real
win — and the orchestrator cannot tell the difference.
