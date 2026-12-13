package com.autoxpress.web;

import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;

// Turns the validation errors of a submitted form into one readable message
public class FormErrors {

    public static String toMessage(BindingResult bindingResult) {
        StringBuilder message = new StringBuilder("Please correct the form: ");
        boolean isFirst = true;
        for (ObjectError error : bindingResult.getAllErrors()) {
            if (!isFirst) {
                message.append("; ");
            }
            // The text we wrote in the DTO, e.g. "Customer name is required"
            String text = error.getDefaultMessage();

            // A value that could not be converted (e.g. letters in a number box)
            if (error instanceof FieldError fieldError && fieldError.isBindingFailure()) {
                text = "Invalid value for '" + fieldError.getField() + "'";
            }
            message.append(text);
            isFirst = false;
        }
        return message.toString();
    }
}