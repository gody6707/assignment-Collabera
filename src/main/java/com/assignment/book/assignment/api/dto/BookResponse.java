package com.assignment.book.assignment.api.dto;

import com.assignment.book.assignment.domain.Book;

public record BookResponse(
		Long id,
		String isbn,
		String title,
		String author,
		boolean available,
		Long borrowedByBorrowerId) {

	public static BookResponse from(Book book) {
		return new BookResponse(
				book.getId(),
				book.getIsbn(),
				book.getTitle(),
				book.getAuthor(),
				book.isAvailable(),
				book.getBorrowedByBorrowerId());
	}
}
