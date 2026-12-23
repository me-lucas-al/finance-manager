package com.finance.manager.usecase.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.finance.manager.entity.user.User;
import com.finance.manager.entity.user.UserRole;
import com.finance.manager.entity.user.UserStatus;
import com.finance.manager.exception.DomainException;
import com.finance.manager.exception.user.UserErrorCode;
import com.finance.manager.repository.UserRepository;
import com.finance.manager.support.IntegrationTest;
import com.finance.manager.valueobject.Email;
import com.finance.manager.valueobject.Password;
import com.finance.manager.valueobject.PersonName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class SignUpUseCaseTest extends IntegrationTest {

    private static final Password PASSWORD = new Password("a-long-enough-passphrase");

    @Autowired
    private SignUpUseCase signUp;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void registersAnUnverifiedRegularUser() {
        User user = signUp.execute(new Email("ana@example.com"), PASSWORD, new PersonName("Ana"));

        assertThat(user.getId()).isNotNull();
        assertThat(user.getEmail()).isEqualTo(new Email("ana@example.com"));
        assertThat(user.getName()).isEqualTo("Ana");
        assertThat(user.getRole()).isEqualTo(UserRole.USER);
        assertThat(user.getStatus()).isEqualTo(UserStatus.PENDING_VERIFICATION);
    }

    @Test
    void storesAnArgon2HashAndNeverThePassword() {
        User user = signUp.execute(new Email("bia@example.com"), PASSWORD, new PersonName("Bia"));

        assertThat(user.getPasswordHash()).doesNotContain(PASSWORD.value());
        assertThat(user.getPasswordHash()).startsWith("{argon2@SpringSecurity_v5_8}$argon2id$");
        assertThat(passwordEncoder.matches(PASSWORD.value(), user.getPasswordHash())).isTrue();
    }

    @Test
    void rejectsAnEmailThatIsAlreadyInUse() {
        signUp.execute(new Email("duda@example.com"), PASSWORD, new PersonName("Duda"));

        assertThatThrownBy(() -> signUp.execute(new Email("duda@example.com"), PASSWORD, new PersonName("Outra")))
                .isInstanceOfSatisfying(DomainException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(UserErrorCode.EMAIL_ALREADY_IN_USE));
    }

    @Test
    void treatsTheSameEmailWithDifferentCaseAsTaken() {
        signUp.execute(new Email("edu@example.com"), PASSWORD, new PersonName("Edu"));

        assertThatThrownBy(() -> signUp.execute(new Email("EDU@Example.com"), PASSWORD, new PersonName("Outro")))
                .isInstanceOfSatisfying(DomainException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(UserErrorCode.EMAIL_ALREADY_IN_USE));
    }

    @Test
    void doesNotCreateASecondUserWhenTheEmailIsTaken() {
        signUp.execute(new Email("fabi@example.com"), PASSWORD, new PersonName("Fabi"));

        assertThatThrownBy(() -> signUp.execute(new Email("fabi@example.com"), PASSWORD, new PersonName("Outra")))
                .isInstanceOf(DomainException.class);

        assertThat(userRepository.findAll().stream().filter(user -> user.getEmail().equals(new Email("fabi@example.com"))))
                .hasSize(1);
    }
}
