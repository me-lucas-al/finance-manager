package com.finance.manager.entity.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.finance.manager.valueobject.Email;
import com.finance.manager.valueobject.PersonName;
import org.junit.jupiter.api.Test;

class UserFactoryTest {

    @Test
    void registersAUserWithTheGivenData() {
        User user = UserFactory.register(new Email("ana@example.com"), "hash", new PersonName("Ana"));

        assertThat(user.getEmail()).isEqualTo(new Email("ana@example.com"));
        assertThat(user.getPasswordHash()).isEqualTo("hash");
        assertThat(user.getName()).isEqualTo("Ana");
    }

    @Test
    void alwaysStartsAsAnUnverifiedRegularUser() {
        User user = UserFactory.register(new Email("ana@example.com"), "hash", new PersonName("Ana"));

        assertThat(user.getRole()).isEqualTo(UserRole.USER);
        assertThat(user.getStatus()).isEqualTo(UserStatus.PENDING_VERIFICATION);
    }

    @Test
    void leavesTheIdAndTheDatesToThePersistenceLayer() {
        User user = UserFactory.register(new Email("ana@example.com"), "hash", new PersonName("Ana"));

        assertThat(user.getId()).isNull();
        assertThat(user.getCreatedAt()).isNull();
        assertThat(user.getUpdatedAt()).isNull();
    }
}
