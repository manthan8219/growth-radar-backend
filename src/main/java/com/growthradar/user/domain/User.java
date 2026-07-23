package com.growthradar.user.domain;

import com.growthradar.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;

import java.util.Objects;

/**
 * User — aggregate root for the user bounded context.
 *
 * <p>Stores authentication credentials and profile data.
 * Passwords are stored as BCrypt hashes; the plain-text password
 * never enters this class.
 */
@Getter
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "email", nullable = false, length = 255, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "company", length = 255)
    private String company;

    @Column(name = "phone", length = 50)
    private String phone;

    /** Required by JPA. Not for business use. */
    protected User() {}

    /**
     * Creates a new User. Email is lowercased for case-insensitive uniqueness.
     *
     * @param name         display name
     * @param email        raw email (will be lowercased)
     * @param passwordHash BCrypt hash — never the plain-text password
     */
    public static User create(String name, String email, String passwordHash) {
        User u = new User();
        u.name         = Objects.requireNonNull(name, "name must not be null");
        u.email        = Objects.requireNonNull(email, "email must not be null").toLowerCase();
        u.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash must not be null");
        return u;
    }

    // ── Domain mutations ──────────────────────────────────────────

    /**
     * Updates editable profile fields. Null values for company/phone clear those fields.
     * Name is only updated when non-null.
     */
    public void updateProfile(String name, String company, String phone) {
        if (name != null && !name.isBlank()) {
            this.name = name;
        }
        this.company = company;
        this.phone   = phone;
    }

    /**
     * Replaces the stored password hash. The caller is responsible for
     * verifying the old password and hashing the new one before calling this.
     */
    public void changePassword(String newPasswordHash) {
        this.passwordHash = Objects.requireNonNull(newPasswordHash, "newPasswordHash must not be null");
    }
}
