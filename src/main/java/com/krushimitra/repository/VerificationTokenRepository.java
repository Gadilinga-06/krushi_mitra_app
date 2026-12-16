package com.krushimitra.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.constants.TokenType;
import com.krushimitra.entity.VerificationToken;

public interface VerificationTokenRepository extends JpaRepository<VerificationToken, Long> {

	Optional<VerificationToken> findByTokenHashAndTokenType(String tokenHash, TokenType tokenType);
}
