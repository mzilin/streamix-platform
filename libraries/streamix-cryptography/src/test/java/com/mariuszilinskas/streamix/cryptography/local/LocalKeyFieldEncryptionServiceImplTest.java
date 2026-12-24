package com.mariuszilinskas.streamix.cryptography.local;

import com.mariuszilinskas.streamix.cryptography.exception.CryptographyException;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalKeyFieldEncryptionServiceImplTest {

    private static final String VALID_KEY = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
    private static final String OTHER_KEY = "BAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";

    private final LocalKeyFieldEncryptionServiceImpl service =
            new LocalKeyFieldEncryptionServiceImpl(VALID_KEY);

    @Test
    void encryptThenDecrypt_returnsOriginalPlaintext() {
        // Arrange
        String plaintext = "my-secret-password";

        // Act & Assert
        assertThat(service.decrypt(service.encrypt(plaintext)))
                .isEqualTo(plaintext);
    }

    @Test
    void encrypt_producesDifferentCiphertextEachCall() {
        // Arrange
        String plaintext = "my-secret-password";

        // Act & Assert
        assertThat(service.encrypt(plaintext))
                .isNotEqualTo(service.encrypt(plaintext));
    }

    @Test
    void decrypt_withInvalidBase64_throwsCryptographyException() {
        assertThatThrownBy(() -> service.decrypt("not-valid-base64!!!"))
                .isInstanceOf(CryptographyException.class)
                .hasMessage("Invalid Base64 ciphertext");
    }

    @Test
    void decrypt_withInvalidEncryptedValue_throwsCryptographyException() {
        // Arrange
        String invalidEncryptedValue = Base64.getEncoder()
                .encodeToString(new byte[12]);

        // Act & Assert
        assertThatThrownBy(() -> service.decrypt(invalidEncryptedValue))
                .isInstanceOf(CryptographyException.class)
                .hasMessage("Invalid encrypted value");
    }

    @Test
    void constructor_withInvalidKey_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> new LocalKeyFieldEncryptionServiceImpl("not-a-key"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Encryption key must be valid Base64");
    }

    @Test
    void constructor_withInvalidKeyLength_throwsIllegalArgumentException() {
        // Arrange
        String invalidKey = Base64.getEncoder()
                .encodeToString(new byte[10]);

        // Act & Assert
        assertThatThrownBy(() -> new LocalKeyFieldEncryptionServiceImpl(invalidKey))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Encryption key must be 128, 192, or 256 bits");
    }

    @Test
    void decrypt_withWrongKey_throwsCryptographyException() {
        // Arrange
        String ciphertext = service.encrypt("hello");
        LocalKeyFieldEncryptionServiceImpl wrongKeyService =
                new LocalKeyFieldEncryptionServiceImpl(OTHER_KEY);

        // Act & Assert
        assertThatThrownBy(() -> wrongKeyService.decrypt(ciphertext))
                .isInstanceOf(CryptographyException.class);
    }
}