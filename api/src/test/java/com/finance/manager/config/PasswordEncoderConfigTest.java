package com.finance.manager.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.finance.manager.config.properties.PasswordHashingProperties;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class PasswordEncoderConfigTest {

    private final PasswordEncoder encoder = new PasswordEncoderConfig().passwordEncoder(new PasswordHashingProperties(19_456, 2, 1));

    @Test
    void hashesWithArgon2idAndTagsTheAlgorithm() {
        String hash = encoder.encode("correct horse battery staple");

        assertThat(hash).startsWith("{argon2@SpringSecurity_v5_8}$argon2id$");
    }

    @Test
    void usesAtLeastTheOwaspMinimumParameters() {
        String hash = encoder.encode("correct horse battery staple");

        assertThat(hash).contains("m=19456,t=2,p=1");
    }

    @Test
    void neverStoresThePasswordInTheHash() {
        String hash = encoder.encode("correct horse battery staple");

        assertThat(hash).doesNotContain("correct horse battery staple");
    }

    @Test
    void producesADifferentHashEachTimeBecauseOfTheSalt() {
        assertThat(encoder.encode("same-password")).isNotEqualTo(encoder.encode("same-password"));
    }

    @Test
    void acceptsTheRightPasswordAndRejectsTheWrongOne() {
        String hash = encoder.encode("right-password");

        assertThat(encoder.matches("right-password", hash)).isTrue();
        assertThat(encoder.matches("wrong-password", hash)).isFalse();
    }

    @Test
    void isCaseSensitive() {
        String hash = encoder.encode("Password");

        assertThat(encoder.matches("password", hash)).isFalse();
    }

    @Test
    void handlesLongPasswordsWithoutTruncating() {
        String longPassword = "a".repeat(200);
        String hash = encoder.encode(longPassword);

        assertThat(encoder.matches(longPassword, hash)).isTrue();
        assertThat(encoder.matches("a".repeat(199), hash)).isFalse();
    }

    @Test
    void handlesNonAsciiPasswords() {
        String hash = encoder.encode("sénha-ção-😀");

        assertThat(encoder.matches("sénha-ção-😀", hash)).isTrue();
    }

    @Test
    void doesNotAskForAnUpgradeOnAFreshHash() {
        assertThat(encoder.upgradeEncoding(encoder.encode("any-password"))).isFalse();
    }
}
