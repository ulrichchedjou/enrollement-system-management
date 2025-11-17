package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {
    List<RefreshToken> findByUserId(Long userId);
    List<RefreshToken> findByUserIdAndRevokedFalse(Long userId);
    void deleteByExpiryDateBefore(LocalDateTime date);
    Optional<RefreshToken> findByTokenAndRevokedFalse(String token);
}
