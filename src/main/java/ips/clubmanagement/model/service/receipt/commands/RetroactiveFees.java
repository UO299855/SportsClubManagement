package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway.ReceiptCourseDto;
import ips.clubmanagement.db.tdg.retroactive_fee.RetroactiveFeeGateway.RetroactiveFeeDto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Detecta cursillos inscritos después de que ya se hubiera generado el
 * recibo de su mes. La detección se hace con todas las inscripciones,
 * incluidas las inactivas, para que la cuota no se pierda si el socio
 * cancela antes de que se genere el recibo siguiente.
 */
final class RetroactiveFees {

    record Charge(Integer courseId, LocalDate originMonth, LocalDate chargeMonth, double amount) {
    }

    record MemberMonth(Integer memberId, LocalDate month) {
    }

    private record FeeKey(Integer courseId, LocalDate originMonth) {
    }

    private record MemberContext(
            Set<LocalDate> receiptMonths,
            Map<LocalDate, Set<Integer>> coursesByReceiptMonth,
            Set<FeeKey> billedFees) {
    }

    private RetroactiveFees() {
    }

    static List<Charge> pendingFor(
            List<InscriptionDto> inscriptions,
            List<ReceiptDto> receipts,
            List<ReceiptCourseDto> receiptCourses,
            List<RetroactiveFeeDto> billedFees,
            int memberId,
            LocalDate targetMonth,
            double courseAmount) {
        MemberContext context = contextFor(memberId, receipts, receiptCourses, billedFees);
        return pendingChargesForMember(inscriptions, memberId, context, courseAmount).stream()
                .filter(charge -> !charge.chargeMonth().isAfter(targetMonth))
                .toList();
    }

    static Map<MemberMonth, List<Charge>> pendingByMemberAndMonth(
            List<InscriptionDto> inscriptions,
            List<ReceiptDto> receipts,
            List<ReceiptCourseDto> receiptCourses,
            List<RetroactiveFeeDto> billedFees,
            LocalDate upToMonth,
            double courseAmount) {
        Map<MemberMonth, List<Charge>> pending = new LinkedHashMap<>();
        Set<Integer> memberIds = new HashSet<>();
        for (InscriptionDto inscription : inscriptions) {
            memberIds.add(inscription.memberId());
        }

        for (Integer memberId : memberIds) {
            MemberContext context = contextFor(memberId, receipts, receiptCourses, billedFees);
            for (Charge charge : pendingChargesForMember(inscriptions, memberId, context, courseAmount)) {
                if (charge.chargeMonth().isAfter(upToMonth)) {
                    continue;
                }
                pending.computeIfAbsent(
                                new MemberMonth(memberId, charge.chargeMonth()),
                                ignored -> new ArrayList<>())
                        .add(charge);
            }
        }
        return pending;
    }

    static Set<LocalDate> pendingMonths(
            List<InscriptionDto> inscriptions,
            List<ReceiptDto> receipts,
            List<ReceiptCourseDto> receiptCourses,
            List<RetroactiveFeeDto> billedFees,
            LocalDate upToMonth,
            double courseAmount) {
        Set<LocalDate> months = new HashSet<>();
        for (MemberMonth key : pendingByMemberAndMonth(
                inscriptions, receipts, receiptCourses, billedFees, upToMonth, courseAmount).keySet()) {
            months.add(key.month());
        }
        return months;
    }

    private static MemberContext contextFor(
            int memberId,
            List<ReceiptDto> receipts,
            List<ReceiptCourseDto> receiptCourses,
            List<RetroactiveFeeDto> billedFees) {
        Map<Integer, Set<Integer>> coursesByReceiptId = new HashMap<>();
        for (ReceiptCourseDto line : receiptCourses) {
            coursesByReceiptId
                    .computeIfAbsent(line.receiptId(), ignored -> new HashSet<>())
                    .add(line.courseId());
        }

        Set<LocalDate> receiptMonths = new HashSet<>();
        Map<LocalDate, Set<Integer>> coursesByReceiptMonth = new HashMap<>();
        for (ReceiptDto receipt : receipts) {
            if (!receipt.memberId().equals(memberId)) {
                continue;
            }
            receiptMonths.add(receipt.valueDate());
            coursesByReceiptMonth
                    .computeIfAbsent(receipt.valueDate(), ignored -> new HashSet<>())
                    .addAll(coursesByReceiptId.getOrDefault(receipt.id(), Set.of()));
        }

        Set<FeeKey> billed = new HashSet<>();
        for (RetroactiveFeeDto fee : billedFees) {
            if (fee.memberId().equals(memberId) && fee.receiptId() != null) {
                billed.add(new FeeKey(fee.courseId(), fee.originMonth()));
            }
        }

        return new MemberContext(receiptMonths, coursesByReceiptMonth, billed);
    }

    private static List<Charge> pendingChargesForMember(
            List<InscriptionDto> inscriptions,
            int memberId,
            MemberContext context,
            double courseAmount) {
        Map<FeeKey, Charge> charges = new LinkedHashMap<>();
        for (InscriptionDto inscription : inscriptions) {
            if (!inscription.memberId().equals(memberId)) {
                continue;
            }

            LocalDate originMonth = inscription.inscriptionMonth();
            if (!context.receiptMonths().contains(originMonth)) {
                // Sin recibo en el mes de origen todavía no es retroactivo:
                // es un recibo pendiente normal.
                continue;
            }
            if (context.coursesByReceiptMonth()
                    .getOrDefault(originMonth, Set.of())
                    .contains(inscription.courseId())) {
                // El cursillo ya se cobró en el recibo de su mes.
                continue;
            }

            FeeKey key = new FeeKey(inscription.courseId(), originMonth);
            if (context.billedFees().contains(key)) {
                continue;
            }

            LocalDate chargeMonth = firstAvailableChargeMonth(
                    originMonth.plusMonths(1), context.receiptMonths());
            charges.putIfAbsent(key, new Charge(
                    inscription.courseId(), originMonth, chargeMonth, courseAmount));
        }
        return new ArrayList<>(charges.values());
    }

    private static LocalDate firstAvailableChargeMonth(
            LocalDate start, Set<LocalDate> receiptMonths) {
        LocalDate month = start.withDayOfMonth(1);
        while (receiptMonths.contains(month)) {
            month = month.plusMonths(1);
        }
        return month;
    }
}
