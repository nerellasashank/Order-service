package com.cognizant.ecom;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * OrderServiceApplication — Entry Point for Order Service Microservice
 *
 * On startup:
 *   1. Connects to MySQL (order_db)
 *   2. Runs Flyway migrations (creates tables)
 *   3. Starts Tomcat on port 8082
 *   4. Ready to receive HTTP requests
 */
@SpringBootApplication
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
        System.out.println("""
                \n
                ╔══════════════════════════════════════════════════════╗
                ║         ORDER SERVICE started successfully           ║
                ║   Port    : 8082                                     ║
                ║   Swagger : http://localhost:8082/swagger-ui.html    ║
                ║   Health  : http://localhost:8082/actuator/health    ║
                ╚══════════════════════════════════════════════════════╝
                """);
    }
}
