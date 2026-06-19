package com.flashsale.auth.domain.model;

import com.flashsale.auth.domain.exception.InvalidOtpException;

import java.time.Instant;
import java.util.Objects;

public final class OtpChallenge {

    private final String code;
    private final Instant expiresAt;

    private OtpChallenge(String code, Instant expiresAt) {
        this.code = code;
        this.expiresAt = expiresAt;
    }

    public static OtpChallenge create(String code, Instant expiresAt) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("otp code must not be blank");
        }
        if (expiresAt == null || !expiresAt.isAfter(Instant.now())) {
            throw new IllegalArgumentException("otp expiry must be in the future");
        }
        return new OtpChallenge(code, expiresAt);
    }

    public static OtpChallenge reconstitute(String code, Instant expiresAt) {
        return new OtpChallenge(code, expiresAt);
    }

    public void verify(String input, Instant now, User.PasswordMatcher matcher) {
        if (now.isAfter(expiresAt)) {
            throw new InvalidOtpException("otp has expired");
        }
        if (!matcher.matches(input, code)) {
            throw new InvalidOtpException("invalid otp");
        }
    }

    public String code() {
        return code;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof OtpChallenge that)) {
            return false;
        }
        return code.equals(that.code) && expiresAt.equals(that.expiresAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, expiresAt);
    }
}
