package dev.danvega.coffee;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;

import io.modelcontextprotocol.modern.McpSchema.CallToolOutcome;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;
import io.modelcontextprotocol.modern.McpSchema.ElicitFormRequest;
import io.modelcontextprotocol.modern.McpSchema.InputRequiredResult;
import io.modelcontextprotocol.modern.McpSchema.TextContent;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.ai.mcp.annotation.context.McpModernSyncRequestContext;
import org.springframework.stereotype.Component;

@Component
public class CoffeeTools {

    // A TreeMap keeps the menu in alphabetical order
    private static final Map<String, Double> MENU = new TreeMap<>(Map.of(
            "Latte", 4.50,
            "Cappuccino", 4.25,
            "Americano", 3.00,
            "Cold Brew", 4.00));

    private static final List<String> SIZES = List.of("Small", "Medium", "Large");
    private static final List<String> MILKS = List.of("Whole", "Oat", "Almond", "None");

    private final AtomicInteger orderNumbers = new AtomicInteger();

    @McpTool(name = "get-menu", description = "List the drinks on the menu with their prices")
    public String getMenu() {
        StringBuilder menu = new StringBuilder("Drinks:\n");
        MENU.forEach((drink, price) -> menu.append("- %s $%.2f%n".formatted(drink, price)));
        menu.append("Sizes: ").append(String.join(", ", SIZES)).append('\n');
        menu.append("Milk: ").append(String.join(", ", MILKS));
        return menu.toString();
    }

    @McpTool(name = "order-coffee", description = "Order a coffee. Size and milk are optional; the server asks for anything missing.")
    public CallToolOutcome orderCoffee(
            @McpToolParam(description = "The drink name from get-menu, for example Latte") String drink,
            @McpToolParam(description = "Small, Medium or Large", required = false) String size,
            @McpToolParam(description = "Whole, Oat, Almond or None", required = false) String milk,
            McpModernSyncRequestContext ctx) {

        if (!MENU.containsKey(drink)) {
            return text("Sorry, we don't have " + drink + ". Try get-menu.");
        }

        // 2nd round trip: the client sends the same call again, plus the answers to our form
        OrderForm form = ctx.inputResponse("details", OrderForm.class);
        if (form != null) {
            if (!"accept".equals(form.action())) {
                return text("No problem. Your order is cancelled.");
            }
            size = (size != null) ? size : form.content().get("size");
            milk = (milk != null) ? milk : form.content().get("milk");
        }

        // 1st round trip: something is missing, so ask the user for it
        if (size == null || milk == null) {
            if (!ctx.clientCapabilities().supportsElicitationForm()) {
                // This client can't show a form, so fall back to defaults
                size = (size != null) ? size : "Medium";
                milk = (milk != null) ? milk : "Whole";
            }
            else {
                return askFor(drink, size, milk);
            }
        }

        int number = orderNumbers.incrementAndGet();
        String milkText = milk.equals("None") ? "no milk" : milk.toLowerCase() + " milk";
        return text("Order #%d: %s %s with %s, $%.2f. Ready in 5 minutes."
                .formatted(number, size, drink, milkText, MENU.get(drink)));
    }

    // Builds a form with only the fields the user still needs to fill in
    private InputRequiredResult askFor(String drink, String size, String milk) {
        Map<String, Object> fields = new LinkedHashMap<>();
        if (size == null) {
            fields.put("size", Map.of("type", "string", "title", "Size", "enum", SIZES));
        }
        if (milk == null) {
            fields.put("milk", Map.of("type", "string", "title", "Milk", "enum", MILKS));
        }
        Map<String, Object> schema = Map.of(
                "type", "object",
                "properties", fields,
                "required", List.copyOf(fields.keySet()));

        return InputRequiredResult.builder()
                .elicit("details", ElicitFormRequest.builder("A few details for your " + drink, schema).build())
                .build();
    }

    private static CallToolResult text(String message) {
        return CallToolResult.builder()
                .addContent(new TextContent(null, message, null))
                .build();
    }

    // What the client sends back for our form: accept, decline or cancel, plus the fields
    public record OrderForm(String action, Map<String, String> content) {
    }
}
