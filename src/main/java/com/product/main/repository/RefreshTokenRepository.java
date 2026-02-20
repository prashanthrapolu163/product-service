package com.product.main.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import com.product.main.entity.RefreshToken;
import com.product.main.entity.User;

/**
 * Spring Data JPA repository for RefreshToken entities.
 */
@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByRefreshToken(String token);

    /** Delete all refresh tokens for a specific user (used during logout / rotation). */
    @Modifying
    int deleteByUser(User user);
}
