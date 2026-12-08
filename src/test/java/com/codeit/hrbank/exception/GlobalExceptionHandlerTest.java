package com.codeit.hrbank.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

class GlobalExceptionHandlerTest {

    private static final String INTERNAL_MESSAGE = "내부 구현 정보: db password=secret";
    private static final String SQL_MESSAGE = "could not execute statement; constraint [uk_employee_email]";
    private static final String BUSINESS_DETAILS = "employeeId: 7";

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .defaultResponseCharacterEncoding(StandardCharsets.UTF_8)
                .build();
    }

    @Test
    @DisplayName("BusinessException이 발생하면 ErrorCode의 상태 코드와 메시지로 응답한다")
    void businessException() throws Exception {
        // given
        ErrorCode errorCode = ErrorCode.DEPARTMENT_NOT_FOUND;

        // when
        ResultActions result = mockMvc.perform(get("/test/business"));

        // then
        expectError(result, errorCode)
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("details를 담아 생성한 BusinessException이 발생하면 응답 details에 그 문자열이 담긴다")
    void businessExceptionWithDetails() throws Exception {
        // given
        ErrorCode errorCode = ErrorCode.EMPLOYEE_NOT_FOUND;

        // when
        ResultActions result = mockMvc.perform(get("/test/business-with-details"));

        // then
        expectError(result, errorCode)
                .andExpect(jsonPath("$.details").value(BUSINESS_DETAILS));
    }

    @Test
    @DisplayName("@Valid 검증에 실패하면 400과 필드별 오류 메시지를 details로 응답한다")
    void validationFailure() throws Exception {
        // given
        String body = "{\"name\": \"\", \"age\": null}";

        // when
        ResultActions result = mockMvc.perform(post("/test/validation")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));

        // then
        expectError(result, ErrorCode.INVALID_INPUT_VALUE)
                .andExpect(jsonPath("$.details").value(containsString("name: 이름은 필수입니다.")))
                .andExpect(jsonPath("$.details").value(containsString("age: 나이는 필수입니다.")))
                .andExpect(jsonPath("$.details").value(containsString(", ")));
    }

    @Test
    @DisplayName("PathVariable 타입이 맞지 않으면 400과 파라미터 이름, 값을 details로 응답한다")
    void typeMismatch() throws Exception {
        // given
        String invalidId = "abc";

        // when
        ResultActions result = mockMvc.perform(get("/test/items/{id}", invalidId));

        // then
        expectError(result, ErrorCode.INVALID_TYPE_VALUE)
                .andExpect(jsonPath("$.details").value("id: abc"));
    }

    @Test
    @DisplayName("필수 RequestParam이 누락되면 400과 파라미터 이름을 details로 응답한다")
    void missingRequestParameter() throws Exception {
        // given
        String path = "/test/search";

        // when
        ResultActions result = mockMvc.perform(get(path));

        // then
        expectError(result, ErrorCode.MISSING_REQUEST_PARAMETER)
                .andExpect(jsonPath("$.details").value("q"));
    }

    @Test
    @DisplayName("요청 본문 JSON 형식이 잘못되면 400 INVALID_REQUEST_BODY로 응답한다")
    void malformedJson() throws Exception {
        // given
        String malformed = "{\"name\": ";

        // when
        ResultActions result = mockMvc.perform(post("/test/validation")
                .contentType(MediaType.APPLICATION_JSON)
                .content(malformed));

        // then
        expectError(result, ErrorCode.INVALID_REQUEST_BODY)
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("지원하지 않는 HTTP 메서드로 요청하면 405와 요청 메서드를 details로 응답한다")
    void methodNotAllowed() throws Exception {
        // given
        String getOnlyPath = "/test/business";

        // when
        ResultActions result = mockMvc.perform(delete(getOnlyPath));

        // then
        expectError(result, ErrorCode.METHOD_NOT_ALLOWED)
                .andExpect(jsonPath("$.details").value("DELETE"));
    }

    @Test
    @DisplayName("지원하지 않는 Content-Type으로 요청하면 415와 Content-Type을 details로 응답한다")
    void unsupportedMediaType() throws Exception {
        // given
        String body = "plain text";

        // when
        ResultActions result = mockMvc.perform(post("/test/validation")
                .contentType(MediaType.TEXT_PLAIN)
                .content(body));

        // then
        expectError(result, ErrorCode.UNSUPPORTED_MEDIA_TYPE)
                .andExpect(jsonPath("$.details").value("text/plain"));
    }

    @Test
    @DisplayName("DataIntegrityViolationException이 발생하면 400으로 응답하고 원본 메시지는 노출하지 않는다")
    void dataIntegrityViolation() throws Exception {
        // given
        String path = "/test/data-integrity";

        // when
        ResultActions result = mockMvc.perform(get(path));

        // then
        expectError(result, ErrorCode.DATA_INTEGRITY_VIOLATION)
                .andExpect(jsonPath("$.details").doesNotExist())
                .andExpect(content().string(not(containsString(SQL_MESSAGE))));
    }

    @Test
    @DisplayName("MaxUploadSizeExceededException이 발생하면 400 FILE_SIZE_EXCEEDED로 응답한다")
    void maxUploadSizeExceeded() throws Exception {
        // given
        String path = "/test/upload-too-large";

        // when
        ResultActions result = mockMvc.perform(get(path));

        // then
        expectError(result, ErrorCode.FILE_SIZE_EXCEEDED)
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("예상하지 못한 예외가 발생하면 500으로 응답하고 내부 메시지는 노출하지 않는다")
    void unexpectedException() throws Exception {
        // given
        String path = "/test/unexpected";

        // when
        ResultActions result = mockMvc.perform(get(path));

        // then
        expectError(result, ErrorCode.INTERNAL_SERVER_ERROR)
                .andExpect(jsonPath("$.details").doesNotExist())
                .andExpect(content().string(not(containsString(INTERNAL_MESSAGE))));
    }

    @Test
    @DisplayName("메서드 파라미터 검증에 실패하면 400 INVALID_INPUT_VALUE와 파라미터별 오류 메시지를 details로 응답한다")
    void methodArgumentValidationFailure() throws Exception {
        // given
        String invalidPage = "0";

        // when
        ResultActions result = mockMvc.perform(get("/test/page").param("page", invalidPage));

        // then
        expectError(result, ErrorCode.INVALID_INPUT_VALUE)
                .andExpect(jsonPath("$.details").value(containsString("page: ")))
                .andExpect(r -> assertThat(r.getResolvedException())
                        .isInstanceOf(HandlerMethodValidationException.class));
    }

    @Test
    @DisplayName("반환값 검증에 실패하면 서버 오류로 보고 500 INTERNAL_SERVER_ERROR로 응답한다")
    void returnValueValidationFailure() throws Exception {
        // given
        String path = "/test/invalid-return";

        // when
        ResultActions result = mockMvc.perform(get(path));

        // then
        expectError(result, ErrorCode.INTERNAL_SERVER_ERROR)
                .andExpect(jsonPath("$.details").doesNotExist())
                .andExpect(r -> assertThat(r.getResolvedException())
                        .isInstanceOf(HandlerMethodValidationException.class));
    }

    @Test
    @DisplayName("Swagger 명세에 맞춰 중복, 소속 직원 존재, 무결성 위반, 파일 용량 초과는 400으로 정의한다")
    void errorCodeStatusMatchesSwagger() {
        // given
        List<ErrorCode> badRequestCodes = List.of(
                ErrorCode.DUPLICATE_DEPARTMENT_NAME,
                ErrorCode.DEPARTMENT_HAS_EMPLOYEES,
                ErrorCode.DUPLICATE_EMAIL,
                ErrorCode.DATA_INTEGRITY_VIOLATION,
                ErrorCode.FILE_SIZE_EXCEEDED,
                ErrorCode.INVALID_DATE_RANGE,
                ErrorCode.INVALID_TIME_UNIT,
                ErrorCode.INVALID_GROUP_BY,
                ErrorCode.INVALID_BACKUP_STATUS);

        // when & then
        assertThat(badRequestCodes)
                .allSatisfy(code -> assertThat(code.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThat(ErrorCode.BACKUP_ALREADY_IN_PROGRESS.getStatus()).isEqualTo(HttpStatus.CONFLICT);
    }

    private ResultActions expectError(ResultActions result, ErrorCode errorCode) throws Exception {
        return result
                .andExpect(status().is(errorCode.getStatus().value()))
                .andExpect(jsonPath("$.status").value(errorCode.getStatus().value()))
                .andExpect(jsonPath("$.message").value(errorCode.getMessage()))
                .andExpect(jsonPath("$.timestamp").isString());
    }

    @RestController
    static class TestController {

        @GetMapping("/test/business")
        String business() {
            throw new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND);
        }

        @GetMapping("/test/business-with-details")
        String businessWithDetails() {
            throw new BusinessException(ErrorCode.EMPLOYEE_NOT_FOUND, BUSINESS_DETAILS);
        }

        @PostMapping(value = "/test/validation", consumes = MediaType.APPLICATION_JSON_VALUE)
        String validation(@Valid @RequestBody TestRequest request) {
            return "ok";
        }

        @GetMapping("/test/items/{id}")
        String item(@PathVariable Long id) {
            return "ok";
        }

        @GetMapping("/test/search")
        String search(@RequestParam String q) {
            return q;
        }

        @GetMapping("/test/data-integrity")
        String dataIntegrity() {
            throw new DataIntegrityViolationException(SQL_MESSAGE);
        }

        @GetMapping("/test/upload-too-large")
        String uploadTooLarge() {
            throw new MaxUploadSizeExceededException(10L * 1024 * 1024);
        }

        @GetMapping("/test/page")
        String page(@RequestParam @Min(1) int page) {
            return "ok";
        }

        @NotBlank
        @GetMapping("/test/invalid-return")
        String invalidReturn() {
            return "";
        }

        @GetMapping("/test/unexpected")
        String unexpected() {
            throw new IllegalStateException(INTERNAL_MESSAGE);
        }
    }

    record TestRequest(
            @NotBlank(message = "이름은 필수입니다.")
            String name,

            @NotNull(message = "나이는 필수입니다.")
            Integer age
    ) {
    }
}
