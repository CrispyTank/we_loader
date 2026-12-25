package io.weloader.core;

import io.weloader.api.context.ModLogger;
import io.weloader.util.Log;

/**
 * 模组日志门面内部实现：把模组日志加上模组 id 前缀后转发到内部 {@link Log}。
 */
final class ModLoggerImpl implements ModLogger {

    private final String modId;

    ModLoggerImpl(String modId) {
        this.modId = modId;
    }

    @Override
    public void info(String message) {
        Log.info("[" + modId + "] " + message);
    }

    @Override
    public void warn(String message) {
        Log.warn("[" + modId + "] " + message);
    }

    @Override
    public void error(String message) {
        Log.error("[" + modId + "] " + message);
    }
}
