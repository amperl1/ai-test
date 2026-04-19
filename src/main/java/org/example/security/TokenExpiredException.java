package org.example.security;

import org.springframework.security.core.AuthenticationException;

/**
 * Token 过期异常
 */
public class TokenExpiredException extends AuthenticationException {

    public TokenExpiredException(String msg) {
        super(msg);
    }

    public TokenExpiredException(String msg, Throwable cause) {
        super(msg, cause);
    }
}
