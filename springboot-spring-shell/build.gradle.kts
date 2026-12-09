plugins {
	java
	id("org.springframework.boot") version "4.1.1"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "com.darkmi"
version = "0.0.1-SNAPSHOT"
description = "springboot-spring-shell"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(21)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	// Spring Shell jansi 变体：starter + JLine，具备 Tab 补全、历史与彩色输出
	// 只要基础能力可改用 spring-shell-starter（走 JDK Console，无补全）
	// Spring Shell 不在 Boot BOM 里，版本在此处显式锁定，升级只改这一行
	implementation("org.springframework.shell:spring-shell-starter-jansi:4.0.4")

	// Bean Validation：命令参数上的 @NotBlank、@Size 需要它才会生效，缺失时注解被静默忽略
	implementation("org.springframework.boot:spring-boot-starter-validation")

	testImplementation("org.springframework.boot:spring-boot-starter-test")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
	useJUnitPlatform()
}

tasks.bootRun {
	// 子 JVM 显式使用 UTF-8 输出，保证中文命令输出不乱码
	jvmArgs("-Dfile.encoding=UTF-8")
}
