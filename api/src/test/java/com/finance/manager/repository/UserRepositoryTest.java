package com.finance.manager.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.finance.manager.entity.user.User;
import com.finance.manager.entity.user.UserFactory;
import com.finance.manager.entity.user.UserRole;
import com.finance.manager.entity.user.UserStatus;
import com.finance.manager.support.IntegrationTest;
import com.finance.manager.valueobject.Email;
import com.finance.manager.valueobject.PersonName;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class UserRepositoryTest extends IntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void savesAUserAndFindsItByEmail() {
        User saved = userRepository.saveAndFlush(UserFactory.register(new Email("ana@example.com"), "hash", new PersonName("Ana")));

        Optional<User> found = userRepository.findByEmail(new Email("ana@example.com"));

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
        assertThat(found.get().getEmail()).isEqualTo(new Email("ana@example.com"));
        assertThat(found.get().getRole()).isEqualTo(UserRole.USER);
        assertThat(found.get().getStatus()).isEqualTo(UserStatus.PENDING_VERIFICATION);
    }

    @Test
    void generatesTheIdAndTheDatesOnSave() {
        User saved = userRepository.saveAndFlush(UserFactory.register(new Email("bia@example.com"), "hash", new PersonName("Bia")));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void findsTheUserRegardlessOfTheCaseTheEmailWasTypedWith() {
        userRepository.saveAndFlush(UserFactory.register(new Email("Caio@Example.com"), "hash", new PersonName("Caio")));

        assertThat(userRepository.findByEmail(new Email("CAIO@EXAMPLE.COM"))).isPresent();
    }

    @Test
    void storesTheEmailAsNormalizedText() {
        userRepository.saveAndFlush(UserFactory.register(new Email("  Duda@Example.COM "), "hash", new PersonName("Duda")));

        String stored = jdbcTemplate.queryForObject("select email from users where name = 'Duda'", String.class);

        assertThat(stored).isEqualTo("duda@example.com");
    }

    @Test
    void returnsEmptyWhenTheEmailIsUnknown() {
        assertThat(userRepository.findByEmail(new Email("nobody@example.com"))).isEmpty();
    }

    @Test
    void reportsWhetherAnEmailExists() {
        userRepository.saveAndFlush(UserFactory.register(new Email("edu@example.com"), "hash", new PersonName("Edu")));

        assertThat(userRepository.existsByEmail(new Email("edu@example.com"))).isTrue();
        assertThat(userRepository.existsByEmail(new Email("nobody@example.com"))).isFalse();
    }

    @Test
    void rejectsADuplicateEmail() {
        userRepository.saveAndFlush(UserFactory.register(new Email("fabi@example.com"), "hash", new PersonName("Fabi")));

        assertThatThrownBy(() -> userRepository.saveAndFlush(
                UserFactory.register(new Email("FABI@example.com"), "hash", new PersonName("Outra"))))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theDatabaseRejectsAnUpperCaseEmailInsertedDirectly() {
        assertThatThrownBy(() -> jdbcTemplate.update(
                "insert into users (email, password_hash, name, role, status) values (?, ?, ?, ?, ?)",
                "GABI@EXAMPLE.COM", "hash", "Gabi", "USER", "ACTIVE"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theDatabaseRejectsAnUnknownRole() {
        assertThatThrownBy(() -> jdbcTemplate.update(
                "insert into users (email, password_hash, name, role, status) values (?, ?, ?, ?, ?)",
                "hugo@example.com", "hash", "Hugo", "SUPERUSER", "ACTIVE"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
