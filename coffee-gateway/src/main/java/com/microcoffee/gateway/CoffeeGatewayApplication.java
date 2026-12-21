package com.microcoffee.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class CoffeeGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoffeeGatewayApplication.class, args);
    }
}
