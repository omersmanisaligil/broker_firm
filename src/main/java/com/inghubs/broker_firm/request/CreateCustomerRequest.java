package com.inghubs.broker_firm.request;

import jakarta.validation.constraints.Size;

public class CreateCustomerRequest {

    @Size(min = 3, max = 32, message = "Username should be between 3 to 32 characters long")
    private String username;

    private String password;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
