package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface UserSessionRepository extends JpaRepository<UserSession, String> {
    List<UserSession> findByUserIdAndActiveTrue(Long userId);
    List<UserSession> findByUserId(Long userId);
    void deleteByLastActivityBefore(LocalDateTime date);
}
