package com.turkcell.common.exception;

public interface ExceptionLogWriter {
    void write(ExceptionLogEntry entry);
}
