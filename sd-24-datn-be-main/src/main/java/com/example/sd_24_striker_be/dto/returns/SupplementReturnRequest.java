package com.example.sd_24_striker_be.dto.returns;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class SupplementReturnRequest {
    private String ghiChu;
    private List<String> anhMinhChung = new ArrayList<>();
}
