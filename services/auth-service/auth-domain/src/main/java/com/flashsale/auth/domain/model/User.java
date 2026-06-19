package com.flashsale.auth.domain.model;

import com.flashsale.auth.domain.event.UserRegisteredEvent;
import com.flashsale.auth.domain.event.UserVerifiedEvent;
import com.flashsale.domain.model.UserId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class User {

    private final UserId id;
    private final Identifier identifier;
    private final String passwordHash;
    private final boolean verified;
    private final OtpChallenge otpChallenge;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final List<Object> domainEvents;

    private User(
            UserId id,
            Identifier identifier,
            String passwordHash,
            boolean verified,
            OtpChallenge otpChallenge,
            Instant createdAt,
            Instant updatedAt,
            List<Object> domainEvents) {
        this.id = id;
        this.identifier = identifier;
        this.passwordHash = passwordHash;
        this.verified = verified;
        this.otpChallenge = otpChallenge;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.domainEvents = domainEvents;
    }

    public static User reconstitute(
            UserId id,
            Identifier identifier,
            String passwordHash,
            boolean verified,
            OtpChallenge otpChallenge,
            Instant createdAt,
            Instant updatedAt) {
        return new User(
                id,
                identifier,
                passwordHash,
                verified,
                otpChallenge,
                createdAt,
                updatedAt,
                new ArrayList<>());
    }

    public static User register(Identifier identifier, String passwordHash, OtpChallenge otpChallenge) {
        Instant now = Instant.now();
        User user = new User(
                UserId.generate(),
                identifier,
                passwordHash,
                false,
                otpChallenge,
                now,
                now,
                new ArrayList<>());
        user.domainEvents.add(new UserRegisteredEvent(user.id, identifier));
        return user;
    }

    public User verifyOtp(String otp, Instant now, PasswordMatcher matcher) {
        if (verified) {
            throw new IllegalStateException("user is already verified");
        }
        if (otpChallenge == null) {
            throw new IllegalStateException("otp is no longer valid");
        }
        otpChallenge.verify(otp, now, matcher);
        User verifiedUser = new User(
                id,
                identifier,
                passwordHash,
                true,
                null,
                createdAt,
                now,
                new ArrayList<>(domainEvents));
        verifiedUser.domainEvents.add(new UserVerifiedEvent(id, identifier));
        return verifiedUser;
    }

    public boolean matchesPassword(String rawPassword, PasswordMatcher matcher) {
        return matcher.matches(rawPassword, passwordHash);
    }

    public List<Object> pullDomainEvents() {
        List<Object> events = new ArrayList<>(domainEvents);
        domainEvents.clear();
        return Collections.unmodifiableList(events);
    }

    public UserId id() {
        return id;
    }

    public Identifier identifier() {
        return identifier;
    }

    public String passwordHash() {
        return passwordHash;
    }

    public boolean verified() {
        return verified;
    }

    public OtpChallenge otpChallenge() {
        return otpChallenge;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    @FunctionalInterface
    public interface PasswordMatcher {
        boolean matches(String rawPassword, String passwordHash);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof User user)) {
            return false;
        }
        return id.equals(user.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
