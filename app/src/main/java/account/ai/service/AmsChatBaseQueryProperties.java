package account.ai.service;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.ai.chat")
public class AmsChatBaseQueryProperties {
    private History history = new History();

    private String systemPromptPath = "classpath:prompts/ams-chat-system.st";

    private String userPromptPath = "classpath:prompts/ams-chat-user.st";

    @Data
    public static class History {
        private boolean enabled = true;
        private int maxMessages = 10;
    }
}
