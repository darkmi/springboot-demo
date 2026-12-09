package com.darkmi.springboot.springshell;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.Option;

@SpringBootApplication
public class SpringShellApplication {

    @Command(name = "hi", description = "向某人打招呼")
    public String hi(
            @Option(longName = "name", defaultValue = "World", description = "要打招呼的名字")
            String name) {
        return "Hello, " + name + "!";
    }

    public static void main(String[] args) {
        SpringApplication.run(SpringShellApplication.class, args);
    }

}
