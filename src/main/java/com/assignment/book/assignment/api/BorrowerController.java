package com.assignment.book.assignment.api;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.assignment.book.assignment.api.dto.BorrowerResponse;
import com.assignment.book.assignment.api.dto.RegisterBorrowerRequest;
import com.assignment.book.assignment.service.LibraryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/borrowers")
public class BorrowerController {

	private final LibraryService libraryService;

	public BorrowerController(LibraryService libraryService) {
		this.libraryService = libraryService;
	}

	@PostMapping
	public ResponseEntity<BorrowerResponse> registerBorrower(@Valid @RequestBody RegisterBorrowerRequest request) {
		BorrowerResponse borrower = libraryService.registerBorrower(request);
		return ResponseEntity.created(URI.create("/api/borrowers/" + borrower.id())).body(borrower);
	}

	@GetMapping("/{borrowerId}")
	public BorrowerResponse getBorrower(@PathVariable Long borrowerId) {
		return libraryService.getBorrower(borrowerId);
	}
}
