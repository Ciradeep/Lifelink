package com.lifelink.common;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Represented everywhere outside the JVM (JSON, database) as its short code
 * ("O+", "AB-", ...) rather than the enum constant name.
 */
public enum BloodGroup {
    O_POSITIVE("O+"),
    O_NEGATIVE("O-"),
    A_POSITIVE("A+"),
    A_NEGATIVE("A-"),
    B_POSITIVE("B+"),
    B_NEGATIVE("B-"),
    AB_POSITIVE("AB+"),
    AB_NEGATIVE("AB-");

    private final String code;

    BloodGroup(String code) {
        this.code = code;
    }

    @JsonValue
    public String getCode() {
        return code;
    }

    @JsonCreator
    public static BloodGroup fromCode(String code) {
        for (BloodGroup group : values()) {
            if (group.code.equalsIgnoreCase(code)) {
                return group;
            }
        }
        throw new IllegalArgumentException("Unknown blood group: " + code);
    }
}
