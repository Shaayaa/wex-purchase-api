package com.wex.transactions.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI purchaseTransactionsOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Purchase Transactions API")
                        .version("1.0.0")
                        .description("""
                            WEX Purchase Transactions Service.
                            
                            Provides endpoints to:
                            - Store purchase transactions in USD
                            - Retrieve transactions converted to foreign currencies via the
                              Treasury Reporting Rates of Exchange API
                            """)
                        .contact(new Contact()
                                .name("WEX Engineering"))
                        .license(new License()
                                .name("Proprietary")));
    }
}
