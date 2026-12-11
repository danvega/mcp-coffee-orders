package dev.danvega.coffee;

import java.util.List;
import java.util.Map;

import io.modelcontextprotocol.modern.McpSchema.CallToolOutcome;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;
import io.modelcontextprotocol.modern.McpSchema.ElicitFormRequest;
import io.modelcontextprotocol.modern.McpSchema.ElicitInputRequest;
import io.modelcontextprotocol.modern.McpSchema.InputRequiredResult;
import io.modelcontextprotocol.modern.McpSchema.TextContent;
import org.junit.jupiter.api.Test;
import org.springframework.ai.mcp.annotation.McpClientCapability;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.context.McpModernSyncRequestContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CoffeeToolsTest {

    CoffeeTools tools = new CoffeeTools(new CoffeeShop());

    @Test
    void asksForTheSizeAndMilk() {
        var ctx = client(null);

        CallToolOutcome outcome = tools.orderCoffee("Latte", ctx);

        assertThat(outcome).isInstanceOf(InputRequiredResult.class);
        var request = (ElicitInputRequest) ((InputRequiredResult) outcome).inputRequests().get("details");
        var form = (ElicitFormRequest) request.params();
        assertThat(form.requestedSchema().get("required")).isEqualTo(List.of("size", "milk"));
    }

    @Test
    void placesTheOrderWithTheAnswers() {
        var ctx = client(new CoffeeTools.OrderForm("accept", Map.of("size", "Large", "milk", "Oat")));

        CallToolOutcome outcome = tools.orderCoffee("Latte", ctx);

        assertThat(text(outcome)).isEqualTo("Order #1: Large Latte with oat milk, $4.50. Ready in 5 minutes.");
    }

    @Test
    void cancelsWhenTheUserDeclines() {
        var ctx = client(new CoffeeTools.OrderForm("decline", null));

        assertThat(text(tools.orderCoffee("Latte", ctx))).contains("cancelled");
    }

    @Test
    void rejectsDrinksThatAreNotOnTheMenu() {
        var ctx = client(null);

        assertThat(text(tools.orderCoffee("Mocha", ctx))).contains("don't have Mocha");
    }

    @Test
    void onlyClientsThatCanShowFormsCanOrder() throws NoSuchMethodException {
        var method = CoffeeTools.class.getMethod("orderCoffee", String.class, McpModernSyncRequestContext.class);

        assertThat(method.getAnnotation(McpTool.class).requiredCapabilities())
                .containsExactly(McpClientCapability.ELICITATION_FORM);
    }

    // A fake request context that holds the client's answers to our form (if any)
    private static McpModernSyncRequestContext client(CoffeeTools.OrderForm answers) {
        var ctx = mock(McpModernSyncRequestContext.class);
        when(ctx.inputResponse("details", CoffeeTools.OrderForm.class)).thenReturn(answers);
        return ctx;
    }

    private static String text(CallToolOutcome outcome) {
        return ((TextContent) ((CallToolResult) outcome).content().getFirst()).text();
    }
}
