package com.finance.manager.usecase.user;

import com.finance.manager.entity.user.User;
import com.finance.manager.entity.user.UserFactory;
import com.finance.manager.exception.DomainException;
import com.finance.manager.exception.user.UserErrorCode;
import com.finance.manager.repository.UserRepository;
import com.finance.manager.valueobject.Email;
import com.finance.manager.valueobject.Password;
import com.finance.manager.valueobject.PersonName;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class SignUpUseCase {
    private static final int NAME_MAX_LENGTH = 120;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public User execute(Email email, Password password, PersonName name) {
        if(userRepository.existsByEmail(email)) throw emailInUse();

        User user = UserFactory.register(email, passwordEncoder.encode(password.value()), name);
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw emailInUse();
        }
    }
    private DomainException emailInUse() {
        return new DomainException(UserErrorCode.EMAIL_ALREADY_IN_USE);
    }
}
