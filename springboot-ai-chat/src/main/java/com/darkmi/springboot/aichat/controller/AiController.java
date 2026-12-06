package com.darkmi.springboot.aichat.controller;

import java.util.Map;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ai")
public class AiController {

    private static final PromptTemplate TRANSLATE_TEMPLATE = new PromptTemplate(
            "把下面的内容翻译成{language}，只输出译文：\n{text}");

    private final ChatClient chatClient;

    public AiController(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    /**
     * 对话：GET /ai/chat?q=什么是依赖注入&conversationId=user-a
     * 同一 conversationId 的请求共享上下文，换一个 ID 就是一个全新会话
     */
    @GetMapping("/chat")
    public String chat(@RequestParam String q,
                       @RequestParam(defaultValue = "demo") String conversationId) {
        return chatClient.prompt()
                .user(q)
                .advisors(SessionAdvisors.session(conversationId))
                .call()
                .content();
    }

    /**
     * 临时覆盖模型参数：GET /ai/chat/creative?q=...
     * 全局默认值走 application.properties，单次调用可用 options 覆盖
     */
    @GetMapping("/chat/creative")
    public String creative(@RequestParam String q) {
        return chatClient.prompt()
                .user(q)
                .options(OpenAiChatOptions.builder().temperature(1.0))
                .call()
                .content();
    }

    /**
     * Prompt 模板：GET /ai/translate?text=你好，世界&language=英文
     */
    @GetMapping("/translate")
    public String translate(@RequestParam String text,
                            @RequestParam(defaultValue = "英文") String language) {
        String prompt = TRANSLATE_TEMPLATE.render(Map.of("text", text, "language", language));
        return chatClient.prompt().user(prompt).call().content();
    }
}
