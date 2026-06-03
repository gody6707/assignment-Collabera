package com.assignment.book.assignment.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.assignment.book.assignment.api.dto.RegisterBookRequest;
import com.assignment.book.assignment.api.dto.RegisterBorrowerRequest;
import com.assignment.book.assignment.service.LibraryService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
		"debug=false",
		"spring.datasource.url=jdbc:h2:mem:library-api-spy-tests;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
@AutoConfigureMockMvc
@Sql(statements = {
		"delete from books",
		"delete from borrowers"
}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class LibraryApiSpyIntegrationTests {

	private static final String ADMIN_USERNAME = "admin";
	private static final String ADMIN_PASSWORD = "admin";
	private static final String TEST_CLASS_NAME = "com.assignment.book.assignment.api.LibraryApiSpyIntegrationTests";
	private static final String TEST_METHOD_NAME = "fullLibraryApiFlowDelegatesToServiceAndExportsJsonResult";
	private static final Path API_JSON_REPORT_PATH = Path.of("target", "test-results", "library-api-spy-integration-test.json");
	private static final Path SUREFIRE_JSON_REPORT_PATH = Path.of("target", "surefire-reports",
			"TEST-com.assignment.book.assignment.api.LibraryApiSpyIntegrationTests.json");

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockitoSpyBean
	private LibraryService libraryService;

	@Test
	void fullLibraryApiFlowDelegatesToServiceAndExportsJsonResult() throws Exception {
		long startedAt = System.nanoTime();
		List<Map<String, Object>> steps = new ArrayList<>();

		MvcResult registerBorrowerResult = mockMvc.perform(post("/api/borrowers")
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Spy Borrower",
								  "email": "spy.borrower@example.com"
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value("Spy Borrower"))
				.andExpect(jsonPath("$.email").value("spy.borrower@example.com"))
				.andReturn();
		long borrowerId = readId(registerBorrowerResult);
		recordStep(steps, "register borrower", "POST", "/api/borrowers", registerBorrowerResult);

		MvcResult getBorrowerResult = mockMvc.perform(get("/api/borrowers/{borrowerId}", borrowerId)
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(borrowerId))
				.andExpect(jsonPath("$.email").value("spy.borrower@example.com"))
				.andReturn();
		recordStep(steps, "get borrower", "GET", "/api/borrowers/%d".formatted(borrowerId), getBorrowerResult);

		MvcResult registerBookResult = mockMvc.perform(post("/api/books")
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "isbn": "9780134494166",
								  "title": "Clean Architecture",
								  "author": "Robert C. Martin"
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.isbn").value("9780134494166"))
				.andExpect(jsonPath("$.available").value(true))
				.andReturn();
		long bookId = readId(registerBookResult);
		recordStep(steps, "register book", "POST", "/api/books", registerBookResult);

		MvcResult getBookResult = mockMvc.perform(get("/api/books/{bookId}", bookId)
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(bookId))
				.andExpect(jsonPath("$.available").value(true))
				.andReturn();
		recordStep(steps, "get book", "GET", "/api/books/%d".formatted(bookId), getBookResult);

		MvcResult listBooksResult = mockMvc.perform(get("/api/books")
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(bookId))
				.andReturn();
		recordStep(steps, "list books", "GET", "/api/books", listBooksResult);

		MvcResult borrowResult = mockMvc.perform(post("/api/borrowers/{borrowerId}/books/{bookId}/borrow", borrowerId, bookId)
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(bookId))
				.andExpect(jsonPath("$.available").value(false))
				.andExpect(jsonPath("$.borrowedByBorrowerId").value(borrowerId))
				.andReturn();
		recordStep(steps, "borrow book", "POST", "/api/borrowers/%d/books/%d/borrow".formatted(borrowerId, bookId),
				borrowResult);

		MvcResult returnResult = mockMvc.perform(post("/api/borrowers/{borrowerId}/books/{bookId}/return", borrowerId, bookId)
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(bookId))
				.andExpect(jsonPath("$.available").value(true))
				.andExpect(jsonPath("$.borrowedByBorrowerId").doesNotExist())
				.andReturn();
		recordStep(steps, "return book", "POST", "/api/borrowers/%d/books/%d/return".formatted(borrowerId, bookId),
				returnResult);

		verify(libraryService).registerBorrower(any(RegisterBorrowerRequest.class));
		verify(libraryService).getBorrower(eq(borrowerId));
		verify(libraryService).registerBook(any(RegisterBookRequest.class));
		verify(libraryService).getBook(eq(bookId));
		verify(libraryService).listBooks();
		verify(libraryService).borrowBook(eq(borrowerId), eq(bookId));
		verify(libraryService).returnBook(eq(borrowerId), eq(bookId));

		writeJsonReports(borrowerId, bookId, steps, elapsedSecondsSince(startedAt));
	}

	private long readId(MvcResult result) throws Exception {
		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
		return response.get("id").asLong();
	}

	private void writeJsonReports(long borrowerId, long bookId, List<Map<String, Object>> steps, double elapsedSeconds)
			throws Exception {
		Map<String, Object> report = new LinkedHashMap<>();
		Map<String, Object> entities = new LinkedHashMap<>();
		entities.put("borrowerId", borrowerId);
		entities.put("bookId", bookId);

		report.put("test", "LibraryApiSpyIntegrationTests." + TEST_METHOD_NAME);
		report.put("status", "passed");
		report.put("entities", entities);
		report.put("steps", steps);
		report.put("spyVerifications", List.of(
				"LibraryService.registerBorrower(RegisterBorrowerRequest)",
				"LibraryService.getBorrower(%d)".formatted(borrowerId),
				"LibraryService.registerBook(RegisterBookRequest)",
				"LibraryService.getBook(%d)".formatted(bookId),
				"LibraryService.listBooks()",
				"LibraryService.borrowBook(%d, %d)".formatted(borrowerId, bookId),
				"LibraryService.returnBook(%d, %d)".formatted(borrowerId, bookId)));

		writePrettyJson(API_JSON_REPORT_PATH, report);
		writePrettyJson(SUREFIRE_JSON_REPORT_PATH, surefireJsonReport(elapsedSeconds, report));
	}

	private void recordStep(List<Map<String, Object>> steps, String name, String method, String path, MvcResult result)
			throws Exception {
		Map<String, Object> request = new LinkedHashMap<>();
		request.put("method", method);
		request.put("path", path);

		Map<String, Object> response = new LinkedHashMap<>();
		response.put("httpStatus", result.getResponse().getStatus());
		response.put("body", readBody(result));

		Map<String, Object> step = new LinkedHashMap<>();
		step.put("name", name);
		step.put("request", request);
		step.put("response", response);
		steps.add(step);
	}

	private JsonNode readBody(MvcResult result) throws Exception {
		return objectMapper.readTree(result.getResponse().getContentAsString());
	}

	private Map<String, Object> surefireJsonReport(double elapsedSeconds, Map<String, Object> apiReport) {
		Map<String, Object> testCase = new LinkedHashMap<>();
		testCase.put("name", TEST_METHOD_NAME);
		testCase.put("className", TEST_CLASS_NAME);
		testCase.put("timeSeconds", elapsedSeconds);
		testCase.put("status", "passed");
		testCase.put("output", apiReport);

		Map<String, Object> testSuite = new LinkedHashMap<>();
		testSuite.put("name", TEST_CLASS_NAME);
		testSuite.put("tests", 1);
		testSuite.put("failures", 0);
		testSuite.put("errors", 0);
		testSuite.put("skipped", 0);
		testSuite.put("timeSeconds", elapsedSeconds);
		testSuite.put("testCases", List.of(testCase));

		Map<String, Object> report = new LinkedHashMap<>();
		report.put("testSuite", testSuite);
		return report;
	}

	private void writePrettyJson(Path path, Object report) throws Exception {
		Files.createDirectories(path.getParent());
		objectMapper.writerWithDefaultPrettyPrinter().writeValue(path, report);
	}

	private double elapsedSecondsSince(long startedAt) {
		return (System.nanoTime() - startedAt) / 1_000_000_000.0;
	}
}
