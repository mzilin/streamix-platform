package com.mariuszilinskas.streamix.users.account.converter;

import com.mariuszilinskas.streamix.users.account.model.UserRole;
import jakarta.persistence.Converter;

@Converter
public class UserRoleConverter extends EnumConverter<UserRole> {

    public UserRoleConverter() {
        super(UserRole.class);
    }

}
