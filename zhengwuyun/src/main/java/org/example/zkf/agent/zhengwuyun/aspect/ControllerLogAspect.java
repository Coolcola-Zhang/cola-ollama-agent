package org.example.zkf.agent.zhengwuyun.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.example.zkf.agent.zhengwuyun.model.AdminUser;
import org.example.zkf.agent.zhengwuyun.repository.AdminUserRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Optional;

/**
 * Controller 层日志切面
 * 记录所有 Controller 接口的入参、返参和用户信息
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class ControllerLogAspect {

    private final ObjectMapper objectMapper;
    private final AdminUserRepository adminUserRepository;

    /**
     * 环绕通知 - 拦截所有 Controller 层方法
     */
    @Around("execution(* org.example.zkf.agent.zhengwuyun.controller..*(..))")
    public Object logControllerMethod(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();

        // 获取请求信息
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = attributes != null ? attributes.getRequest() : null;

        // 获取方法信息
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = method.getName();

        // 获取请求 URL 和 HTTP 方法
        String requestUrl = request != null ? request.getRequestURI() : "unknown";
        String httpMethod = request != null ? request.getMethod() : "unknown";

        // 获取用户信息（从 token 或 session 中获取，这里简化处理）
        String userId = extractUserId(request);
        String username = extractUsername(request);

        // 记录请求日志
        log.info("========== 请求开始 ==========");
        log.info("接口: {}.{}", className, methodName);
        log.info("URL: {} {}", httpMethod, requestUrl);
        log.info("用户ID: {}", userId);
        log.info("用户名: {}", username);
        log.info("请求参数: {}", formatArgs(joinPoint.getArgs()));

        Object result = null;
        try {
            // 执行目标方法
            result = joinPoint.proceed();

            // 计算执行时间
            long executionTime = System.currentTimeMillis() - startTime;

            // 记录响应日志
            log.info("响应结果: {}", formatResult(result));
            log.info("执行耗时: {} ms", executionTime);
            log.info("========== 请求结束 ==========");

            return result;
        } catch (Exception e) {
            // 计算执行时间
            long executionTime = System.currentTimeMillis() - startTime;

            // 记录异常日志
            log.error("========== 请求异常 ==========");
            log.error("接口: {}.{}", className, methodName);
            log.error("URL: {} {}", httpMethod, requestUrl);
            log.error("用户ID: {}", userId);
            log.error("异常信息: {}", e.getMessage());
            log.error("执行耗时: {} ms", executionTime);
            log.error("========== 请求结束 ==========", e);

            throw e;
        }
    }

    /**
     * 格式化请求参数
     */
    private String formatArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "[]";
        }

        try {
            // 过滤掉不需要记录的参数类型（如 HttpServletRequest, HttpServletResponse 等）
            Object[] filteredArgs = Arrays.stream(args)
                    .filter(arg -> !(arg instanceof HttpServletRequest)
                            && !(arg instanceof jakarta.servlet.http.HttpServletResponse))
                    .toArray();

            return objectMapper.writeValueAsString(filteredArgs);
        } catch (Exception e) {
            return "参数序列化失败: " + e.getMessage();
        }
    }

    /**
     * 格式化响应结果
     */
    private String formatResult(Object result) {
        if (result == null) {
            return "null";
        }

        try {
            String json = objectMapper.writeValueAsString(result);
            // 如果结果太长，截取前 500 个字符
            if (json.length() > 500) {
                return json.substring(0, 500) + "... (共 " + json.length() + " 字符)";
            }
            return json;
        } catch (Exception e) {
            return "结果序列化失败: " + e.getMessage();
        }
    }

    /**
     * 从请求中提取用户 ID
     * 实际项目中应该从 Token 或 Session 中获取
     */
    private String extractUserId(HttpServletRequest request) {
        if (request == null) {
            return "anonymous";
        }

        // 方式1：从请求头中获取（例如：Authorization: Bearer token）
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            // TODO: 解析 token 获取 userId
            // 示例：return JwtUtil.getUserId(token.substring(7));
            return "extracted-from-token";
        }

        // 方式2：从 Session 中获取
        Object userId = request.getSession().getAttribute("userId");
        if (userId != null) {
            return userId.toString();
        }

        // 方式3：从请求参数中获取（仅用于测试）
        String userIdParam = request.getParameter("userId");
        if (userIdParam != null) {
            return userIdParam;
        }

        return "anonymous";
    }

    /**
     * 从请求中提取用户名
     */
    private String extractUsername(HttpServletRequest request) {
        if (request == null) {
            return "anonymous";
        }

        // 方式1：从请求头中获取
        String username = request.getHeader("X-Username");
        if (username != null) {
            return username;
        }

        // 方式2：从 Session 中获取
        Object usernameAttr = request.getSession().getAttribute("username");
        if (usernameAttr != null) {
            return usernameAttr.toString();
        }

        // 方式3：从请求参数中获取（仅用于测试）
        String usernameParam = request.getParameter("username");
        if (usernameParam != null) {
            return usernameParam;
        }

        return "anonymous";
    }
}
