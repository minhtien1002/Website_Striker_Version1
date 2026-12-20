package com.example.sd_24_striker_be.dto.returns;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class CreateReturnRequest {
    private String invoiceCode;
    private String loaiYeuCau;
    private String lyDo;
    private String phuongThucHoanYeuCau;
    private List<CreateReturnLineRequest> chiTiet = new ArrayList<>();
    private List<String> anhMinhChung = new ArrayList<>();
}
