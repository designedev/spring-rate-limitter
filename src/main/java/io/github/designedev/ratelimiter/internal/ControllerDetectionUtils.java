package io.github.designedev.ratelimiter.internal;

import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Controller;

public final class ControllerDetectionUtils {

    private ControllerDetectionUtils() {
    }

    public static boolean isController(Class<?> targetClass) {
        return AnnotatedElementUtils.hasAnnotation(targetClass, Controller.class);
    }
}
