package com.github.restful.tool.utils.diagnostic;

import org.jetbrains.annotations.NotNull;

/**
 * @author ZhangYuanSheng
 * @version 1.0
 */
public class LoggerManager {

    public static final String LOG_FILE = "E://logs/RestfulTool.log";

    private static FileAppender FILE_APPENDER;

    @NotNull
    private static FileAppender getAppender() {
        if (FILE_APPENDER == null) {
            FILE_APPENDER = new FileAppender(LOG_FILE);
        }
        return FILE_APPENDER;
    }

    @NotNull
    public static com.intellij.openapi.diagnostic.Logger getLogger(@NotNull String className) {
        return com.intellij.openapi.diagnostic.Logger.getInstance(className);
    }

    @NotNull
    public static com.intellij.openapi.diagnostic.Logger getLogger(@NotNull Class<?> clazz) {
        return com.intellij.openapi.diagnostic.Logger.getInstance(clazz);
    }
}
