package com.assignment.book.assignment.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.assignment.book.assignment.domain.Borrower;

public interface BorrowerRepository extends JpaRepository<Borrower, Long> {

	boolean existsByEmail(String email);
}
