package rip.ysm.compat.carryon;

import com.elfmcys.yesstevemodel.client.compat.CompatWarning;

/** 只隔离联动中的运行时异常，不拦截 JVM 错误。 */
final class CarryOnRenderErrors {
    enum Stage {
        QUERY, TICK, CACHE_CLEANUP, PREPARE, SUBMIT, FALLBACK, FIRST_PERSON;

        private final CompatWarning warning = new CompatWarning("Carry On", name());

        void warn(RuntimeException exception) {
            warning.warn(exception);
        }
    }

    private CarryOnRenderErrors() {}
}
