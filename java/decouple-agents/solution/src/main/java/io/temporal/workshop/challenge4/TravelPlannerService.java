// ABOUTME: The cross-language Nexus contract. The handler for this service is written in Python.
// Java and Python share no code - only the names and JSON shapes declared here.
package io.temporal.workshop.challenge4;

import io.nexusrpc.Operation;
import io.nexusrpc.Service;
import org.springframework.ai.tool.annotation.Tool;

/**
 * Every name below has a byte-for-byte counterpart in
 * {@code python-travel-planner/travel_planner_service.py}:
 *
 * <pre>
 *   service name    "TravelPlannerService"  &lt;-&gt; @nexusrpc.service class TravelPlannerService
 *   operation name  "ask_travel_planner"    &lt;-&gt; ask_travel_planner: nexusrpc.Operation[...]
 *   request field   question                &lt;-&gt; AskRequest.question
 *   response field  answer                  &lt;-&gt; AskResponse.answer
 * </pre>
 */
@Service(name = "TravelPlannerService")
public interface TravelPlannerService {

    /** Endpoint name; the server routes it to the Python Worker's Task Queue. */
    String ENDPOINT = "c4-travel-planner";

    /** Task Queue the Python Worker polls. Referenced only when creating the endpoint. */
    String PYTHON_TASK_QUEUE = "c4-python-travel-planner-tq";

    /** Wire shapes. The field names are the contract: Python's dataclass fields are the same. */
    record AskRequest(String question) {}

    record AskResponse(String answer) {}

    @Operation(name = "ask_travel_planner")
    @Tool(
            name = "askTravelPlanner",
            description = "Delegate a destination or country question to the travel specialist. "
                    + "Pass the full question in plain English.")
    AskResponse askTravelPlanner(AskRequest request);
}
