package com.assignment.book.assignment.api;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
		"debug=false",
		"spring.datasource.url=jdbc:h2:mem:library-api-tests;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
@AutoConfigureMockMvc
@Sql(statements = {
		"delete from books",
		"delete from borrowers"
}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class LibraryApiTests {

	private static final String ADMIN_USERNAME = "admin";
	private static final String ADMIN_PASSWORD = "admin";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void registersBooksAndBorrowersThenBorrowsAndReturnsBook() throws Exception {
		long borrowerId = registerBorrower("Ada Lovelace", "ada@example.com");
		long bookId = registerBook("9780134685991", "Effective Java", "Joshua Bloch");

		mockMvc.perform(post("/api/borrowers/{borrowerId}/books/{bookId}/borrow", borrowerId, bookId)
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.available").value(false))
				.andExpect(jsonPath("$.borrowedByBorrowerId").value(borrowerId));

		mockMvc.perform(post("/api/borrowers/{borrowerId}/books/{bookId}/return", borrowerId, bookId)
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.available").value(true))
				.andExpect(jsonPath("$.borrowedByBorrowerId").doesNotExist());

		mockMvc.perform(get("/api/books")
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").value(bookId));
	}

	@Test
	void rejectsSameIsbnWithDifferentMetadata() throws Exception {
		registerBook("9780321127426", "Domain-Driven Design", "Eric Evans");

		mockMvc.perform(post("/api/books")
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "isbn": "9780321127426",
								  "title": "Different Title",
								  "author": "Eric Evans"
								}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Books with the same ISBN must have the same title and author"));
	}

	@Test
	void preventsTwoBorrowersFromBorrowingSameBook() throws Exception {
		long firstBorrowerId = registerBorrower("Grace Hopper", "grace@example.com");
		long secondBorrowerId = registerBorrower("Katherine Johnson", "katherine@example.com");
		long bookId = registerBook("9780132350884", "Clean Code", "Robert C. Martin");

		mockMvc.perform(post("/api/borrowers/{borrowerId}/books/{bookId}/borrow", firstBorrowerId, bookId)
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD)))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/borrowers/{borrowerId}/books/{bookId}/borrow", secondBorrowerId, bookId)
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Book is already borrowed"));
	}

	@Test
	void validatesBorrowerRequest() throws Exception {
		mockMvc.perform(post("/api/borrowers")
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "",
								  "email": "not-an-email"
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.validationErrors.name").exists())
				.andExpect(jsonPath("$.validationErrors.email").exists());
	}

	@Test
	void rejectsUnauthenticatedApiRequests() throws Exception {
		mockMvc.perform(get("/api/books"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void exposesOpenAPIDocumentation() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.openapi").exists())
				.andExpect(jsonPath("$.info.title").value("Book Library System API"))
				.andExpect(jsonPath("$.paths['/api/books'].get").exists())
				.andExpect(jsonPath("$.paths['/api/books'].post").exists());
	}

	private long registerBorrower(String name, String email) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/borrowers")
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "%s",
								  "email": "%s"
								}
								""".formatted(name, email)))
				.andExpect(status().isCreated())
				.andExpect(header().exists("Location"))
				.andReturn();
		return readId(result);
	}

	private long registerBook(String isbn, String title, String author) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/books")
						.with(httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "isbn": "%s",
								  "title": "%s",
								  "author": "%s"
								}
								""".formatted(isbn, title, author)))
				.andExpect(status().isCreated())
				.andExpect(header().exists("Location"))
				.andReturn();
		return readId(result);
	}

	private long readId(MvcResult result) throws Exception {
		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
		return response.get("id").asLong();
	}
}
