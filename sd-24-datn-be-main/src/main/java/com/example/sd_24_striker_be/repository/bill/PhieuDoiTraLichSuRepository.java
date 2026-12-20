package com.example.sd_24_striker_be.repository.bill;

import com.example.sd_24_striker_be.modal.bill.PhieuDoiTraLichSu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PhieuDoiTraLichSuRepository extends JpaRepository<PhieuDoiTraLichSu, Integer> {
    List<PhieuDoiTraLichSu> findByPhieuDoiTra_IdOrderByThoiGianAscIdAsc(Integer ticketId);
}
