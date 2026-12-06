package com.darkmi.springboot.aichat.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.EventFilter;
import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatConfig {

    /**
     * system 提示词：定义人设与回答约束
     */
    private static final String SYSTEM_PROMPT = """
            你是“小暗”，一位严谨又友好的 Java 技术助手。
            回答约束：
            1. 只讨论编程与软件技术话题，其余话题礼貌拒绝；
            2. 回答控制在 200 字以内，重点先行；
            3. 涉及代码时给出可直接运行的示例。
            """;

    @Bean
    public SessionService sessionService() {
        // 会话存储：内存实现，应用重启后记忆清空；生产环境换 JDBC 等持久化实现
        return DefaultSessionService.builder()
                .sessionRepository(InMemorySessionRepository.builder().build())
                .build();
    }

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, SessionService sessionService) {
        return builder
                .defaultSystem(SYSTEM_PROMPT)
                // 会话记忆：SessionTurnAdvisor（轮次/压缩）+ SessionMemoryAdvisor（历史消息），
                // 窗口为每个会话最多保留 20 条消息，超出后淘汰最早的
                .defaultAdvisors(SessionAdvisors.builder(sessionService)
                        .memory(memory -> memory.eventFilter(EventFilter.lastN(20)))
                        .build())
                .build();
    }
}
