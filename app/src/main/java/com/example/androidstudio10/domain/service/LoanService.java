package com.example.androidstudio10.domain.service;

import com.example.androidstudio10.data.dao.LoanDao;
import com.example.androidstudio10.data.dao.SystemLogDao;
import com.example.androidstudio10.data.model.AuditLogEntry;
import com.example.androidstudio10.data.model.Loan;
import com.example.androidstudio10.domain.rules.LibraryRules;
import com.example.androidstudio10.domain.security.SessionManager;
import com.example.androidstudio10.domain.util.ClockProvider;
import com.example.androidstudio10.domain.util.FormatUtils;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Nghiệp vụ Mượn sách, Trả sách & Theo dõi Quá hạn (FR-05, FR-06, FR-07, BR-02..05, NFR-03, NFR-04, SF-04).
 */
public class LoanService {

    public static class ReturnResult {
        private final Loan loan;
        private final int lateDays;
        private final long lateFee;

        public ReturnResult(Loan loan, int lateDays, long lateFee) {
            this.loan = loan;
            this.lateDays = lateDays;
            this.lateFee = lateFee;
        }

        public Loan getLoan() {
            return loan;
        }

        public int getLateDays() {
            return lateDays;
        }

        public long getLateFee() {
            return lateFee;
        }
    }

    private final LoanDao loanDao;
    private final SystemLogDao logDao;
    private final SessionManager sessionManager;
    private final ClockProvider clock;

    public LoanService(LoanDao loanDao, SystemLogDao logDao, SessionManager sessionManager, ClockProvider clock) {
        this.loanDao = loanDao;
        this.logDao = logDao;
        this.sessionManager = sessionManager;
        this.clock = clock;
    }

    public LocalDate getExpectedDueDate() {
        return LibraryRules.calculateDueDate(clock.today());
    }

    /**
     * FR-05: Tạo phiếu mượn nguyên tử (chống tranh chấp bản cuối cùng NFR-03 / RPN=108).
     */
    public Loan borrowBook(long readerId, long bookId) {
        LocalDate today = clock.today();
        LocalDate dueDate = LibraryRules.calculateDueDate(today);
        String todayIso = FormatUtils.toIsoDate(today);
        String dueIso = FormatUtils.toIsoDate(dueDate);

        try {
            Loan loan = loanDao.createLoanAtomic(
                    readerId,
                    bookId,
                    todayIso,
                    dueIso,
                    LibraryRules.MAX_OPEN_LOANS_PER_READER
            );
            logBusiness("phieu_muon:" + loan.getId(),
                    "Lập phiếu #" + loan.getId() + " cho " + loan.getMaTheDocGia() + " mượn \"" + loan.getTenSach() + "\"");
            return loan;
        } catch (LoanDao.LoanAtomicException ex) {
            throw new BusinessException(ex.getCode(), ex.getMessage());
        }
    }

    /**
     * FR-06: Ghi nhận trả sách và tính phí trễ hạn theo BR-05 trong 1 giao dịch.
     */
    public ReturnResult returnBook(long loanId) {
        LocalDate today = clock.today();
        String todayIso = FormatUtils.toIsoDate(today);

        try {
            Loan returned = loanDao.returnLoanAtomic(loanId, todayIso, (hanTraIso, ngayTraIso) -> {
                LocalDate due = FormatUtils.parseIsoDate(hanTraIso);
                LocalDate ret = FormatUtils.parseIsoDate(ngayTraIso);
                return LibraryRules.calculateLateFee(due, ret);
            });
            LocalDate dueDate = FormatUtils.parseIsoDate(returned.getHanTra());
            int lateDays = LibraryRules.calculateLateDays(dueDate, today);

            logBusiness("phieu_muon:" + returned.getId(),
                    "Trả sách phiếu #" + returned.getId() + " (" + returned.getMaTheDocGia()
                            + "), trễ " + lateDays + " ngày, phí " + FormatUtils.formatCurrencyVnd(returned.getTienPhat()));
            return new ReturnResult(returned, lateDays, returned.getTienPhat());
        } catch (LoanDao.LoanAtomicException ex) {
            throw new BusinessException(ex.getCode(), ex.getMessage());
        }
    }

    public List<Loan> getOpenLoans() {
        return loanDao.findOpenLoans();
    }

    /**
     * FR-07: Xem danh sách phiếu quá hạn xếp theo số ngày trễ giảm dần, kèm phí tạm tính.
     */
    public List<Loan> getOverdueLoans() {
        LocalDate today = clock.today();
        String todayIso = FormatUtils.toIsoDate(today);
        List<Loan> list = loanDao.findOverdueLoans(todayIso);
        for (Loan loan : list) {
            LocalDate dueDate = FormatUtils.parseIsoDate(loan.getHanTra());
            int lateDays = LibraryRules.calculateLateDays(dueDate, today);
            long estimatedFee = LibraryRules.calculateLateFee(dueDate, today);
            loan.setSoNgayTreTamTinh(lateDays);
            loan.setPhiTamTinh(estimatedFee);
        }
        list.sort(Comparator.comparingInt(Loan::getSoNgayTreTamTinh).reversed()
                .thenComparingLong(Loan::getId));
        return list;
    }

    private void logBusiness(String target, String detail) {
        logDao.insertLog(new AuditLogEntry(
                FormatUtils.formatTimestampIso(clock.nowVn()),
                AuditLogEntry.TYPE_BUSINESS,
                null,
                sessionManager.getCurrentUsername(),
                target,
                detail
        ));
    }
}
