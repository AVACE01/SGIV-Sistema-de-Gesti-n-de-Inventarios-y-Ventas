package com.examen.Proyecto2No;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = {"com.examen.Proyecto2No"})  // ← Escaneo explícito

public class Proyecto2NoApplication {

    public static void main(String[] args) {
        SpringApplication.run(Proyecto2NoApplication.class, args);
        System.out.println("=== APLICACIÓN INICIADA CORRECTAMENTE ===");

    }

}
