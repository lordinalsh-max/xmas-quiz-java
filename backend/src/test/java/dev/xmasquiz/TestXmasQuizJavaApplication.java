package dev.xmasquiz;

import org.springframework.boot.SpringApplication;

public class TestXmasQuizJavaApplication {

	public static void main(String[] args) {
		SpringApplication.from(XmasQuizJavaApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
