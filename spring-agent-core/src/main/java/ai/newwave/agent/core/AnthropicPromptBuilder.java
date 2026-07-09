package ai.newwave.agent.core;

import ai.newwave.agent.config.AgentConfig;
import ai.newwave.agent.model.ThinkingLevel;
import com.anthropic.models.messages.Model;
import org.springframework.ai.anthropic.AnthropicCacheOptions;
import org.springframework.ai.anthropic.AnthropicCacheStrategy;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallback;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds prompts for Anthropic Claude models.
 * Supports extended thinking, prompt caching (system + tools), and tool callbacks.
 */
public class AnthropicPromptBuilder implements PromptBuilder {

    @Override
    public Prompt buildPrompt(List<Message> messages, AgentConfig config, List<ToolCallback> toolCallbacks) {
        List<Message> allMessages = new ArrayList<>();
        allMessages.add(new SystemMessage(config.systemPrompt()));
        allMessages.addAll(messages);

        var optionsBuilder = AnthropicChatOptions.builder()
                // spring-ai 2.0.0: model() takes the Anthropic SDK Model (was String in 1.x).
                .model(Model.of(config.model()))
                .maxTokens(config.maxTokens());

        // Extended thinking — 2.0.0 replaced thinking(ThinkingType.ENABLED, budget) with thinkingEnabled(budget).
        if (config.thinkingLevel() != ThinkingLevel.OFF) {
            optionsBuilder.thinkingEnabled(config.thinkingLevel().getBudgetTokens());
            optionsBuilder.temperature(1.0);
        }

        // Prompt caching — cache system prompt and tool definitions
        // (cache classes moved from ...anthropic.api to ...anthropic in 2.0.0).
        optionsBuilder.cacheOptions(AnthropicCacheOptions.builder()
                .strategy(AnthropicCacheStrategy.SYSTEM_AND_TOOLS)
                .build());

        // Tool callbacks. 2.0.0 removed internalToolExecutionEnabled: ChatModel.stream() no longer
        // auto-executes tools, so passing the callbacks (for schema) is enough — AgentLoop runs the
        // tool loop itself via ChatResponse.getToolCalls().
        if (!toolCallbacks.isEmpty()) {
            optionsBuilder.toolCallbacks(toolCallbacks);
        }

        return new Prompt(allMessages, optionsBuilder.build());
    }
}
