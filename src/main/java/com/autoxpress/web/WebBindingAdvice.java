package com.autoxpress.web;

import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.InitBinder;

import java.beans.PropertyEditorSupport;

// Runs for every page controller in this package.
// Trims text typed in forms, and turns an empty box into null, so an empty
// e-mail is stored as "no e-mail" and not as an empty string.
// PASSWORD fields are never trimmed: the login form does not trim them either,
// so a trimmed password could never be typed again.
@ControllerAdvice(basePackages = "com.autoxpress.web")
public class WebBindingAdvice {

    private static final String[] PASSWORD_FIELDS =
            {"password", "newPassword", "currentPassword", "confirmPassword"};

    @InitBinder
    public void trimTextFields(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));

        // A editor registered for a named field wins over the one for all String fields
        for (String field : PASSWORD_FIELDS) {
            binder.registerCustomEditor(String.class, field, new PropertyEditorSupport() {
                @Override
                public void setAsText(String text) {
                    setValue(text); // keep exactly what was typed
                }
            });
        }
    }
}