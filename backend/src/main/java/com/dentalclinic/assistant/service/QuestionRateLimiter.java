package com.dentalclinic.assistant.service;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import com.dentalclinic.assistant.config.AiProperties;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;

// BR-64: mỗi tài khoản tối đa app.ai.questions-per-minute câu trong 60 giây gần nhất, đếm trong bộ nhớ
@Component
@RequiredArgsConstructor
public class QuestionRateLimiter {
    private static final long WINDOW_MS = 60_000;

    private final AiProperties properties;
    private final Clock clock;
    private final Map<Integer, Deque<Long>> history = new ConcurrentHashMap<>();

    public void acquire(Integer accountId) {
        long now = clock.millis();
        Deque<Long> times = history.computeIfAbsent(accountId, id -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && now - times.peekFirst() >= WINDOW_MS) {
                times.pollFirst();
            }
            if (times.size() >= properties.getQuestionsPerMinute()) {
                throw new AppException(ResponseCode.TOO_MANY_QUESTIONS);
            }
            times.addLast(now);
        }
    }
}
