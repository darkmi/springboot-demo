package com.darkmi.springboot.rag.config;

import java.io.File;
import java.util.List;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RagConfig {

    // 向量文件放在模块根目录（bootRun 的工作目录），与构建产物无关
    private static final File STORE_FILE = new File("vectorstore.json");

    @Bean
    public SimpleVectorStore vectorStore(EmbeddingModel embeddingModel) {
        SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();

        if (STORE_FILE.exists()) {
            // 直接读磁盘上的向量：本地嵌入虽然免费，也要逐条计算，读文件快得多
            store.load(STORE_FILE);
            System.out.println("Loaded vectors from " + STORE_FILE.getName());
        } else {
            // 只在首次运行时嵌入并落盘，之后不再重复计算
            store.add(orders());
            store.save(STORE_FILE);
            System.out.println("Embedded orders and saved to " + STORE_FILE.getName());
        }

        return store;
    }

    private List<Document> orders() {
        // 十条私有订单：中文书名加简介、价格、物流状态——模型训练时都没见过；
        // 《活着》《三体》各有两位不同客户下单，检索时会同时命中多条订单
        return List.of(
                new Document("订单 D2026001：客户张伟购买《活着》，余华的中篇小说，讲述福贵一生的苦难与坚韧，定价 32 元，已签收。"),
                new Document("订单 D2026002：客户李娜购买《三体》，刘慈欣的科幻小说，讲述地球文明与三体文明的宇宙博弈，定价 59 元，运输中。"),
                new Document("订单 D2026003：客户王芳购买《红楼梦》，曹雪芹的古典名著，描写贾史王薛四大家族的兴衰，定价 68 元，已签收。"),
                new Document("订单 D2026004：客户刘强购买《活着》，余华的中篇小说，讲述福贵一生的苦难与坚韧，定价 32 元，已发货。"),
                new Document("订单 D2026005：客户陈静购买《百年孤独》，马尔克斯的魔幻现实主义小说，讲述布恩迪亚家族七代人的传奇，定价 39 元，运输中。"),
                new Document("订单 D2026006：客户赵磊购买《围城》，钱钟书的讽刺小说，刻画方鸿渐的婚姻与人生困境，定价 36 元，已签收。"),
                new Document("订单 D2026007：客户孙悦购买《三体》，刘慈欣的科幻小说，讲述地球文明与三体文明的宇宙博弈，定价 59 元，已发货。"),
                new Document("订单 D2026008：客户周杰购买《人类简史》，赫拉利的科普著作，从认知革命讲到人工智能时代，定价 52 元，运输中。"),
                new Document("订单 D2026009：客户吴敏购买《白夜行》，东野圭吾的推理小说，讲述一桩悬案背后长达十九年的纠葛，定价 42 元，已签收。"),
                new Document("订单 D2026010：客户郑凯购买《万历十五年》，黄仁宇的历史著作，以大历史观看明朝的转折之年，定价 35 元，已发货。")
        );
    }
}
