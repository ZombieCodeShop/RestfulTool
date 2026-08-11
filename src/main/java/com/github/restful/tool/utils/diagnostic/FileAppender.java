package com.github.restful.tool.utils.diagnostic;

import org.jetbrains.annotations.NotNull;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * @author ZhangYuanSheng
 * @version 1.0
 */
public class FileAppender {

    public static final String DEFAULT_PATTERN = "[%-5p] %d{yyyy-MM-dd HH:mm:ss,SSS} method:%l%n%m%n";

    private final String logFile;

    public FileAppender(@NotNull String logFile) {
        this(logFile, DEFAULT_PATTERN);
    }

    public FileAppender(@NotNull String logFile, @NotNull String pattern) {
        this.logFile = logFile;
    }

    public void applyDebug(@NotNull Object logger) {
        // stub: log4j 1.x removed in modern IDEA
    }

    public void applyInfo(@NotNull Object logger) {
        // stub
    }

    public void applyWarn(@NotNull Object logger) {
        // stub
    }

    public void applyError(@NotNull Object logger) {
        // stub
    }

    public void apply(@NotNull Object logger, @NotNull Object level) {
        // stub
    }
}
