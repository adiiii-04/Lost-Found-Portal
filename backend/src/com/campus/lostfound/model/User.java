package com.campus.lostfound.model;

import com.campus.lostfound.model.Enums.UserRole;

/**
 * Represents a campus user (student, faculty/staff, or portal administrator).
 */
public class User {
    private String id;
    private String fullName;
    private String collegeEmail;
    private String passwordHash;
    private String passwordSalt;
    private UserRole role;
    private String department;
    private String campusIdNo;
    private String phone;
    private String createdAt;

    public User() {}

    public User(String id, String fullName, String collegeEmail, String passwordHash,
                String passwordSalt, UserRole role, String department, String campusIdNo,
                String phone, String createdAt) {
        this.id = id;
        this.fullName = fullName;
        this.collegeEmail = collegeEmail;
        this.passwordHash = passwordHash;
        this.passwordSalt = passwordSalt;
        this.role = role;
        this.department = department;
        this.campusIdNo = campusIdNo;
        this.phone = phone;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getCollegeEmail() { return collegeEmail; }
    public void setCollegeEmail(String collegeEmail) { this.collegeEmail = collegeEmail; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getPasswordSalt() { return passwordSalt; }
    public void setPasswordSalt(String passwordSalt) { this.passwordSalt = passwordSalt; }

    public UserRole getRole() { return role; }
    public void setRole(UserRole role) { this.role = role; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getCampusIdNo() { return campusIdNo; }
    public void setCampusIdNo(String campusIdNo) { this.campusIdNo = campusIdNo; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
