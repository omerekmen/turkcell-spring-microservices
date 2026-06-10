package com.turkcell.common.mediator.logging;

public interface RequestLogWriter {

    void write(RequestLogEntry entry);
}