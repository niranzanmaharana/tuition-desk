package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class SubjectView {

    private Long id;

    @NotBlank(message = "Subject name is required")
    private String name;

    private String status;
    private LocalDateTime createdAt;

    public SubjectView(Long id, String name) {
        this.id = id;
        this.name = name;
    }

}
