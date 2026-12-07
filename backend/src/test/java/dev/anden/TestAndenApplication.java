package dev.anden;

import org.springframework.boot.SpringApplication;

public class TestAndenApplication {

  public static void main(String[] args) {
    SpringApplication.from(AndenApplication::main)
        .with(TestcontainersConfiguration.class)
        .run(args);
  }
}
