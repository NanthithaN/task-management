package com.example.task_management.dto;

import jakarta.validation.constraints.*;

public class UserRequest {

    @NotBlank(message = "Username is required")
    @Size(min = 3,max = 50,message = "Username must contain 3 to 50 characters")
    private String userName;

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 10, message = "Password must contain at least 10 characters")
    @Pattern(
            regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]+$",
            message = "Password must contain at least one letter, one number, and one special character (@$!%*?&)"
    )
    private String password;

    public UserRequest(){}

    public String getUserName(){
        return userName;
    }
    public void setUserName(String name){
        this.userName=name;
    }
    public String getEmail(){
        return email;
    }
    public void setEmail(String email){
        this.email=email;
    }
    public String getPassword(){
        return password;
    }
    public void setPassword(String password){
        this.password=password;
    }
}
