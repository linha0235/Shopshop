package com.itheima.shopshop.config;

import com.itheima.shopshop.model.Customer;
import com.itheima.shopshop.model.Role;
import com.itheima.shopshop.repository.CustomerRepository;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private TokenUtil tokenUtil;

    @Autowired
    private CustomerRepository customerRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        String username = null;
        String jwt = null;

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            jwt = authHeader.substring(7);
            try {
                Claims claims = tokenUtil.parseToken(jwt);
                username = claims.getSubject();
            } catch (Exception e) {
                // 无法解析JWT令牌
            }
        }

        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            // 从数据库获取用户信息
            Customer user = customerRepository.findById(Long.valueOf(username)).orElse(null);

            if (user != null) {
                // 验证JWT令牌
                try {
                    Claims claims = tokenUtil.parseToken(jwt);
                    
                    // 创建认证对象，包含用户角色
                    List<SimpleGrantedAuthority> authorities = Collections.singletonList(
                        new SimpleGrantedAuthority("ROLE_" + user.getRole().name())
                    );
                    
                    UsernamePasswordAuthenticationToken authenticationToken = 
                        new UsernamePasswordAuthenticationToken(user, null, authorities); // 使用Customer对象而非邮箱
                    authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    
                    SecurityContextHolder.getContext().setAuthentication(authenticationToken);
                    
                    // 同时设置currentUser属性，以便控制器使用
                    request.setAttribute("currentUser", user);
                } catch (Exception e) {
                    // JWT验证失败
                }
            }
        }

        filterChain.doFilter(request, response);
    }
}