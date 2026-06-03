package com.assignment.book.assignment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterBookRequest(
		@NotBlank @Size(max = 32) String isbn,
		@NotBlank @Size(max = 255) String title,
		@NotBlank @Size(max = 255) String author) {
}
