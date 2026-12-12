package com.lifelink.common.exceptions;

public class HospitalNotApprovedException extends RuntimeException {

    public HospitalNotApprovedException() {
        super("Your hospital account is not approved yet - an admin must approve it before you can raise requests");
    }
}
