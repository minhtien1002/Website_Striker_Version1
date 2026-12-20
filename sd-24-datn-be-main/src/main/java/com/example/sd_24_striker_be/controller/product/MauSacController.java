package com.example.sd_24_striker_be.controller.product;

import com.example.sd_24_striker_be.modal.product.MauSac;
import com.example.sd_24_striker_be.service.product.MauSacService;
import com.example.sd_24_striker_be.controller.product.ThuocTinhController.ThuocTinhRequest;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mau-sac")
public class MauSacController extends ThuocTinhController<MauSac> {

    private final MauSacService mauSacService;

    public MauSacController(MauSacService service) {
        super(service);
        this.mauSacService = service;
    }

    @Override
    protected MauSac createFromRequest(ThuocTinhRequest req) {
        return mauSacService.createWithHex(req.ten(), req.moTa(), req.maMauSacHex());
    }

    @Override
    protected MauSac updateFromRequest(Integer id, ThuocTinhRequest req) {
        return mauSacService.updateWithHex(id, req.ten(), req.moTa(), req.maMauSacHex());
    }
}
