package com.college.collegemanagementsystem.security;

import com.college.collegemanagementsystem.model.User;

public class AuthenticatedUser {
    private final int id;
    private final String username;
    private final String role;
    private final long loginTime;

    public AuthenticatedUser(User user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.role = user.getRole();
        this.loginTime = System.currentTimeMillis();
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getRole() {
        return role;
    }

    public long getLoginTime() {
        return loginTime;
    }
}