package com.taskflowpro.shared.exception;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.core.MethodParameter;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("GlobalExceptionHandler")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/tasks");
        MDC.put("correlationId", "corr-123");
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Nested
    @DisplayName("handleBusinessException")
    class HandleBusinessException {

        @Test
        @DisplayName("retorna o status configurado na exceção com a mensagem original")
        void retornaStatusConfigurado() {
            BusinessException ex = BusinessException.conflict("Organização já existe");

            ResponseEntity<ErrorResponse> response = handler.handleBusinessException(ex, request);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(response.getBody().getMessage()).isEqualTo("Organização já existe");
            assertThat(response.getBody().getPath()).isEqualTo("/api/v1/tasks");
            assertThat(response.getBody().getCorrelationId()).isEqualTo("corr-123");
        }
    }

    @Nested
    @DisplayName("handleResourceNotFound")
    class HandleResourceNotFound {

        @Test
        @DisplayName("retorna 404 com a mensagem da exceção")
        void retorna404() {
            ResourceNotFoundException ex = new ResourceNotFoundException("Task", "abc-123");

            ResponseEntity<ErrorResponse> response = handler.handleResourceNotFound(ex, request);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(response.getBody().getMessage()).contains("Task").contains("abc-123");
        }
    }

    @Nested
    @DisplayName("handleValidationException")
    class HandleValidationException {

        @Test
        @DisplayName("retorna 422 com os erros de campo mapeados")
        void retorna422ComErrosDeCampo() {
            BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
            bindingResult.addError(new FieldError("request", "email", "deve ser um e-mail válido"));
            MethodParameter parameter = mock(MethodParameter.class);
            MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parameter, bindingResult);

            ResponseEntity<ErrorResponse> response = handler.handleValidationException(ex, request);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
            assertThat(response.getBody().getFieldErrors()).containsEntry("email", "deve ser um e-mail válido");
            assertThat(response.getBody().getError()).isEqualTo("Validation Failed");
        }

        @Test
        @DisplayName("usa mensagem padrão quando o campo não possui mensagem de erro")
        void usaMensagemPadraoQuandoSemMensagem() {
            BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
            bindingResult.addError(new FieldError("request", "name", null));
            MethodParameter parameter = mock(MethodParameter.class);
            MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parameter, bindingResult);

            ResponseEntity<ErrorResponse> response = handler.handleValidationException(ex, request);

            assertThat(response.getBody().getFieldErrors()).containsEntry("name", "Invalid value");
        }
    }

    @Nested
    @DisplayName("handleConstraintViolation")
    class HandleConstraintViolation {

        @Test
        @DisplayName("retorna 400 com os erros de restrição mapeados por propriedade")
        void retorna400ComErrosDeRestricao() {
            ConstraintViolation<?> violation = mock(ConstraintViolation.class);
            Path path = mock(Path.class);
            when(path.toString()).thenReturn("page");
            when(violation.getPropertyPath()).thenReturn(path);
            when(violation.getMessage()).thenReturn("deve ser positivo");

            ConstraintViolationException ex = new ConstraintViolationException(Set.of(violation));

            ResponseEntity<ErrorResponse> response = handler.handleConstraintViolation(ex, request);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(response.getBody().getFieldErrors()).containsEntry("page", "deve ser positivo");
            assertThat(response.getBody().getError()).isEqualTo("Constraint Violation");
        }
    }

    @Nested
    @DisplayName("handleAccessDenied")
    class HandleAccessDenied {

        @Test
        @DisplayName("retorna 403 com mensagem genérica")
        void retorna403() {
            ResponseEntity<ErrorResponse> response =
                handler.handleAccessDenied(new AccessDeniedException("sem permissão"), request);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
            assertThat(response.getBody().getMessage()).isEqualTo("Access denied");
        }
    }

    @Nested
    @DisplayName("handleAuthentication")
    class HandleAuthentication {

        @Test
        @DisplayName("retorna 401 com mensagem genérica")
        void retorna401() {
            ResponseEntity<ErrorResponse> response =
                handler.handleAuthentication(new BadCredentialsException("senha incorreta"), request);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
            assertThat(response.getBody().getMessage()).isEqualTo("Authentication required");
        }
    }

    @Nested
    @DisplayName("handleRateLimitExceeded")
    class HandleRateLimitExceeded {

        @Test
        @DisplayName("retorna 429 com a mensagem da exceção")
        void retorna429() {
            ResponseEntity<ErrorResponse> response =
                handler.handleRateLimitExceeded(new RateLimitExceededException(), request);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
            assertThat(response.getBody().getMessage()).contains("Too many requests");
        }

        @Test
        @DisplayName("aceita mensagem customizada")
        void aceitaMensagemCustomizada() {
            ResponseEntity<ErrorResponse> response =
                handler.handleRateLimitExceeded(new RateLimitExceededException("limite excedido"), request);

            assertThat(response.getBody().getMessage()).isEqualTo("limite excedido");
        }
    }

    @Nested
    @DisplayName("handleGenericException")
    class HandleGenericException {

        @Test
        @DisplayName("retorna 500 com mensagem genérica, sem vazar detalhes internos")
        void retorna500ComMensagemGenerica() {
            ResponseEntity<ErrorResponse> response =
                handler.handleGenericException(new RuntimeException("stack trace sensível"), request);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(response.getBody().getMessage()).doesNotContain("stack trace sensível");
            assertThat(response.getBody().getMessage()).contains("unexpected error occurred");
        }
    }
}
