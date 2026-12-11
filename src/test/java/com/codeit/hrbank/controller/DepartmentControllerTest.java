package com.codeit.hrbank.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import com.codeit.hrbank.dto.request.DepartmentCreateRequest;
import com.codeit.hrbank.dto.request.DepartmentUpdateRequest;
import com.codeit.hrbank.dto.response.CursorPageResponse;
import com.codeit.hrbank.dto.response.DepartmentDto;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;
import com.codeit.hrbank.exception.GlobalExceptionHandler;
import com.codeit.hrbank.service.DepartmentService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class DepartmentControllerTest {

    private static final String URL = "/api/departments";

    private DepartmentService departmentService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        departmentService = mock(DepartmentService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new DepartmentController(departmentService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .defaultResponseCharacterEncoding(StandardCharsets.UTF_8)
                .build();
    }

    @Test
    @DisplayName("올바른 요청이면 200과 생성된 부서 정보를 응답하고 요청 값을 서비스에 전달한다")
    void create() throws Exception {
        // given
        String body = json("개발팀", "백엔드 개발을 담당한다", "2020-03-01");
        DepartmentCreateRequest expectedReq = new DepartmentCreateRequest(
                "개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1));
        given(departmentService.create(expectedReq)).willReturn(new DepartmentDto(
                1L, "개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1), 0L));

        // when
        ResultActions result = perform(body);

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("개발팀"))
                .andExpect(jsonPath("$.description").value("백엔드 개발을 담당한다"))
                .andExpect(jsonPath("$.establishedDate").value("2020-03-01"))
                .andExpect(jsonPath("$.employeeCount").value(0));
        verify(departmentService).create(expectedReq);
    }

    @Test
    @DisplayName("이름이 공백이면 400 INVALID_INPUT_VALUE로 응답하고 서비스를 호출하지 않는다")
    void createWithBlankName() throws Exception {
        // given
        String body = json(" ", "설명", "2020-03-01");

        // when
        ResultActions result = perform(body);

        // then
        expectError(result, ErrorCode.INVALID_INPUT_VALUE)
                .andExpect(jsonPath("$.details").value(startsWith("name: ")));
        verify(departmentService, never()).create(any());
    }

    @Test
    @DisplayName("이름이 101자이면 400 INVALID_INPUT_VALUE로 응답하고 서비스를 호출하지 않는다")
    void createWithTooLongName() throws Exception {
        // given
        String body = json("가".repeat(101), "설명", "2020-03-01");

        // when
        ResultActions result = perform(body);

        // then
        expectError(result, ErrorCode.INVALID_INPUT_VALUE)
                .andExpect(jsonPath("$.details").value(startsWith("name: ")));
        verify(departmentService, never()).create(any());
    }

    @Test
    @DisplayName("설명이 501자이면 400 INVALID_INPUT_VALUE로 응답하고 서비스를 호출하지 않는다")
    void createWithTooLongDescription() throws Exception {
        // given
        String body = json("개발팀", "가".repeat(501), "2020-03-01");

        // when
        ResultActions result = perform(body);

        // then
        expectError(result, ErrorCode.INVALID_INPUT_VALUE)
                .andExpect(jsonPath("$.details").value(startsWith("description: ")));
        verify(departmentService, never()).create(any());
    }

    @Test
    @DisplayName("설립일이 없으면 400 INVALID_INPUT_VALUE로 응답하고 서비스를 호출하지 않는다")
    void createWithoutEstablishedDate() throws Exception {
        // given
        String body = "{\"name\": \"개발팀\", \"description\": \"설명\"}";

        // when
        ResultActions result = perform(body);

        // then
        expectError(result, ErrorCode.INVALID_INPUT_VALUE)
                .andExpect(jsonPath("$.details").value(startsWith("establishedDate: ")));
        verify(departmentService, never()).create(any());
    }

    @Test
    @DisplayName("이름 100자, 설명 500자는 검증을 통과해 서비스가 호출된다")
    void createWithMaxLength() throws Exception {
        // given
        String name = "가".repeat(100);
        String description = "나".repeat(500);
        DepartmentCreateRequest expectedReq = new DepartmentCreateRequest(
                name, description, LocalDate.of(2020, 3, 1));
        given(departmentService.create(expectedReq)).willReturn(new DepartmentDto(
                1L, name, description, LocalDate.of(2020, 3, 1), 0L));

        // when
        ResultActions result = perform(json(name, description, "2020-03-01"));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.description").value(description));
        verify(departmentService).create(expectedReq);
    }

    @Test
    @DisplayName("서비스에서 부서 이름 중복 예외가 발생하면 DUPLICATE_DEPARTMENT_NAME의 상태 코드와 메시지로 응답한다")
    void createWithDuplicateName() throws Exception {
        // given
        given(departmentService.create(any()))
                .willThrow(new BusinessException(ErrorCode.DUPLICATE_DEPARTMENT_NAME));

        // when
        ResultActions result = perform(json("개발팀", "설명", "2020-03-01"));

        // then
        expectError(result, ErrorCode.DUPLICATE_DEPARTMENT_NAME)
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("JSON 형식이 잘못되면 400 INVALID_REQUEST_BODY로 응답하고 서비스를 호출하지 않는다")
    void createWithMalformedJson() throws Exception {
        // given
        String body = "{\"name\": \"개발팀\", ";

        // when
        ResultActions result = perform(body);

        // then
        expectError(result, ErrorCode.INVALID_REQUEST_BODY)
                .andExpect(jsonPath("$.details").doesNotExist());
        verify(departmentService, never()).create(any());
    }

    @Test
    @DisplayName("설립일이 날짜 형식이 아니면 400 INVALID_REQUEST_BODY로 응답하고 서비스를 호출하지 않는다")
    void createWithInvalidDate() throws Exception {
        // given
        String body = json("개발팀", "설명", "2020-13-45");

        // when
        ResultActions result = perform(body);

        // then
        expectError(result, ErrorCode.INVALID_REQUEST_BODY)
                .andExpect(jsonPath("$.details").doesNotExist());
        verify(departmentService, never()).create(any());
    }

    @Test
    @DisplayName("부서를 삭제하면 204와 빈 본문으로 응답하고 서비스에 id를 전달한다")
    void deleteDepartment() throws Exception {
        // when
        ResultActions result = mockMvc.perform(delete(URL + "/1"));

        // then
        result.andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(departmentService).delete(1L);
    }

    @Test
    @DisplayName("서비스에서 부서 없음 예외가 발생하면 DEPARTMENT_NOT_FOUND의 상태 코드와 메시지로 응답한다")
    void deleteWithNotFound() throws Exception {
        // given
        willThrow(new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND))
                .given(departmentService).delete(1L);

        // when
        ResultActions result = mockMvc.perform(delete(URL + "/1"));

        // then
        expectError(result, ErrorCode.DEPARTMENT_NOT_FOUND)
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("서비스에서 소속 직원 존재 예외가 발생하면 DEPARTMENT_HAS_EMPLOYEES의 상태 코드와 메시지로 응답한다")
    void deleteWithEmployees() throws Exception {
        // given
        willThrow(new BusinessException(ErrorCode.DEPARTMENT_HAS_EMPLOYEES))
                .given(departmentService).delete(1L);

        // when
        ResultActions result = mockMvc.perform(delete(URL + "/1"));

        // then
        expectError(result, ErrorCode.DEPARTMENT_HAS_EMPLOYEES)
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("id가 숫자가 아니면 400 INVALID_TYPE_VALUE로 응답하고 서비스를 호출하지 않는다")
    void deleteWithInvalidId() throws Exception {
        // when
        ResultActions result = mockMvc.perform(delete(URL + "/abc"));

        // then
        expectError(result, ErrorCode.INVALID_TYPE_VALUE)
                .andExpect(jsonPath("$.details").value("id: abc"));
        verify(departmentService, never()).delete(anyLong());
    }

    @Test
    @DisplayName("부서를 조회하면 200과 부서 정보, 직원 수로 응답하고 서비스에 id를 전달한다")
    void getDepartment() throws Exception {
        // given
        given(departmentService.find(1L)).willReturn(new DepartmentDto(
                1L, "개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1), 3L));

        // when
        ResultActions result = mockMvc.perform(get(URL + "/1"));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("개발팀"))
                .andExpect(jsonPath("$.description").value("백엔드 개발을 담당한다"))
                .andExpect(jsonPath("$.establishedDate").value("2020-03-01"))
                .andExpect(jsonPath("$.employeeCount").value(3));
        verify(departmentService).find(1L);
    }

    @Test
    @DisplayName("조회 중 서비스에서 부서 없음 예외가 발생하면 DEPARTMENT_NOT_FOUND의 상태 코드와 메시지로 응답한다")
    void getDepartmentWithNotFound() throws Exception {
        // given
        given(departmentService.find(1L))
                .willThrow(new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND));

        // when
        ResultActions result = mockMvc.perform(get(URL + "/1"));

        // then
        expectError(result, ErrorCode.DEPARTMENT_NOT_FOUND)
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("조회 시 id가 숫자가 아니면 400 INVALID_TYPE_VALUE로 응답하고 서비스를 호출하지 않는다")
    void getDepartmentWithInvalidId() throws Exception {
        // when
        ResultActions result = mockMvc.perform(get(URL + "/abc"));

        // then
        expectError(result, ErrorCode.INVALID_TYPE_VALUE)
                .andExpect(jsonPath("$.details").value("id: abc"));
        verify(departmentService, never()).find(anyLong());
    }

    @Test
    @DisplayName("올바른 수정 요청이면 200과 수정된 부서 정보, 직원 수로 응답하고 id와 요청 값을 서비스에 전달한다")
    void updateDepartment() throws Exception {
        // given
        String body = json("기획팀", "서비스 기획을 담당한다", "2021-07-15");
        DepartmentUpdateRequest expectedReq = new DepartmentUpdateRequest(
                "기획팀", "서비스 기획을 담당한다", LocalDate.of(2021, 7, 15));
        given(departmentService.update(1L, expectedReq)).willReturn(new DepartmentDto(
                1L, "기획팀", "서비스 기획을 담당한다", LocalDate.of(2021, 7, 15), 3L));

        // when
        ResultActions result = performPatch("/1", body);

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("기획팀"))
                .andExpect(jsonPath("$.description").value("서비스 기획을 담당한다"))
                .andExpect(jsonPath("$.establishedDate").value("2021-07-15"))
                .andExpect(jsonPath("$.employeeCount").value(3));
        verify(departmentService).update(1L, expectedReq);
    }

    @Test
    @DisplayName("수정 시 이름이 공백이면 400 INVALID_INPUT_VALUE로 응답하고 서비스를 호출하지 않는다")
    void updateWithBlankName() throws Exception {
        // given
        String body = json(" ", "설명", "2020-03-01");

        // when
        ResultActions result = performPatch("/1", body);

        // then
        expectError(result, ErrorCode.INVALID_INPUT_VALUE)
                .andExpect(jsonPath("$.details").value(startsWith("name: ")));
        verify(departmentService, never()).update(anyLong(), any());
    }

    @Test
    @DisplayName("수정 시 이름이 101자이면 400 INVALID_INPUT_VALUE로 응답하고 서비스를 호출하지 않는다")
    void updateWithTooLongName() throws Exception {
        // given
        String body = json("가".repeat(101), "설명", "2020-03-01");

        // when
        ResultActions result = performPatch("/1", body);

        // then
        expectError(result, ErrorCode.INVALID_INPUT_VALUE)
                .andExpect(jsonPath("$.details").value(startsWith("name: ")));
        verify(departmentService, never()).update(anyLong(), any());
    }

    @Test
    @DisplayName("수정 시 설명이 501자이면 400 INVALID_INPUT_VALUE로 응답하고 서비스를 호출하지 않는다")
    void updateWithTooLongDescription() throws Exception {
        // given
        String body = json("기획팀", "가".repeat(501), "2020-03-01");

        // when
        ResultActions result = performPatch("/1", body);

        // then
        expectError(result, ErrorCode.INVALID_INPUT_VALUE)
                .andExpect(jsonPath("$.details").value(startsWith("description: ")));
        verify(departmentService, never()).update(anyLong(), any());
    }

    @Test
    @DisplayName("수정 시 설립일이 없으면 400 INVALID_INPUT_VALUE로 응답하고 서비스를 호출하지 않는다")
    void updateWithoutEstablishedDate() throws Exception {
        // given
        String body = "{\"name\": \"기획팀\", \"description\": \"설명\"}";

        // when
        ResultActions result = performPatch("/1", body);

        // then
        expectError(result, ErrorCode.INVALID_INPUT_VALUE)
                .andExpect(jsonPath("$.details").value(startsWith("establishedDate: ")));
        verify(departmentService, never()).update(anyLong(), any());
    }

    @Test
    @DisplayName("수정 중 서비스에서 부서 없음 예외가 발생하면 DEPARTMENT_NOT_FOUND의 상태 코드와 메시지로 응답한다")
    void updateWithNotFound() throws Exception {
        // given
        given(departmentService.update(anyLong(), any()))
                .willThrow(new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND));

        // when
        ResultActions result = performPatch("/1", json("기획팀", "설명", "2021-07-15"));

        // then
        expectError(result, ErrorCode.DEPARTMENT_NOT_FOUND)
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("수정 중 서비스에서 부서 이름 중복 예외가 발생하면 DUPLICATE_DEPARTMENT_NAME의 상태 코드와 메시지로 응답한다")
    void updateWithDuplicateName() throws Exception {
        // given
        given(departmentService.update(anyLong(), any()))
                .willThrow(new BusinessException(ErrorCode.DUPLICATE_DEPARTMENT_NAME));

        // when
        ResultActions result = performPatch("/1", json("기획팀", "설명", "2021-07-15"));

        // then
        expectError(result, ErrorCode.DUPLICATE_DEPARTMENT_NAME)
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("수정 시 id가 숫자가 아니면 400 INVALID_TYPE_VALUE로 응답하고 서비스를 호출하지 않는다")
    void updateWithInvalidId() throws Exception {
        // when
        ResultActions result = performPatch("/abc", json("기획팀", "설명", "2021-07-15"));

        // then
        expectError(result, ErrorCode.INVALID_TYPE_VALUE)
                .andExpect(jsonPath("$.details").value("id: abc"));
        verify(departmentService, never()).update(anyLong(), any());
    }

    @Test
    @DisplayName("수정 시 JSON 형식이 잘못되면 400 INVALID_REQUEST_BODY로 응답하고 서비스를 호출하지 않는다")
    void updateWithMalformedJson() throws Exception {
        // given
        String body = "{\"name\": \"기획팀\", ";

        // when
        ResultActions result = performPatch("/1", body);

        // then
        expectError(result, ErrorCode.INVALID_REQUEST_BODY)
                .andExpect(jsonPath("$.details").doesNotExist());
        verify(departmentService, never()).update(anyLong(), any());
    }

    @Test
    @DisplayName("목록 조회 시 파라미터가 없으면 기본값으로 서비스를 호출하고 200과 커서 페이지 응답을 준다")
    void searchWithDefaults() throws Exception {
        // given
        CursorPageResponse<DepartmentDto> page = new CursorPageResponse<>(
                List.of(new DepartmentDto(1L, "개발팀", "백엔드 개발을 담당한다", LocalDate.of(2020, 3, 1), 3L)),
                "2020-03-01", 1L, 1, 5L, true);
        given(departmentService.search(null, null, null, 10, "establishedDate", "asc"))
                .willReturn(page);

        // when
        ResultActions result = mockMvc.perform(get(URL));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].name").value("개발팀"))
                .andExpect(jsonPath("$.content[0].description").value("백엔드 개발을 담당한다"))
                .andExpect(jsonPath("$.content[0].establishedDate").value("2020-03-01"))
                .andExpect(jsonPath("$.content[0].employeeCount").value(3))
                .andExpect(jsonPath("$.nextCursor").value("2020-03-01"))
                .andExpect(jsonPath("$.nextIdAfter").value(1))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.hasNext").value(true));
        verify(departmentService).search(null, null, null, 10, "establishedDate", "asc");
    }

    @Test
    @DisplayName("목록 조회 시 전달한 파라미터를 그대로 서비스에 넘긴다")
    void searchWithAllParams() throws Exception {
        // given
        given(departmentService.search("개발", 3L, "기획팀", 20, "name", "desc"))
                .willReturn(new CursorPageResponse<>(List.of(), null, null, 0, 0L, false));

        // when
        ResultActions result = mockMvc.perform(get(URL)
                .param("nameOrDescription", "개발")
                .param("idAfter", "3")
                .param("cursor", "기획팀")
                .param("size", "20")
                .param("sortField", "name")
                .param("sortDirection", "desc"));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.nextCursor").doesNotExist())
                .andExpect(jsonPath("$.nextIdAfter").doesNotExist())
                .andExpect(jsonPath("$.size").value(0))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.hasNext").value(false));
        verify(departmentService).search("개발", 3L, "기획팀", 20, "name", "desc");
    }

    @Test
    @DisplayName("목록 조회 시 size가 0이면 400 INVALID_INPUT_VALUE로 응답하고 서비스를 호출하지 않는다")
    void searchWithSizeZero() throws Exception {
        // when
        ResultActions result = mockMvc.perform(get(URL).param("size", "0"));

        // then
        expectError(result, ErrorCode.INVALID_INPUT_VALUE)
                .andExpect(jsonPath("$.details").value(startsWith("size: ")));
        verify(departmentService, never()).search(any(), any(), any(), anyInt(), any(), any());
    }

    @Test
    @DisplayName("목록 조회 시 size가 101이면 400 INVALID_INPUT_VALUE로 응답하고 서비스를 호출하지 않는다")
    void searchWithSizeOverMax() throws Exception {
        // when
        ResultActions result = mockMvc.perform(get(URL).param("size", "101"));

        // then
        expectError(result, ErrorCode.INVALID_INPUT_VALUE)
                .andExpect(jsonPath("$.details").value(startsWith("size: ")));
        verify(departmentService, never()).search(any(), any(), any(), anyInt(), any(), any());
    }

    @Test
    @DisplayName("목록 조회 시 idAfter가 숫자가 아니면 400 INVALID_TYPE_VALUE로 응답하고 서비스를 호출하지 않는다")
    void searchWithInvalidIdAfter() throws Exception {
        // when
        ResultActions result = mockMvc.perform(get(URL).param("idAfter", "abc"));

        // then
        expectError(result, ErrorCode.INVALID_TYPE_VALUE)
                .andExpect(jsonPath("$.details").value("idAfter: abc"));
        verify(departmentService, never()).search(any(), any(), any(), anyInt(), any(), any());
    }

    private ResultActions perform(String body) throws Exception {
        return mockMvc.perform(post(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions performPatch(String path, String body) throws Exception {
        return mockMvc.perform(patch(URL + path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions expectError(ResultActions result, ErrorCode errorCode) throws Exception {
        return result
                .andExpect(status().is(errorCode.getStatus().value()))
                .andExpect(jsonPath("$.status").value(errorCode.getStatus().value()))
                .andExpect(jsonPath("$.message").value(errorCode.getMessage()))
                .andExpect(jsonPath("$.timestamp").isString());
    }

    private String json(String name, String description, String establishedDate) {
        return "{\"name\": \"" + name + "\", \"description\": \"" + description
                + "\", \"establishedDate\": \"" + establishedDate + "\"}";
    }
}
