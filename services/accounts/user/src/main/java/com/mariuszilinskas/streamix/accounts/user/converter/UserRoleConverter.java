package com.mariuszilinskas.streamix.accounts.user.converter;

import com.mariuszilinskas.streamix.accounts.user.model.UserRole;
import jakarta.persistence.Converter;

@Converter
public class UserRoleConverter extends EnumConverter<UserRole> {

    public UserRoleConverter() {
        super(UserRole.class);
    }

}
