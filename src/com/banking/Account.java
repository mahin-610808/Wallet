package com.banking;


import java.math.BigInteger;

public abstract class Account {
    protected String phone;
    protected String pin;
    protected BigInteger balance;

    public Account(String phone, String pin, BigInteger balance) {
        this.phone = phone;
        this.pin = pin;
        this.balance = balance;
    }

    public String getPhone() { return phone; }
    public String getPin() { return pin; }
    public BigInteger getBalance() { return balance; }
    public void setBalance(BigInteger balance) { this.balance = balance; }

    public boolean checkPin(String inputPin) {
        return pin.equals(Utility.hashPin(inputPin));
    }

    public void deposit(BigInteger amount) {
        balance = balance.add(amount);
    }

    public void withdraw(BigInteger amount) {
        balance = balance.subtract(amount);
    }
}