package com.taskflowpro.auth.application.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("MfaTotpService")
class MfaTotpServiceTest {

    private MfaTotpService service;

    @BeforeEach
    void setUp() {
        service = new MfaTotpService();
    }

    @Nested
    @DisplayName("generateSecret")
    class GenerateSecret {

        @Test
        @DisplayName("deve gerar secret Base32 não vazio")
        void deveGerarSecretBase32() {
            String secret = service.generateSecret();
            assertThat(secret).isNotBlank();
            assertThat(secret).matches("[A-Z2-7]+");
        }

        @Test
        @DisplayName("deve gerar secrets diferentes a cada chamada")
        void deveGerarSecretsUnicos() {
            String s1 = service.generateSecret();
            String s2 = service.generateSecret();
            assertThat(s1).isNotEqualTo(s2);
        }
    }

    @Nested
    @DisplayName("getQrCodeUri")
    class GetQrCodeUri {

        @Test
        @DisplayName("deve retornar URI com formato otpauth válido")
        void deveRetornarUriOtpauth() {
            String uri = service.getQrCodeUri("user@example.com", "JBSWY3DPEHPK3PXP", "TaskFlow");
            assertThat(uri).startsWith("otpauth://totp/");
            assertThat(uri).contains("secret=JBSWY3DPEHPK3PXP");
            assertThat(uri).contains("issuer=TaskFlow");
            assertThat(uri).contains("digits=6");
            assertThat(uri).contains("period=30");
        }

        @Test
        @DisplayName("deve codificar email com espaços no URI")
        void deveCodificarEmailNoUri() {
            String uri = service.getQrCodeUri("user+tag@example.com", "SECRET", "My App");
            assertThat(uri).doesNotContain("+");
            assertThat(uri).contains("%20");
        }
    }

    @Nested
    @DisplayName("verify")
    class Verify {

        @Test
        @DisplayName("deve retornar false para código zero inválido")
        void deveRetornarFalseParaCodigoInvalido() {
            String secret = service.generateSecret();
            boolean result = service.verify(secret, 0);
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("deve retornar false para secret vazio")
        void deveRetornarFalseParaSecretInvalido() {
            boolean result = service.verify("AAAA", 999999);
            assertThat(result).isFalse();
        }
    }

    @Nested
    @DisplayName("generateBackupCodes")
    class GenerateBackupCodes {

        @Test
        @DisplayName("deve gerar 8 códigos de backup")
        void deveGerar8Codigos() {
            List<String> codes = service.generateBackupCodes();
            assertThat(codes).hasSize(8);
        }

        @Test
        @DisplayName("cada código deve ter 8 dígitos")
        void cadaCodigoDeveTer8Digitos() {
            List<String> codes = service.generateBackupCodes();
            codes.forEach(code -> assertThat(code).matches("\\d{8}"));
        }

        @Test
        @DisplayName("códigos gerados devem ser únicos")
        void codigosDevemSerUnicos() {
            List<String> codes = service.generateBackupCodes();
            assertThat(codes).doesNotHaveDuplicates();
        }
    }

    @Nested
    @DisplayName("encodeBackupCodes / decodeBackupCodes")
    class EncodeDecodeBackupCodes {

        @Test
        @DisplayName("deve codificar lista como string separada por vírgula")
        void deveCodificarListaComoString() {
            List<String> codes = List.of("12345678", "87654321", "11111111");
            String encoded = service.encodeBackupCodes(codes);
            assertThat(encoded).isEqualTo("12345678,87654321,11111111");
        }

        @Test
        @DisplayName("deve decodificar string de volta para lista")
        void deveDecodificarStringParaLista() {
            String encoded = "12345678,87654321";
            List<String> decoded = service.decodeBackupCodes(encoded);
            assertThat(decoded).containsExactly("12345678", "87654321");
        }

        @Test
        @DisplayName("deve retornar lista vazia para string nula")
        void deveRetornarListaVaziaParaNulo() {
            List<String> decoded = service.decodeBackupCodes(null);
            assertThat(decoded).isEmpty();
        }

        @Test
        @DisplayName("deve retornar lista vazia para string em branco")
        void deveRetornarListaVaziaParaEmBranco() {
            List<String> decoded = service.decodeBackupCodes("");
            assertThat(decoded).isEmpty();
        }

        @Test
        @DisplayName("encode → decode deve ser idempotente")
        void encodeDecodDeveSerIdempotente() {
            List<String> original = service.generateBackupCodes();
            String encoded = service.encodeBackupCodes(original);
            List<String> decoded = service.decodeBackupCodes(encoded);
            assertThat(decoded).isEqualTo(original);
        }
    }
}
