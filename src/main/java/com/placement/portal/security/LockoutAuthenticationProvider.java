package com.placement.portal.security;

import com.placement.portal.service.LoginAttemptService;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

// Wraps the normal password check with the login lockout (LoginAttemptService):
// a locked email is refused before its password is even checked, every wrong password
// (or unknown email) is counted, and a successful login clears the count.
// Used by every login: the three web login pages and the HTTP Basic API chains.
public class LockoutAuthenticationProvider implements AuthenticationProvider {

    private final AuthenticationProvider delegate;
    private final String area;
    private final LoginAttemptService attempts;

    public LockoutAuthenticationProvider(AuthenticationProvider delegate, String area, LoginAttemptService attempts) {
        this.delegate = delegate;
        this.area = area;
        this.attempts = attempts;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String email = authentication.getName();
        if (attempts.lockedUntil(area, email).isPresent()) {
            throw new LockedException("Too many failed sign-in attempts. Try again in "
                    + attempts.getLockMinutes() + " minutes.");
        }
        Authentication result;
        try {
            result = delegate.authenticate(authentication);
        } catch (BadCredentialsException e) {
            if (attempts.recordFailure(area, email)) {
                throw new LockedException("Too many failed sign-in attempts. Try again in "
                        + attempts.getLockMinutes() + " minutes.", e);
            }
            throw e;
        }
        if (result != null) {
            attempts.recordSuccess(area, email);
        }
        return result;
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return delegate.supports(authentication);
    }
}
