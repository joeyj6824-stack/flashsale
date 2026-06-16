package com.flashsale.auth.domain.model;

import java.util.Objects;
import java.util.regex.Pattern;

public final class Identifier {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^\\+?[0-9]{8,15}$");

    private final String value;
    private final Type type;

    private Identifier(String value, Type type) {
        this.value = value;
        this.type = type;
    }

    public static Identifier of(String raw) {
        String value = Objects.requireNonNull(raw, "identifier must not be null").trim();
        if (EMAIL_PATTERN.matcher(value).matches()) {
            return new Identifier(value.toLowerCase(), Type.EMAIL);
        }
        if (PHONE_PATTERN.matcher(value).matches()) {
            return new Identifier(value, Type.PHONE);
        }
        throw new IllegalArgumentException("identifier must be a valid email or phone number");
    }

    public String value() {
        return value;
    }

    public Type type() {
        return type;
    }

    public boolean isEmail() {
        return type == Type.EMAIL;
    }

    public boolean isPhone() {
        return type == Type.PHONE;
    }

    public enum Type {
        EMAIL,
        PHONE
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Identifier that)) {
            return false;
        }
        return value.equals(that.value) && type == that.type;
    }

    @Override
    public int hashCode() {
        return Objects.hash(value, type);
    }

    @Override
    public String toString() {
        return value;
    }
}
