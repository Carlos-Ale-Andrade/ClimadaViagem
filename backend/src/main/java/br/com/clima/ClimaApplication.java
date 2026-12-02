package br.com.clima;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Ponto de entrada do back-end.
 * O Spring Boot sobe um servidor web (Tomcat) na porta 8080 e
 * registra automaticamente todos os @RestController, @Service e @Repository
 * que estiverem dentro do pacote br.com.clima.
 */
@SpringBootApplication
@ConfigurationPropertiesScan   // ativa a leitura de OpenMeteoProperties
public class ClimaApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClimaApplication.class, args);
    }
}
