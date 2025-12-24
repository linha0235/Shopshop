package com.itheima.shopshop.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // 禁用CSRF，因为我们使用JWT
            .csrf().disable()
            // 允许Session在特定情况下使用（购物车功能需要）
            .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED).and()
            // 配置授权规则
            .authorizeHttpRequests(authz -> authz
                // 允许访问静态资源和favicon
                .antMatchers("/", "/index.html", "/app.css", "/app.js", "/register.html", "/login.html", "/cart.html", "/product.html", "/myorders.html", "/admin.html", "/order.html", "/favicon.ico").permitAll()
                // 允许访问API的认证相关端点
                .antMatchers("/api/auth/**").permitAll()
                // 允许访问产品和购物车相关端点（部分需要认证）
                .antMatchers("/api/products", "/api/products/**").permitAll()
                .antMatchers("/api/cart/**").permitAll()
                // 浏览历史端点需要认证
                .antMatchers("/api/history/**").authenticated()
                // 管理端点需要管理员权限
                .antMatchers("/api/admin/**").hasRole("ADMIN")
                // 订单端点需要认证
                .antMatchers("/api/orders", "/api/orders/**").authenticated()
                // 其他所有请求需要认证
                .anyRequest().authenticated()
            )
            // 添加JWT认证过滤器
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(Arrays.asList("*"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowCredentials(true);
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}