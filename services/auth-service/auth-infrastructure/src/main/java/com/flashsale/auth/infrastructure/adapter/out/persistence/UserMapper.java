package com.flashsale.auth.infrastructure.adapter.out.persistence;

import com.flashsale.auth.domain.model.Identifier;
import com.flashsale.auth.domain.model.OtpChallenge;
import com.flashsale.auth.domain.model.User;
import com.flashsale.auth.domain.model.UserId;

final class UserMapper {

    private UserMapper() {
    }

    static UserJpaEntity toEntity(User user) {
        UserJpaEntity entity = new UserJpaEntity();
        entity.setId(user.id().value());
        if (user.identifier().isEmail()) {
            entity.setEmail(user.identifier().value());
        } else {
            entity.setPhone(user.identifier().value());
        }
        entity.setPasswordHash(user.passwordHash());
        if (user.otpChallenge() != null) {
            entity.setOtpSecret(user.otpChallenge().code());
            entity.setOtpExpiresAt(user.otpChallenge().expiresAt());
        } else {
            entity.setOtpSecret(null);
            entity.setOtpExpiresAt(null);
        }
        entity.setVerified(user.verified());
        entity.setCreatedAt(user.createdAt());
        entity.setUpdatedAt(user.updatedAt());
        return entity;
    }

    static User toDomain(UserJpaEntity entity) {
        Identifier identifier = entity.getEmail() != null
                ? Identifier.of(entity.getEmail())
                : Identifier.of(entity.getPhone());

        OtpChallenge otpChallenge = null;
        if (entity.getOtpSecret() != null && entity.getOtpExpiresAt() != null) {
            otpChallenge = OtpChallenge.reconstitute(entity.getOtpSecret(), entity.getOtpExpiresAt());
        }

        return User.reconstitute(
                UserId.of(entity.getId()),
                identifier,
                entity.getPasswordHash(),
                entity.isVerified(),
                otpChallenge,
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }
}
