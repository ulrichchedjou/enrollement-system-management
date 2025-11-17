package com.kfokam48.signUpManager.repository;

import com.kfokam48.signUpManager.entity.ChatUser;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChatUserRepository extends JpaRepository<ChatUser, String> {
    List<ChatUser> findByOnlineTrue();
    List<ChatUser> findByBlockedTrue();
    List<ChatUser> findByBlockedFalse();
}