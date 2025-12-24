package com.itheima.shopshop.config;

import com.itheima.shopshop.model.Customer;
import com.itheima.shopshop.repository.CustomerRepository;
import io.jsonwebtoken.Claims;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Optional;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final TokenUtil tokenUtil;
    private final CustomerRepository customerRepository;

    public AuthInterceptor(TokenUtil tokenUtil, CustomerRepository customerRepository) {
        this.tokenUtil = tokenUtil;
        this.customerRepository = customerRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String auth = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (auth != null && auth.startsWith("Bearer ")) {
            String token = auth.substring(7);
            try {
                Claims claims = tokenUtil.parseToken(token);
                String sub = claims.getSubject();
                Long userId = Long.valueOf(sub);
                Optional<Customer> user = customerRepository.findById(userId);
                if (user.isPresent()) {
                    request.setAttribute("currentUser", user.get());
                    return true;
                }
            } catch (Exception e) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return false;
            }
        }

        // 如果没有JWT令牌，不设置currentUser为null，让其他认证方式（如session）有机会工作
        // for endpoints that require auth, controller will check attribute; for open endpoints, allow
        return true;
    }
}
