package io.github.designedev.ratelimiter.aop;

import io.github.designedev.ratelimiter.annotation.RateLimit;
import io.github.designedev.ratelimiter.exception.RateLimitKeyResolutionException;
import io.github.designedev.ratelimiter.internal.ControllerDetectionUtils;
import io.github.designedev.ratelimiter.internal.RateLimitManager;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
public class RateLimitAspect {

    private final RateLimitManager rateLimitManager;

    public RateLimitAspect(RateLimitManager rateLimitManager) {
        this.rateLimitManager = rateLimitManager;
    }

    @Around("@annotation(rateLimit)")
    public Object enforceRateLimit(ProceedingJoinPoint joinPoint, RateLimit rateLimit) throws Throwable {
        Class<?> targetClass = AopUtils.getTargetClass(joinPoint.getTarget());
        Method method = resolveMethod(joinPoint, targetClass);

        if (!ControllerDetectionUtils.isController(targetClass) || !Modifier.isPublic(method.getModifiers())) {
            return joinPoint.proceed();
        }

        rateLimitManager.consume(rateLimit.name(), currentRequest());
        return joinPoint.proceed();
    }

    private static Method resolveMethod(ProceedingJoinPoint joinPoint, Class<?> targetClass) {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        return AopUtils.getMostSpecificMethod(method, targetClass);
    }

    private static HttpServletRequest currentRequest() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes servletRequestAttributes)) {
            throw new RateLimitKeyResolutionException(
                    "No HttpServletRequest is bound to the current thread for rate limited invocation"
            );
        }
        return servletRequestAttributes.getRequest();
    }
}
