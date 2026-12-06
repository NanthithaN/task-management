
package com.example.task_management.model;

import java.time.LocalDateTime;

public class User {

    private Long userId;
    private String userName;
    private String email;
    private String password;
    private LocalDateTime regDate;
    private boolean active = true;

    public User() {
    }

    public User(Long userId, String userName, String email,
                String password, LocalDateTime regDate) {

        this.userId = userId;
        this.userName = userName;
        this.email = email;
        this.password = password;
        this.regDate = regDate;
        this.active = true;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public LocalDateTime getRegDate() {
        return regDate;
    }

    public void setRegDate(LocalDateTime regDate) {
        this.regDate = regDate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
