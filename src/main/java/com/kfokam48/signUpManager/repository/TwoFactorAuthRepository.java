package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.TwoFactorAuth;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TwoFactorAuthRepository extends JpaRepository<TwoFactorAuth, Long> {
    Optional<TwoFactorAuth> findByUserId(Long userId);
}
