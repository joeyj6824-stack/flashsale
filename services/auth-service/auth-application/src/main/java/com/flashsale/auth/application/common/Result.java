package com.flashsale.auth.application.common;

import com.flashsale.auth.application.error.UseCaseError;

public sealed interface Result<S, E extends UseCaseError> permits Result.Success, Result.Failure {

    static <S, E extends UseCaseError> Result<S, E> ok(S value) {
        return new Success<>(value);
    }

    static <S, E extends UseCaseError> Result<S, E> fail(E error) {
        return new Failure<>(error);
    }

    boolean isSuccess();

    S value();

    E error();

    record Success<S, E extends UseCaseError>(S value) implements Result<S, E> {

        @Override
        public boolean isSuccess() {
            return true;
        }

        @Override
        public E error() {
            throw new IllegalStateException("result is success");
        }
    }

    record Failure<S, E extends UseCaseError>(E error) implements Result<S, E> {

        @Override
        public boolean isSuccess() {
            return false;
        }

        @Override
        public S value() {
            throw new IllegalStateException("result is failure");
        }
    }
}
