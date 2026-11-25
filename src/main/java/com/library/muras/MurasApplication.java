package com.library.muras;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MurasApplication {

    public static void main(String[] args) {
        SpringApplication.run(MurasApplication.class, args);
    }

}
