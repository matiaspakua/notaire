package com.licensis.notaire.domain.property;

/** The store refused to delete the property because a procedure still references it. */
public class PropertyReferencedException extends RuntimeException {

    public static final String MESSAGE = "Cannot delete: the property is used by procedures.";

    public PropertyReferencedException() {
        super(MESSAGE);
    }

    public PropertyReferencedException(Throwable cause) {
        super(MESSAGE, cause);
    }
}
