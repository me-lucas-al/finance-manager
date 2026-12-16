package com.finance.manager.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.finance.manager.valueobject.Email;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new ThrowingController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void mapsAValidationErrorToBadRequestWithItsCode() throws Exception {
        mockMvc.perform(get("/test/invalid-email"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("email.invalid"))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void mapsAConflictToConflict() throws Exception {
        mockMvc.perform(get("/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("test.conflict"));
    }

    @Test
    void mapsANotFoundToNotFound() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("test.not_found"));
    }

    @Test
    void mapsAnUnauthenticatedErrorToUnauthorized() throws Exception {
        mockMvc.perform(get("/test/unauthenticated"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("test.unauthenticated"));
    }

    @Test
    void mapsAForbiddenErrorToForbidden() throws Exception {
        mockMvc.perform(get("/test/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("test.forbidden"));
    }

    @Test
    void hidesTheDetailsOfUnexpectedErrors() throws Exception {
        mockMvc.perform(get("/test/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("internal.error"))
                .andExpect(jsonPath("$.detail").value("Unexpected error"));
    }

    @Test
    void keepsTheStandardSpringStatusForWrongMethods() throws Exception {
        mockMvc.perform(post("/test/invalid-email"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Getter
    @RequiredArgsConstructor
    enum TestErrorCode implements ErrorCode {

        CONFLICT(ErrorCategory.CONFLICT, "test.conflict"),
        NOT_FOUND(ErrorCategory.NOT_FOUND, "test.not_found"),
        UNAUTHENTICATED(ErrorCategory.UNAUTHENTICATED, "test.unauthenticated"),
        FORBIDDEN(ErrorCategory.FORBIDDEN, "test.forbidden");

        private final ErrorCategory category;
        private final String code;
    }

    @RestController
    static class ThrowingController {

        @GetMapping("/test/invalid-email")
        void invalidEmail() {
            new Email("ana@");
        }

        @GetMapping("/test/conflict")
        void conflict() {
            throw new DomainException(TestErrorCode.CONFLICT);
        }

        @GetMapping("/test/not-found")
        void notFound() {
            throw new DomainException(TestErrorCode.NOT_FOUND);
        }

        @GetMapping("/test/unauthenticated")
        void unauthenticated() {
            throw new DomainException(TestErrorCode.UNAUTHENTICATED);
        }

        @GetMapping("/test/forbidden")
        void forbidden() {
            throw new DomainException(TestErrorCode.FORBIDDEN);
        }

        @GetMapping("/test/unexpected")
        void unexpected() {
            throw new IllegalStateException("secret internal detail");
        }
    }
}
