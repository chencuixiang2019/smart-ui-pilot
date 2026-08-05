package com.aitestpilot.workbench.security;

import org.springframework.security.access.AccessDeniedException;

public class ApplicationAccessDeniedException extends AccessDeniedException {
    public ApplicationAccessDeniedException() {
        super("无权访问该应用数据");
    }
}
