package com.mannai.itportfolio;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling; 

@SpringBootApplication
@EnableScheduling  
public class ItportfolioApplication {

    public static void main(String[] args) {
        SpringApplication.run(ItportfolioApplication.class, args); // APP Start Here
    }

}
