package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class PaymentSheetView {

    private Integer year;
    private List<String> monthLabels = new ArrayList<>();
    private List<PaymentSheetRowView> rows = new ArrayList<>();
    private long paidCellCount;
    private long partialCellCount;
    private long pendingCellCount;

}
