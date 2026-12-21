package com.microcoffee.coupon;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class CoffeeCouponApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoffeeCouponApplication.class, args);
    }
}
