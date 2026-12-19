# Java port — maintainer notes

Not learner-facing. The lab's Editor tab is rooted at `decouple-agents/`, so nothing
here reaches an attendee.

## Provenance

`decouple-agents/` is the Java port of the workshop, modelled on the TypeScript port in
`../typescript/` (same four challenges, same prompts, same Instruqt shape) rather than on the
Python original directly. It is a rewrite, not a transliteration.

The four challenges map as: 1 <- demo2, 2 <- demo4, 3 <- demo5, 4 <- demo6b's premise
inverted - a Java orchestrator calling a Python Strands specialist behind a Nexus handler, the
same `python-travel-planner/` the TypeScript port uses.

Learner-facing files never mention that this is a port, for the reason given in
`../typescript/README.md`.

## Stack

| | Version | Why |
|---|---|---|
| Temporal Java SDK | 1.42.0 | current |
| `io.temporal:spring-ai` | 0.1.1 | the Temporal Spring AI integration, now in `temporalio/ai-integrations`; public preview |
| Spring AI | 2.0.4 | what `spring-ai` 0.1.x is built against |
| Spring Boot BOM | 4.0.11 | dependency alignment only - there is no Spring Boot application |
| Java | 21 | |
| Temporal CLI | 1.10.2 | earlier versions render the Temporal UI badly in Chrome |
| Python `temporalio` | 1.38.0 | needs Python 3.11+, hence Ubuntu 24.04 in the sandbox |

`io.temporal:temporal-spring-ai` - what `demo6b`'s Java travel planner uses - is retired. Its
last releases are relocation POMs pointing at `io.temporal:spring-ai`. The 0.1.x line is
Spring AI 2.0 / Boot 4.0; `ai-integrations` `main` has moved to Spring AI 2.1 / Boot 4.2 and is
unreleased at the time of writing. Moving to it means bumping all three together.

## Deliberate differences from the TypeScript port

- **No Spring Boot.** Each Worker builds `SpringAiPlugin` by hand and registers it on the
  `WorkflowClient` (client plugins propagate to every `WorkerFactory` built from that client).
  That keeps TODO 3 a visible, one-argument change, the Java counterpart of TypeScript's
  "register the plugin on the Worker".
- **No client-side plugin.** The Java plugin does nothing for a client that only starts
  Workflows, so there is no counterpart to TypeScript's TODO 5.
- **Human in the loop has no `continueAsNew`.** The Spring AI integration runs a plain
  `@Tool` object on the Workflow thread, so `bookTrip` parks on `Workflow.await` *inside the
  tool call* and returns once the Signal arrives. One Execution, and the conversation never
  needs serializing. The TypeScript port needs the interruption / `RunState` /
  `continueAsNew` dance because the OpenAI Agents SDK's approval flow ends the run.
- **11 TODOs, not 15.** No client plugin (above), no "create a second Worker" TODO (a
  missing specialists Worker is a silent hang, and every TODO here fails loudly by name), and
  no "build the model" TODO: `ModelProvider` ships finished, because typing an
  `OpenAiChatModel` builder teaches Spring AI, not Temporal. Challenge 1 asks the attendee to
  read its one Temporal-relevant line, `maxRetries(0)`, instead.
- **TODO comments are specs, not answers.** Each says what to achieve, names the API to reach
  for or the nearby code to copy, and gives the constraint people get wrong. It does not
  contain the finished code; `solution/` does. Challenge 1 follows this; challenges 2-4 still
  have the answer in the comment and need the same treatment.
- **Tool errors reach the model.** Spring AI's default turns a tool's exception message into
  the tool result. An open TODO 6, or a wrong operation name in TODO 9, therefore shows up as
  the agent saying a specialist is unavailable, not as a crash. The assignments say so.
- **No MCP, no network control panel** - for the reasons in `../typescript/README.md`. The
  integration ships `McpPlugin`, and challenge 1's assignment says where an MCP server would
  fit; it could come back as a fifth challenge.

## Testing

- `cd decouple-agents/solution && mvn test` runs one test per challenge against
  `ScriptedChatModel`, a fake that replays scripted tool calls and answers. No API key. It
  proves the Temporal side: tool calls become Activities, the approval pause holds until the
  Signal, and triage reaches its specialists by Child Workflow and Nexus. The image build runs
  it, so a broken port fails the build.
- The cross-language contract (Java record <-> Python dataclass over Nexus) was checked by hand
  against a dev server with the Python handler's LLM Activity stubbed out.
- `cd instruqt && instruqt track test` runs every solve script against a real sandbox and a
  real model. It needs the image pushed and the slug created on Instruqt.

## Build and deploy

See the header of `sandbox/Dockerfile` (build context is `java/`) and `instruqt/config.yml`
(pin the image by digest). `instruqt/justfile` has `create`, `validate` and `test`.
