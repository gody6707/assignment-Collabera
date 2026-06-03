package com.assignment.book.assignment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "books")
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Book {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 32)
	private String isbn;

	@Column(nullable = false, length = 255)
	private String title;

	@Column(nullable = false, length = 255)
	private String author;

	@Column(name = "borrowed_by_borrower_id")
	private Long borrowedByBorrowerId;

	@Version
	private Long version;

	public boolean isAvailable() {
		return borrowedByBorrowerId == null;
	}

	public boolean hasSameBibliographicData(String otherTitle, String otherAuthor) {
		return title.equals(otherTitle) && author.equals(otherAuthor);
	}

	public void borrowBy(Long borrowerId) {
		this.borrowedByBorrowerId = borrowerId;
	}

	public void returnToLibrary() {
		this.borrowedByBorrowerId = null;
	}
}
