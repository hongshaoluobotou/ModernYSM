package com.elfmcys.yesstevemodel.client.compat;

import com.elfmcys.yesstevemodel.YesSteveModel;

import java.time.Duration;

/** 每个联动阶段独立限频；可从动画工作线程和渲染线程调用。 */
public final class CompatWarning {
    private static final long INTERVAL_NANOS = Duration.ofSeconds(30).toNanos();

    private final String integration;
    private final String stage;
    private long lastWarning;
    private boolean warned;

    public CompatWarning(String integration, String stage) {
        this.integration = integration;
        this.stage = stage;
    }

    public synchronized void warn(RuntimeException exception) {
        long now = System.nanoTime();
        if (warned && now - lastWarning < INTERVAL_NANOS) return;
        warned = true;
        lastWarning = now;
        YesSteveModel.LOGGER.warn("{} integration failed at {}", integration, stage, exception);
    }
}
