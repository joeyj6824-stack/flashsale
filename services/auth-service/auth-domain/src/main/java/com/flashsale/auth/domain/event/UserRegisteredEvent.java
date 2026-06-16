package com.flashsale.auth.domain.event;

import com.flashsale.auth.domain.model.Identifier;
import com.flashsale.auth.domain.model.UserId;

public record UserRegisteredEvent(UserId userId, Identifier identifier) {
}
