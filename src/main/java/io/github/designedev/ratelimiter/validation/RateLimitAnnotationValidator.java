package io.github.designedev.ratelimiter.validation;

import io.github.designedev.ratelimiter.annotation.RateLimit;
import io.github.designedev.ratelimiter.config.RateLimiterProperties;
import io.github.designedev.ratelimiter.exception.RateLimitConfigurationException;
import io.github.designedev.ratelimiter.internal.ControllerDetectionUtils;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;

public class RateLimitAnnotationValidator implements SmartInitializingSingleton {

    private static final Logger log = LoggerFactory.getLogger(RateLimitAnnotationValidator.class);

    private final ListableBeanFactory beanFactory;
    private final RateLimiterProperties properties;

    public RateLimitAnnotationValidator(ListableBeanFactory beanFactory, RateLimiterProperties properties) {
        this.beanFactory = beanFactory;
        this.properties = properties;
    }

    @Override
    public void afterSingletonsInstantiated() {
        Set<String> inspectedMethods = new HashSet<>();

        for (String beanName : beanFactory.getBeanDefinitionNames()) {
            Object bean = beanFactory.getBean(beanName);
            Class<?> targetClass = ClassUtils.getUserClass(AopUtils.getTargetClass(bean));

            ReflectionUtils.doWithMethods(targetClass, method -> inspectMethod(targetClass, method, inspectedMethods),
                    ReflectionUtils.USER_DECLARED_METHODS);
        }
    }

    private void inspectMethod(Class<?> targetClass, Method method, Set<String> inspectedMethods) {
        RateLimit annotation = AnnotatedElementUtils.findMergedAnnotation(method, RateLimit.class);
        if (annotation == null) {
            return;
        }

        String signature = targetClass.getName() + "#" + method.toGenericString();
        if (!inspectedMethods.add(signature)) {
            return;
        }

        if (!properties.getPolicies().containsKey(annotation.name())) {
            throw new RateLimitConfigurationException(
                    "Method " + signature + " references unknown rate limit policy '" + annotation.name() + "'"
            );
        }

        if (!ControllerDetectionUtils.isController(targetClass)) {
            log.warn("@RateLimit on non-controller method will not be applied: {}", signature);
        }
        if (!Modifier.isPublic(method.getModifiers())) {
            log.warn("@RateLimit on non-public method will not be applied: {}", signature);
        }
        if (Modifier.isFinal(targetClass.getModifiers())) {
            log.warn("@RateLimit declared on final controller class may not be proxied correctly: {}", targetClass.getName());
        }
        if (Modifier.isFinal(method.getModifiers())) {
            log.warn("@RateLimit declared on final method may not be proxied correctly: {}", signature);
        }
    }
}

