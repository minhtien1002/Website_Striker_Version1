package com.example.sd_24_striker_be.dto.returns;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
public class InspectionRequest {
    private String ghiChu;
    private List<InspectionLineRequest> chiTiet = new ArrayList<>();
}
