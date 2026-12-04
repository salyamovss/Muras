package com.library.muras.common.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import org.springframework.boot.logging.structured.StructuredLogFormatter;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

public class PrettyJsonLogFormatter implements StructuredLogFormatter<ILoggingEvent> {

    private final JsonMapper mapper = JsonMapper.builder()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .build();

    @Override
    public String format(ILoggingEvent event) {
        Map<String, Object> log = new LinkedHashMap<>();
        log.put("time", Instant.ofEpochMilli(event.getTimeStamp()).toString());
        log.put("level", event.getLevel().toString());
        log.put("logger", event.getLoggerName());
        log.put("thread", event.getThreadName());
        log.put("message", event.getFormattedMessage());
        if (!event.getMDCPropertyMap().isEmpty()) {
            log.put("mdc", event.getMDCPropertyMap());
        }
        if (event.getThrowableProxy() != null) {
            log.put("error", ThrowableProxyUtil.asString(event.getThrowableProxy()));
        }
        return mapper.writeValueAsString(log) + System.lineSeparator() + System.lineSeparator();    }
}