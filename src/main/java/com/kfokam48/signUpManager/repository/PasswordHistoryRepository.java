package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.PasswordHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PasswordHistoryRepository extends JpaRepository<PasswordHistory, Long> {
    List<PasswordHistory> findTop5ByUserIdOrderByChangedAtDesc(Long userId);
}
