package com.darkmi.springboot.rag.service;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

@Service
public class OrderAssistant {

    private final ChatClient plainClient;   // 不带订单
    private final ChatClient ragClient;     // 带订单

    public OrderAssistant(ChatClient.Builder builder, VectorStore vectorStore) {

        // 裸客户端：答案只能来自模型训练知识
        this.plainClient = builder.build();

        // ragClient 是裸客户端的副本，只多了 RAG 增强器
        this.ragClient = this.plainClient.mutate()
                .defaultAdvisors(
                        QuestionAnswerAdvisor.builder(vectorStore)
                                .searchRequest(SearchRequest.builder()
                                        // 只取最接近的 2 条；0 接受任何匹配，1 要求几乎相同
                                        // 实测 text2vec-base-chinese：短问题的正确命中仅 0.52~0.58，
                                        // 笔记里的 0.6 会把它们全部滤掉导致上下文为空，故放开阈值交给 topK 挑选
                                        .topK(2)
                                        .similarityThreshold(0)
                                        .build())
                                .build(),
                        // 打印每次请求发给模型的完整内容，排查检索问题用
                        new SimpleLoggerAdvisor())
                .build();
    }

    // 对照组：直接问模型
    public String askPlain(String question) {
        return this.plainClient.prompt()
                .user(question)
                .call()
                .content();
    }

    // 先检索订单，再问模型
    public String askWithRag(String question) {
        return this.ragClient.prompt()
                .user(question)
                .call()
                .content();
    }

    // 同 askWithRag，额外返回答案背后的订单清单
    public String askAndShowOrders(String question) {
        // chatClientResponse() 同时给出答案和增强器上下文
        ChatClientResponse response = this.ragClient.prompt()
                .user(question)
                .call()
                .chatClientResponse();

        // 命中的订单挂在这个键下
        @SuppressWarnings("unchecked")
        List<Document> ordersUsed = (List<Document>) response.context()
                .get(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS);

        StringBuilder out = new StringBuilder();
        out.append("ANSWER:\n");
        out.append(response.chatResponse().getResult().getOutput().getText());
        out.append("\n\nORDERS USED:\n");
        for (Document order : ordersUsed) {
            out.append("- ").append(order.getText()).append("\n");
        }
        return out.toString();
    }
}
