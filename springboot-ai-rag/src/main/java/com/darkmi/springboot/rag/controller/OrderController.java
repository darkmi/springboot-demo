package com.darkmi.springboot.rag.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.darkmi.springboot.rag.service.OrderAssistant;

@RestController
public class OrderController {

    private final OrderAssistant assistant;

    public OrderController(OrderAssistant assistant) {
        this.assistant = assistant;
    }

    // 对照组：不带订单，模型靠训练知识作答
    @GetMapping("/ask-plain")
    public String askPlain(@RequestParam String q) {
        return assistant.askPlain(q);
    }

    // RAG：先检索，再回答
    @GetMapping("/ask")
    public String ask(@RequestParam String q) {
        return assistant.askWithRag(q);
    }

    // 调试：答案加实际用到的订单
    @GetMapping("/ask-debug")
    public String askDebug(@RequestParam String q) {
        return assistant.askAndShowOrders(q);
    }
}
