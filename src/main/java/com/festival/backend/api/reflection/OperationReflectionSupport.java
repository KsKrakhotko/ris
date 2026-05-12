package com.festival.backend.api.reflection;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

public final class OperationReflectionSupport {

    private OperationReflectionSupport() {
    }

    public static List<String> documentedOperations(Class<?> controllerType) {
        return Arrays.stream(controllerType.getDeclaredMethods())
                .filter(m -> m.isAnnotationPresent(DocumentedOperation.class))
                .map(OperationReflectionSupport::describe)
                .toList();
    }

    private static String describe(Method method) {
        DocumentedOperation ann = method.getAnnotation(DocumentedOperation.class);
        return method.getName() + ": " + ann.value();
    }
}
