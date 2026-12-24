package com.viniciusandrade.bilheteria;

import org.springframework.boot.SpringApplication;

public class TestBilheteriaApplication {

	public static void main(String[] args) {
		SpringApplication.from(BilheteriaApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
