package com.flashsale.auth.domain.event;

import com.flashsale.auth.domain.model.Identifier;
import com.flashsale.auth.domain.model.UserId;

public record UserVerifiedEvent(UserId userId, Identifier identifier) {
}
