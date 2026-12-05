package com.example.task_management.dto;

import java.time.LocalDateTime;
public class UserResponse {

    private Long userId;
    private String userName;
    private String email;
    private LocalDateTime regDate;
    public UserResponse(){}

    public UserResponse(Long userId, String userName, String email, LocalDateTime regDate){
        this.userId = userId;
        this.userName = userName;
        this.email = email;
        this.regDate = regDate;
    }
    public String getUserName(){
        return userName;
    }
    public String getEmail(){
        return email;
    }
    public Long getUserId(){
        return userId;
    }
    public LocalDateTime getRegDate(){
        return regDate;
    }

}
