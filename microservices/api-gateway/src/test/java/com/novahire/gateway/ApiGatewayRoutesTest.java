package com.novahire.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteLocator;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.config.enabled=false"
})
class ApiGatewayRoutesTest {

    @Autowired
    private RouteLocator routeLocator;

    @Test
    void registersAllSixMicroserviceRoutes() {
        List<String> routeIds = routeLocator.getRoutes()
                .map(r -> r.getId())
                .collectList()
                .block();

        assertThat(routeIds).containsExactlyInAnyOrder(
                "auth-service",
                "user-service",
                "job-service",
                "application-service",
                "notification-service",
                "ai-service"
        );
    }
}
