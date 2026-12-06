plugins {
	java
	id("org.springframework.boot") version "4.1.1"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "com.darkmi"
version = "0.0.1-SNAPSHOT"
description = "springboot-ai-rag"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(21)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	// Web 支持：内嵌 Tomcat + Spring MVC（Spring Boot 4.x 中由原 spring-boot-starter-web 更名而来）
	implementation("org.springframework.boot:spring-boot-starter-webmvc")

	// Spring AI BOM：统一管理 Spring AI 各模块版本（2.x 对应 Spring Boot 4.x）
	implementation(platform("org.springframework.ai:spring-ai-bom:2.1.0"))
	// OpenAI 协议 starter：DeepSeek 兼容 OpenAI 协议，聊天走这个 starter
	implementation("org.springframework.ai:spring-ai-starter-model-openai")
	// 本地 ONNX 嵌入 starter：订单转向量不出本机（DeepSeek 没有 embedding 模型）
	implementation("org.springframework.ai:spring-ai-starter-model-transformers")
	// QuestionAnswerAdvisor：现成的 RAG 增强器，先搜向量存储再拼进提示词
	implementation("org.springframework.ai:spring-ai-vector-store-advisor")

	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
	useJUnitPlatform()
}

tasks.bootRun {
	// 子 JVM 显式使用 UTF-8 输出，配合 org.gradle.jvmargs 保证 Gradle 链路中文日志不乱码
	jvmArgs("-Dfile.encoding=UTF-8")
}
