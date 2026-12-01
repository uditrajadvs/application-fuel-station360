package com.fuelstation360.auth.service;

import com.fuelstation360.auth.dto.request.PasswordRequest.Forgot;
import com.fuelstation360.auth.dto.request.PasswordRequest.PasswordChange;
import com.fuelstation360.auth.dto.request.PasswordRequest.Reset;

public interface PasswordService {
    void change(long userId, PasswordChange input);
    void forgot(Forgot input);
    void reset(Reset input);
}
