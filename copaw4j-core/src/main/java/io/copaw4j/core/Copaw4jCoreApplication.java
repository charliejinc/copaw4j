package io.copaw4j.core;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = {"io.copaw4j.core", "io.copaw4j.starter"})
public class Copaw4jCoreApplication {
    public static void main(String[] args) {
        SpringApplication.run(Copaw4jCoreApplication.class, args);
    }
}