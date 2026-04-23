package com.banking;

import java.security.MessageDigest;

public class Utility {
    public static String hashPin(String pin) {
        try {
            String salted = "QC_SALT_" + pin.toLowerCase();
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(salted.getBytes());

            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
