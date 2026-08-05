package com.aitestpilot.workbench.security;

import com.aitestpilot.workbench.common.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/auth")
public class AuthenticationController {
    private final AuthenticationService authenticationService;
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;

    public AuthenticationController(AuthenticationService authenticationService,
            SessionAuthenticationStrategy sessionAuthenticationStrategy) {
        this.authenticationService = authenticationService;
        this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
    }

    @GetMapping(value = "/csrf", produces = "application/json;charset=UTF-8")
    public ApiResponse<CsrfResponse> csrf(CsrfToken csrfToken) {
        return ApiResponse.ok(new CsrfResponse(csrfToken.getHeaderName(), csrfToken.getToken()));
    }

    @PostMapping(value = "/login", consumes = "application/json", produces = "application/json;charset=UTF-8")
    public ApiResponse<AuthenticatedUser> login(@RequestBody LoginRequest request, HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        AuthenticatedUser user = authenticationService.login(request);
        Authentication authentication = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                user, null, user.getAuthorities());
        httpRequest.getSession(true);
        sessionAuthenticationStrategy.onAuthentication(authentication, httpRequest, httpResponse);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        return ApiResponse.ok(user);
    }

    @GetMapping(value = "/me", produces = "application/json;charset=UTF-8")
    public ResponseEntity<ApiResponse<AuthenticatedUser>> me(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<AuthenticatedUser>(false, "登录状态已失效，请重新登录", null));
        }
        return ResponseEntity.ok(ApiResponse.ok((AuthenticatedUser) authentication.getPrincipal()));
    }

    @PostMapping(value = "/logout", produces = "application/json;charset=UTF-8")
    public ApiResponse<Boolean> logout(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser) {
            authenticationService.recordLogout((AuthenticatedUser) authentication.getPrincipal());
        }
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        return ApiResponse.ok(Boolean.TRUE);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> badCredentials(BadCredentialsException error) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ApiResponse<Void>(false, "用户名或密码错误", null));
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiResponse<Void>> disabled(DisabledException error) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ApiResponse<Void>(false, "账号已停用，请联系管理员", null));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> invalidRequest(IllegalArgumentException error) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiResponse<Void>(false, error.getMessage(), null));
    }
}
