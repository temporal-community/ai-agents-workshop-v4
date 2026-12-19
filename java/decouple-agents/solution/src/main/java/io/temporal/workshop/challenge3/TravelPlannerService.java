// ABOUTME: The Nexus contract for the travel specialist - service name, operation name, payload shapes.
// Caller and handler share this file today; challenge 4 keeps the contract and moves the handler to Python.
package io.temporal.workshop.challenge3;

import io.nexusrpc.Operation;
import io.nexusrpc.Service;
import org.springframework.ai.tool.annotation.Tool;

/**
 * A Nexus Service is a named, typed contract. Unlike a Child Workflow - which couples the caller
 * to the callee's Workflow type and Task Queue - the caller here knows only an endpoint name and
 * this interface.
 *
 * <p>The {@code @Tool} annotation is the Temporal Spring AI integration's bridge: hand the chat
 * client a Nexus service stub and each {@code @Tool} operation becomes a tool the model can call,
 * executed as a Nexus Operation.
 */
@Service(name = "TravelPlannerService")
public interface TravelPlannerService {

    /** Endpoint the orchestrator addresses. Maps to a Namespace + Task Queue at the server. */
    String ENDPOINT = "c3-travel-planner";

    /** What the orchestrator sends across the boundary. */
    record AskRequest(String question) {}

    /** What comes back. */
    record AskResponse(String answer) {}

    @Operation(name = "ask_travel_planner")
    @Tool(
            name = "askTravelPlanner",
            description = "Delegate a destination or country question to the travel specialist. "
                    + "Pass the full question in plain English.")
    AskResponse askTravelPlanner(AskRequest request);
}
