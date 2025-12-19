package com.backend.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j 接口文档配置
 */
@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("BI智能分析平台 API文档")
                        .version("1.0.0")
                        .description("BI智能分析平台后端接口文档")
                        .contact(new Contact()
                                .name("开发团队")
                                .email("dev@example.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("http://www.apache.org/licenses/LICENSE-2.0.html")))
                .externalDocs(new ExternalDocumentation()
                        .description("项目文档")
                        .url("https://github.com/your-project"));
    }

    /**
     * 用户相关接口分组
     */
    @Bean
    public GroupedOpenApi userApi() {
        return GroupedOpenApi.builder()
                .group("01-用户管理")
                .pathsToMatch("/user/**")
                .build();
    }

    /**
     * 图表相关接口分组
     */
    @Bean
    public GroupedOpenApi chartApi() {
        return GroupedOpenApi.builder()
                .group("02-图表管理")
                .pathsToMatch("/chart/**")
                .build();
    }

    /**
     * 上传相关接口分组
     */
    @Bean
    public GroupedOpenApi uploadApi() {
        return GroupedOpenApi.builder()
                .group("03-文件上传")
                .pathsToMatch("/upload/**")
                .build();
    }

    /**
     * 帖子相关接口分组
     */
    @Bean
    public GroupedOpenApi postApi() {
        return GroupedOpenApi.builder()
                .group("04-帖子管理")
                .pathsToMatch("/post/**")
                .build();
    }

    /**
     * 全部接口分组
     */
    @Bean
    public GroupedOpenApi allApi() {
        return GroupedOpenApi.builder()
                .group("00-全部接口")
                .pathsToMatch("/**")
                .build();
    }
}
