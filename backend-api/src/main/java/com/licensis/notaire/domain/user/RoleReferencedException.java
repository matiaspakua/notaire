package com.licensis.notaire.domain.user;

/** The store refused to delete the role because a user still holds it. */
public class RoleReferencedException extends RuntimeException {

    public static final String MESSAGE = "Cannot delete: the role is held by users.";

    public RoleReferencedException() {
        super(MESSAGE);
    }

    public RoleReferencedException(Throwable cause) {
        super(MESSAGE, cause);
    }
}
