package com.photographynow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de arranque. Es la única clase que conoce todas las capas:
 * Spring ensambla aquí los adaptadores con los puertos del dominio.
 */
@SpringBootApplication
public class PhotographyNowApplication {

    public static void main(String[] args) {
        SpringApplication.run(PhotographyNowApplication.class, args);
    }
}
