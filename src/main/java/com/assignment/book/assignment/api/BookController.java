package com.assignment.book.assignment.api;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.assignment.book.assignment.api.dto.BookResponse;
import com.assignment.book.assignment.api.dto.RegisterBookRequest;
import com.assignment.book.assignment.service.LibraryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class BookController {

	private final LibraryService libraryService;

	public BookController(LibraryService libraryService) {
		this.libraryService = libraryService;
	}

	@PostMapping("/books")
	public ResponseEntity<BookResponse> registerBook(@Valid @RequestBody RegisterBookRequest request) {
		BookResponse book = libraryService.registerBook(request);
		return ResponseEntity.created(URI.create("/api/books/" + book.id())).body(book);
	}

	@GetMapping("/books")
	public List<BookResponse> listBooks() {
		return libraryService.listBooks();
	}

	@GetMapping("/books/{bookId}")
	public BookResponse getBook(@PathVariable Long bookId) {
		return libraryService.getBook(bookId);
	}

	@PostMapping("/borrowers/{borrowerId}/books/{bookId}/borrow")
	public BookResponse borrowBook(@PathVariable Long borrowerId, @PathVariable Long bookId) {
		return libraryService.borrowBook(borrowerId, bookId);
	}

	@PostMapping("/borrowers/{borrowerId}/books/{bookId}/return")
	public BookResponse returnBook(@PathVariable Long borrowerId, @PathVariable Long bookId) {
		return libraryService.returnBook(borrowerId, bookId);
	}
}
