package com.example.sd_24_striker_be.service.product;

import com.example.sd_24_striker_be.modal.product.MauSac;
import com.example.sd_24_striker_be.repository.product.MauSacRepository;
import com.example.sd_24_striker_be.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MauSacService extends ThuocTinhService<MauSac> {

    public MauSacService(MauSacRepository repository) {
        super(repository);
    }

    @Override
    public String tenLoai() {
        return "màu sắc";
    }

    @Override
    protected String tienToMa() {
        return "MS";
    }

    @Override
    protected int doDaiTenToiDa() {
        return 100;
    }

    @Override
    protected MauSac taoMoi() {
        return new MauSac();
    }

    @Transactional
    public MauSac createWithHex(String ten, String moTa, String maMauSacHex) {
        String hex = validateHex(maMauSacHex);
        MauSac mauSac = super.create(ten, moTa);
        mauSac.setMaMauSacHex(hex);
        return repository.save(mauSac);
    }

    @Transactional
    public MauSac updateWithHex(Integer id, String ten, String moTa, String maMauSacHex) {
        String hex = validateHex(maMauSacHex);
        MauSac mauSac = super.update(id, ten, moTa);
        mauSac.setMaMauSacHex(hex);
        return repository.save(mauSac);
    }

    private String validateHex(String value) {
        String hex = value == null ? "" : value.trim();
        if (!hex.matches("^#[0-9A-Fa-f]{6}$")) {
            throw new BusinessException("Mã màu phải là HEX hợp lệ dạng #RRGGBB (ví dụ #CF2E2E)");
        }
        return hex.toUpperCase(java.util.Locale.ROOT);
    }
}
