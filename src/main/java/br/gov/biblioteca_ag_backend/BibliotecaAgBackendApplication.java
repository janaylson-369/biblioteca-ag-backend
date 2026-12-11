package br.gov.biblioteca_ag_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BibliotecaAgBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(
				BibliotecaAgBackendApplication.class,
				args
		);
	}
}