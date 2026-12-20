package com.example.sd_24_striker_be.repository.bill;

import com.example.sd_24_striker_be.modal.bill.AnhDoiTra;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnhDoiTraRepository extends JpaRepository<AnhDoiTra, Integer> {
    List<AnhDoiTra> findByPhieuDoiTra_IdOrderById(Integer phieuDoiTraId);
}
