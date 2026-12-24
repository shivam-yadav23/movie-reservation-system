package com.project.movie_reservation_system.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class SecurityAuditLogger {

    public void log(String event, String target) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String actor = authentication == null ? "anonymous" : authentication.getName();
        log.info("AUDIT event={} actor={} target={}", event, clean(actor), clean(target));
    }

    private static String clean(String value) {
        return value == null ? "-" : value.replaceAll("\\p{Cntrl}", "_");
    }
}
