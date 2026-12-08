package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class BulkEnrollmentResultView {

    private List<EnrollmentView> enrolled = new ArrayList<>();
    private List<BulkEnrollmentFailureView> failures = new ArrayList<>();

}
