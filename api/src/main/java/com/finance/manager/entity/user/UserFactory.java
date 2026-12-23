package com.finance.manager.entity.user;

import com.finance.manager.valueobject.Email;
import com.finance.manager.valueobject.PersonName;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class UserFactory {
    public static User register(Email email, String passwordHash, PersonName name) {
        return new User(email, passwordHash, name.value(), UserRole.USER, UserStatus.PENDING_VERIFICATION);
    }
}