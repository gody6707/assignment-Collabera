package com.assignment.book.assignment.api.dto;

import com.assignment.book.assignment.domain.Borrower;

public record BorrowerResponse(Long id, String name, String email) {

	public static BorrowerResponse from(Borrower borrower) {
		return new BorrowerResponse(borrower.getId(), borrower.getName(), borrower.getEmail());
	}
}
