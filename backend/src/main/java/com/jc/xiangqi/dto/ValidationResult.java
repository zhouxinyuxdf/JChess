package com.jc.xiangqi.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO for game validation results.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ValidationResult {
    
    /**
     * Whether the validation passed.
     */
    private boolean valid;
    
    /**
     * List of validation error messages.
     */
    private List<String> errors;
    
    /**
     * Create a successful validation result.
     */
    public static ValidationResult success() {
        return new ValidationResult(true, new ArrayList<>());
    }
    
    /**
     * Create a failed validation result with a single error.
     */
    public static ValidationResult failure(String error) {
        List<String> errors = new ArrayList<>();
        errors.add(error);
        return new ValidationResult(false, errors);
    }
    
    /**
     * Create a failed validation result with multiple errors.
     */
    public static ValidationResult failure(List<String> errors) {
        return new ValidationResult(false, errors);
    }
    
    /**
     * Add an error to the validation result.
     */
    public void addError(String error) {
        if (this.errors == null) {
            this.errors = new ArrayList<>();
        }
        this.errors.add(error);
        this.valid = false;
    }
}
