package com.jc.xiangqi.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * Serves the frontend static assets and SPA fallback when running the packaged application
 * (single JAR with embedded frontend). Only active when static content is present.
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${app.serve-frontend:false}")
    private boolean serveFrontend;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        if (!serveFrontend) {
            return;
        }
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        if (resourcePath.startsWith("api/")) {
                            return null;
                        }
                        Resource resource = location.createRelative(resourcePath);
                        if (resource.exists() && resource.isReadable()) {
                            return resource;
                        }
                        return location.createRelative("index.html");
                    }
                });
    }
}
