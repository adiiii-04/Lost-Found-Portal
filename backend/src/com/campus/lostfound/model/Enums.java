package com.campus.lostfound.model;

/**
 * Domain enumerations shared across models, services, and API controllers.
 */
public final class Enums {

    private Enums() {}

    public enum UserRole {
        STUDENT, STAFF, ADMIN;

        public static UserRole fromString(String value) {
            if (value == null) return STUDENT;
            return switch (value.trim().toUpperCase()) {
                case "STAFF" -> STAFF;
                case "ADMIN" -> ADMIN;
                default -> STUDENT;
            };
        }
    }

    public enum ReportType {
        LOST, FOUND;

        public static ReportType fromString(String value) {
            if (value == null) throw new IllegalArgumentException("Report type is required (LOST or FOUND).");
            return switch (value.trim().toUpperCase()) {
                case "LOST" -> LOST;
                case "FOUND" -> FOUND;
                default -> throw new IllegalArgumentException("Invalid report type: " + value);
            };
        }
    }

    public enum ItemStatus {
        OPEN, CLAIM_PENDING, RECOVERED;

        public static ItemStatus fromString(String value) {
            if (value == null) return OPEN;
            return switch (value.trim().toUpperCase().replace(" ", "_")) {
                case "CLAIM_PENDING", "PENDING" -> CLAIM_PENDING;
                case "RECOVERED", "RETURNED", "CLOSED" -> RECOVERED;
                default -> OPEN;
            };
        }

        public String displayLabel() {
            return switch (this) {
                case OPEN -> "Open";
                case CLAIM_PENDING -> "Claim pending";
                case RECOVERED -> "Recovered";
            };
        }
    }

    public enum ClaimStatus {
        PENDING, VERIFIED, REJECTED, HANDED_OVER;

        public static ClaimStatus fromString(String value) {
            if (value == null) return PENDING;
            return switch (value.trim().toUpperCase().replace(" ", "_")) {
                case "VERIFIED" -> VERIFIED;
                case "REJECTED" -> REJECTED;
                case "HANDED_OVER", "RETURNED" -> HANDED_OVER;
                default -> PENDING;
            };
        }
    }
}
