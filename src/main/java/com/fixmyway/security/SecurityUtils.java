package com.fixmyway.security;

import com.fixmyway.entity.User;
import com.fixmyway.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class SecurityUtils {

    private final UserRepository userRepository;

    public Optional<User> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return userRepository.findByEmail(auth.getName());
    }

    public User getRequiredCurrentUser() {
        return getCurrentUser()
                .orElseThrow(() -> new AccessDeniedException("User is not authenticated"));
    }

    public boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    public boolean isWorker() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_WORKER"));
    }

    public void validateSelfOrAdmin(Long targetUserId, String action) {
        if (isAdmin()) {
            return;
        }
        User current = getRequiredCurrentUser();
        if (!current.getId().equals(targetUserId)) {
            throw new AccessDeniedException("You are not authorized to " + action + " another user's resources");
        }
    }

    public void validateWorkerOrAdmin(Long workerId, String action) {
        if (isAdmin()) {
            return;
        }
        if (!isWorker()) {
            throw new AccessDeniedException("Only workers or admins can " + action);
        }
        User current = getRequiredCurrentUser();
        if (!current.getId().equals(workerId)) {
            throw new AccessDeniedException("You are not authorized to " + action + " for this worker");
        }
    }
}
