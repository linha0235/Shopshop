package com.itheima.shopshop.config;

import com.itheima.shopshop.logging.RequestLoggingInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    private final RequestLoggingInterceptor requestLoggingInterceptor;

    @Autowired
    public WebConfig(AuthInterceptor authInterceptor, RequestLoggingInterceptor requestLoggingInterceptor) {
        this.authInterceptor = authInterceptor;
        this.requestLoggingInterceptor = requestLoggingInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor).addPathPatterns("/api/**");
        // 添加请求日志拦截器，记录所有请求
        registry.addInterceptor(requestLoggingInterceptor).addPathPatterns("/**");
    }
}