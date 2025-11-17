package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.User;
import com.kfokam48.signUpManager.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public User createAgent(String email, String password, String nom, String prenom) {
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Un utilisateur avec cet email existe déjà");
        }

        User agent = new User();
        agent.setEmail(email);
        agent.setPassword(passwordEncoder.encode(password));
        agent.setRole(User.Role.AGENT);
        agent.setEnabled(true);
        
        return userRepository.save(agent);
    }

    public List<User> getAllAgents() {
        return userRepository.findByRole(User.Role.AGENT);
    }

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public User save(User user) {
        return userRepository.save(user);
    }
}