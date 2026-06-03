package com.assignment.book.assignment.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.assignment.book.assignment.api.dto.BookResponse;
import com.assignment.book.assignment.api.dto.BorrowerResponse;
import com.assignment.book.assignment.api.dto.RegisterBookRequest;
import com.assignment.book.assignment.api.dto.RegisterBorrowerRequest;
import com.assignment.book.assignment.domain.Book;
import com.assignment.book.assignment.domain.Borrower;
import com.assignment.book.assignment.repository.BookRepository;
import com.assignment.book.assignment.repository.BorrowerRepository;
import com.assignment.book.assignment.support.ConflictException;
import com.assignment.book.assignment.support.ResourceNotFoundException;

@Service
public class LibraryService {

	private final BookRepository bookRepository;
	private final BorrowerRepository borrowerRepository;

	public LibraryService(BookRepository bookRepository, BorrowerRepository borrowerRepository) {
		this.bookRepository = bookRepository;
		this.borrowerRepository = borrowerRepository;
	}

	@Transactional
	public BorrowerResponse registerBorrower(RegisterBorrowerRequest request) {
		String email = normalize(request.email());
		if (borrowerRepository.existsByEmail(email)) {
			throw new ConflictException("Borrower email is already registered");
		}
		Borrower borrower = borrowerRepository.save(Borrower.builder()
				.name(normalize(request.name()))
				.email(email)
				.build());
		return BorrowerResponse.from(borrower);
	}

	@Transactional
	public BookResponse registerBook(RegisterBookRequest request) {
		String isbn = normalize(request.isbn());
		String title = normalize(request.title());
		String author = normalize(request.author());

		bookRepository.findFirstByIsbn(isbn)
				.filter(existingBook -> !existingBook.hasSameBibliographicData(title, author))
				.ifPresent(existingBook -> {
					throw new ConflictException("Books with the same ISBN must have the same title and author");
				});

		Book book = bookRepository.save(Book.builder()
				.isbn(isbn)
				.title(title)
				.author(author)
				.build());
		return BookResponse.from(book);
	}

	@Transactional(readOnly = true)
	public List<BookResponse> listBooks() {
		return bookRepository.findAll()
				.stream()
				.map(BookResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public BorrowerResponse getBorrower(Long borrowerId) {
		return borrowerRepository.findById(borrowerId)
				.map(BorrowerResponse::from)
				.orElseThrow(() -> new ResourceNotFoundException("Borrower not found: " + borrowerId));
	}

	@Transactional(readOnly = true)
	public BookResponse getBook(Long bookId) {
		return bookRepository.findById(bookId)
				.map(BookResponse::from)
				.orElseThrow(() -> new ResourceNotFoundException("Book not found: " + bookId));
	}

	@Transactional
	public BookResponse borrowBook(Long borrowerId, Long bookId) {
		ensureBorrowerExists(borrowerId);
		Book book = findBookForUpdate(bookId);
		if (!book.isAvailable()) {
			throw new ConflictException("Book is already borrowed");
		}
		book.borrowBy(borrowerId);
		return BookResponse.from(book);
	}

	@Transactional
	public BookResponse returnBook(Long borrowerId, Long bookId) {
		ensureBorrowerExists(borrowerId);
		Book book = findBookForUpdate(bookId);
		if (book.isAvailable()) {
			throw new ConflictException("Book is not currently borrowed");
		}
		if (!borrowerId.equals(book.getBorrowedByBorrowerId())) {
			throw new ConflictException("Book is borrowed by a different borrower");
		}
		book.returnToLibrary();
		return BookResponse.from(book);
	}

	private void ensureBorrowerExists(Long borrowerId) {
		if (!borrowerRepository.existsById(borrowerId)) {
			throw new ResourceNotFoundException("Borrower not found: " + borrowerId);
		}
	}

	private Book findBookForUpdate(Long bookId) {
		return bookRepository.findByIdForUpdate(bookId)
				.orElseThrow(() -> new ResourceNotFoundException("Book not found: " + bookId));
	}

	private String normalize(String value) {
		return value.trim();
	}
}
