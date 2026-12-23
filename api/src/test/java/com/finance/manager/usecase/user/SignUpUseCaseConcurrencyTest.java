package com.finance.manager.usecase.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.finance.manager.entity.user.User;
import com.finance.manager.exception.DomainException;
import com.finance.manager.exception.user.UserErrorCode;
import com.finance.manager.repository.UserRepository;
import com.finance.manager.valueobject.Email;
import com.finance.manager.valueobject.Password;
import com.finance.manager.valueobject.PersonName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

class SignUpUseCaseConcurrencyTest {

    private static final Password PASSWORD = new Password("a-long-enough-passphrase");

    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final SignUpUseCase signUp = new SignUpUseCase(userRepository, passwordEncoder);

    @Test
    void turnsALateUniquenessViolationIntoTheSameDomainError() {
        when(userRepository.existsByEmail(any(Email.class))).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(userRepository.saveAndFlush(any(User.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> signUp.execute(new Email("race@example.com"), PASSWORD, new PersonName("Race")))
                .isInstanceOfSatisfying(DomainException.class, exception ->
                        assertThat(exception.getErrorCode()).isEqualTo(UserErrorCode.EMAIL_ALREADY_IN_USE));
    }

    @Test
    void doesNotHashThePasswordWhenTheEmailIsAlreadyTaken() {
        when(userRepository.existsByEmail(any(Email.class))).thenReturn(true);

        assertThatThrownBy(() -> signUp.execute(new Email("taken@example.com"), PASSWORD, new PersonName("Taken")))
                .isInstanceOf(DomainException.class);

        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).saveAndFlush(any());
    }
}
