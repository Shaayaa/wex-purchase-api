package com.wex.transactions;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PurchaseTransactionsApplication {

    public static void main(String[] args) {
        SpringApplication.run(PurchaseTransactionsApplication.class, args);
    }
}