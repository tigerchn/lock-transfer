package com.locktransfer.lock.key;

import com.locktransfer.lock.annotation.DistributedLock;
import com.locktransfer.lock.enums.LockScene;
import com.locktransfer.lock.properties.LockProperties;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class LockKeyBuilder {

    private static final String KEY_SEPARATOR = ":";

    private final LockProperties lockProperties;
    private final ExpressionParser parser = new SpelExpressionParser();
    private final ParameterNameDiscoverer nameDiscoverer = new DefaultParameterNameDiscoverer();
    private final ConcurrentHashMap<String, Expression> expressionCache = new ConcurrentHashMap<>();

    public List<String> build(ProceedingJoinPoint joinPoint, DistributedLock annotation) {
        EvaluationContext context = buildContext(joinPoint);
        Set<String> bizKeys = new LinkedHashSet<>();
        for (String expression : annotation.keys()) {
            if (!StringUtils.hasText(expression)) {
                continue;
            }
            collect(bizKeys, evaluate(expression, context));
        }
        if (bizKeys.isEmpty()) {
            throw new IllegalArgumentException("distributed lock keys resolved empty, scene=" + resolveSceneCode(annotation));
        }

        String scenePrefix = resolveScenePrefix(annotation);
        String globalPrefix = lockProperties.getKeyPrefix();
        List<String> redisKeys = new ArrayList<>(bizKeys.size());
        for (String bizKey : bizKeys) {
            redisKeys.add(globalPrefix + KEY_SEPARATOR + scenePrefix + KEY_SEPARATOR + sanitize(bizKey));
        }
        redisKeys.sort(String::compareTo);
        return redisKeys;
    }

    public String resolveSceneCode(DistributedLock annotation) {
        if (annotation.scene() == LockScene.CUSTOM) {
            if (!StringUtils.hasText(annotation.sceneCode())) {
                throw new IllegalArgumentException("sceneCode is required when LockScene.CUSTOM is used");
            }
            return annotation.sceneCode();
        }
        return annotation.scene().name();
    }

    private String resolveScenePrefix(DistributedLock annotation) {
        if (annotation.scene() == LockScene.CUSTOM) {
            return sanitize(annotation.sceneCode().trim());
        }
        return annotation.scene().getPrefix();
    }

    private Object evaluate(String expression, EvaluationContext context) {
        Expression exp = expressionCache.computeIfAbsent(expression, parser::parseExpression);
        return exp.getValue(context);
    }

    private void collect(Set<String> target, Object value) {
        if (value == null) {
            throw new IllegalArgumentException("distributed lock key expression resolved to null");
        }
        if (value instanceof Collection<?> collection) {
            for (Object item : collection) {
                collect(target, item);
            }
            return;
        }
        if (value.getClass().isArray()) {
            int length = Array.getLength(value);
            for (int i = 0; i < length; i++) {
                collect(target, Array.get(value, i));
            }
            return;
        }
        String key = String.valueOf(value).trim();
        if (!StringUtils.hasText(key)) {
            throw new IllegalArgumentException("distributed lock key is blank");
        }
        target.add(key);
    }

    private String sanitize(String raw) {
        return raw.replace(KEY_SEPARATOR, "_");
    }

    private EvaluationContext buildContext(ProceedingJoinPoint joinPoint) {
        StandardEvaluationContext context = new StandardEvaluationContext();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = AopUtils.getMostSpecificMethod(signature.getMethod(), joinPoint.getTarget().getClass());
        String[] names = nameDiscoverer.getParameterNames(method);
        Object[] args = joinPoint.getArgs();
        if (names != null) {
            for (int i = 0; i < names.length; i++) {
                context.setVariable(names[i], args[i]);
            }
        }
        for (int i = 0; i < args.length; i++) {
            context.setVariable("p" + i, args[i]);
            context.setVariable("a" + i, args[i]);
        }
        return context;
    }
}
