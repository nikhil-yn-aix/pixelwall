package dev.pixelwall.canvas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CanvasServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CanvasServiceApplication.class, args);
    }
}
