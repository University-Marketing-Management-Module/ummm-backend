package com.ummm.shared.config;
import org.springframework.context.annotation.*;
import org.springdoc.core.models.GroupedOpenApi;
/** One Swagger group per developer: /swagger-ui.html */
@Configuration
public class OpenApiConfig {
  @Bean GroupedOpenApi dev1() { return GroupedOpenApi.builder().group("dev1").packagesToScan("com.ummm.dev1").build(); }
  @Bean GroupedOpenApi dev2() { return GroupedOpenApi.builder().group("dev2").packagesToScan("com.ummm.dev2").build(); }
  @Bean GroupedOpenApi dev3() { return GroupedOpenApi.builder().group("dev3").packagesToScan("com.ummm.dev3").build(); }
  @Bean GroupedOpenApi dev4() { return GroupedOpenApi.builder().group("dev4").packagesToScan("com.ummm.dev4").build(); }
  @Bean GroupedOpenApi dev5() { return GroupedOpenApi.builder().group("dev5").packagesToScan("com.ummm.dev5").build(); }
}
