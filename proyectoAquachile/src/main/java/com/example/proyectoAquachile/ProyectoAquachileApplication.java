package com.example.proyectoAquachile;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync

public class ProyectoAquachileApplication {

	public static void main(String[] args) {
		SpringApplication.run(ProyectoAquachileApplication.class, args);
	}

}
