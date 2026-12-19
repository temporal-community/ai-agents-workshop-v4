# Solution

The finished tree. Same layout as `../exercise/`, with every TODO done.

Setup, run commands and what to look for in the Temporal UI are in [`../README.md`](../README.md).

`mvn test` runs a test per challenge against a scripted fake model, so it needs no API key. Each one
proves the Temporal side of that challenge: tool calls become Activities, the approval pause holds
until the Signal, and the triage agent reaches its specialists over a Child Workflow and Nexus.
