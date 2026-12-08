package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class StudentBulkUploadView {

    private int totalRows;
    private int successCount;
    private int failedCount;
    private List<StudentBulkRowResultView> rows = new ArrayList<>();

}
