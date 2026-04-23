package com.banking;

import java.math.BigInteger;

public class PersonalAccount extends Account {
    public PersonalAccount(String phone, String pin, BigInteger balance) {
        super(phone, pin, balance);
    }

    @Override
    public void withdraw(BigInteger amount) {
        if (balance.compareTo(amount) >= 0) {
            balance = balance.subtract(amount);
        }
    }
}