package com.example.demo.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebRoutesConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/login").setViewName("forward:/login/index.html");
        registry.addViewController("/login/").setViewName("forward:/login/index.html");
        registry.addViewController("/register").setViewName("forward:/register/index.html");
        registry.addViewController("/register/").setViewName("forward:/register/index.html");

        registry.addViewController("/dashboard").setViewName("forward:/dashboard/index.html");
        registry.addViewController("/dashboard/").setViewName("forward:/dashboard/index.html");

        registry.addViewController("/admin").setViewName("forward:/admin/index.html");
        registry.addViewController("/admin/").setViewName("forward:/admin/index.html");

        registry.addViewController("/ca").setViewName("forward:/ca/index.html");
        registry.addViewController("/ca/").setViewName("forward:/ca/index.html");

        registry.addViewController("/clm").setViewName("forward:/clm/index.html");
        registry.addViewController("/clm/").setViewName("forward:/clm/index.html");

        registry.addViewController("/kms").setViewName("forward:/kms/index.html");
        registry.addViewController("/kms/").setViewName("forward:/kms/index.html");

        registry.addViewController("/approvals").setViewName("forward:/approvals/index.html");
        registry.addViewController("/approvals/").setViewName("forward:/approvals/index.html");

        registry.addViewController("/reports").setViewName("forward:/reports/index.html");
        registry.addViewController("/reports/").setViewName("forward:/reports/index.html");
    }
}
