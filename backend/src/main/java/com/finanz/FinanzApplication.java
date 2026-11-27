package com.finanz;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/** La autenticación se hace con JWT propio, por eso se excluye el usuario en memoria por defecto. */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class FinanzApplication {

    public static void main(String[] args) {
        SpringApplication.run(FinanzApplication.class, args);
    }
}
