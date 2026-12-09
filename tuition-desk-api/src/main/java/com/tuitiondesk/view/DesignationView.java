package com.tuitiondesk.view;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class DesignationView {

    private Long id;

    @NotBlank
    @Size(max = 120)
    private String name;

    private String description;

    private String status;

    private Integer staffCount;

    /** Feature grants for this designation template. */
    private List<StaffFeatureGrantView> permissions;
}
