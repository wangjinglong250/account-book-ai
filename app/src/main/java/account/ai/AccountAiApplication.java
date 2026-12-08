package account.ai;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.ai.model.openai.autoconfigure.*;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = {
        OpenAiAudioSpeechAutoConfiguration.class,
        OpenAiAudioTranscriptionAutoConfiguration.class,
        OpenAiChatAutoConfiguration.class,
        OpenAiEmbeddingAutoConfiguration.class,
        OpenAiImageAutoConfiguration.class,
        OpenAiModerationAutoConfiguration.class,
        // 使用自定义会话认证，不需要默认的内存用户和随机密码
        UserDetailsServiceAutoConfiguration.class
})
@MapperScan("account.ai.dao")
public class AccountAiApplication {
    public static void main(String[] args) {
        SpringApplication.run(AccountAiApplication.class, args);
    }
}
