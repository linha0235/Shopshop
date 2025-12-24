package com.itheima.shopshop.logging;

import com.itheima.shopshop.model.UserActionLog;
import com.itheima.shopshop.repository.UserActionLogRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.*;
import java.time.Instant;

@Component
public class RequestLoggingInterceptor implements HandlerInterceptor {

    private final UserActionLogRepository logRepository;

    public RequestLoggingInterceptor(UserActionLogRepository logRepository) {
        this.logRepository = logRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String user = (String) request.getSession().getAttribute("user");
        String path = request.getRequestURI();
        String method = request.getMethod();
        String qs = request.getQueryString();

        UserActionLog log = new UserActionLog();
        log.setUser(user);
        log.setPath(path);
        log.setMethod(method);
        log.setDetails(qs == null ? "" : qs);
        log.setCreatedAt(Instant.now());

        try {
            logRepository.save(log);
        } catch (Exception e) {
            // fall back to console if DB unavailable
            System.out.printf("[LOG-ERR] user=%s method=%s path=%s qs=%s\n", user, method, path, qs);
        }
        return true;
    }
}
