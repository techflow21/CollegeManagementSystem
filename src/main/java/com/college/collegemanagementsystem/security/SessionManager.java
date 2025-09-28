package com.college.collegemanagementsystem.security;

import com.college.collegemanagementsystem.model.User;
import javafx.application.Platform;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SessionManager {
    private static final Logger logger = LogManager.getLogger(SessionManager.class);
    private static final SessionManager INSTANCE = new SessionManager();
    private static final long SESSION_TIMEOUT_MINUTES = 30;

    private AuthenticatedUser currentUser;
    private LocalDateTime lastActivity;
    private ScheduledExecutorService scheduler;

    private SessionManager() {
        scheduler = Executors.newScheduledThreadPool(1);
        // Schedule session cleanup
        scheduler.scheduleAtFixedRate(this::checkSessionTimeout, 5, 5, TimeUnit.MINUTES);
    }

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    public void login(User user) {
        this.currentUser = new AuthenticatedUser(user);
        this.lastActivity = LocalDateTime.now();
        logger.info("User {} logged in", user.getUsername());
    }

    public void logout() {
        if (currentUser != null) {
            logger.info("User {} logged out", currentUser.getUsername());
        }
        currentUser = null;
        lastActivity = null;
    }

    public boolean isLoggedIn() {
        updateLastActivity();
        return currentUser != null && !isSessionExpired();
    }

    public AuthenticatedUser getCurrentUser() {
        if (!isLoggedIn()) {
            return null;
        }
        updateLastActivity();
        return currentUser;
    }

    public String getCurrentUserRole() {
        AuthenticatedUser user = getCurrentUser();
        return user != null ? user.getRole() : null;
    }

    private void updateLastActivity() {
        lastActivity = LocalDateTime.now();
    }

    private boolean isSessionExpired() {
        if (lastActivity == null) {
            return true;
        }
        return LocalDateTime.now().minusMinutes(SESSION_TIMEOUT_MINUTES).isAfter(lastActivity);
    }

    private void checkSessionTimeout() {
        if (isSessionExpired() && currentUser != null) {
            Platform.runLater(() -> {
                logger.info("Session expired for user {}", currentUser.getUsername());
                currentUser = null;
                // In a real app, you would navigate to login screen here
            });
        }
    }

    public void shutdown() {
        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
}