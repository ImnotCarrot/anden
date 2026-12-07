package dev.anden.api;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class OpenApiConfig {

  @Bean
  OpenAPI andenOpenApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("anden API")
                .version("v1")
                .description(
                    "Cercanías de Renfe en tiempo real e histórico de puntualidad. Origen de los"
                        + " datos: Renfe Operadora (data.renfe.com), licencia CC BY 4.0. anden es un"
                        + " proyecto independiente, sin relación con Renfe.")
                .license(new License().name("MIT").url("https://opensource.org/license/mit")));
  }
}
