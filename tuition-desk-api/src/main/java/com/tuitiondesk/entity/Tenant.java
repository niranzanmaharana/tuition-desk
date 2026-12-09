package com.tuitiondesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "tenant")
public class Tenant extends BaseEntity {

    @Column(nullable = false)
    private String name;

    /** Auto-generated institute code, e.g. {@code DCOA260001}. */
    @Column(nullable = false, unique = true, length = 64)
    private String code;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "address", length = 500)
    private String address;

    @Column(name = "city", length = 120)
    private String city;

    @Column(name = "email", length = 180)
    private String email;

    @Column(name = "contact_number", length = 40)
    private String contactNumber;

    @Column(name = "website", length = 255)
    private String website;

    /** Relative path under the upload folder, e.g. {@code logos/tenant-1.png}. */
    @Column(name = "logo_path", length = 500)
    private String logoPath;

    public Tenant(String name, String code) {
        this.name = name;
        this.code = code;
    }

    @PrePersist
    public void onCreate() {
        if (status == null) {
            status = "ACTIVE";
        }
    }

    public boolean hasLogo() {
        return logoPath != null && !logoPath.isBlank();
    }
}
