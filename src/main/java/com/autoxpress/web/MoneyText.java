package com.autoxpress.web;

import java.math.BigDecimal;
import java.util.Locale;

// Turns an amount into text for messages: 400000.00 becomes "400,000"; 1500.50 stays "1,500.50"
public class MoneyText {

    public static String format(BigDecimal amount) {
        // Locale.US fixes the comma as the thousand separator, whatever the computer's language is
        String text = String.format(Locale.US, "%,.2f", amount);
        if (text.endsWith(".00")) {
            text = text.substring(0, text.length() - 3);
        }
        return text;
    }
}