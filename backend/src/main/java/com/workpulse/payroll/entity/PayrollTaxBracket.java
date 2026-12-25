package com.workpulse.payroll.entity;

import com.workpulse.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "payroll_tax_brackets", uniqueConstraints = {
        @UniqueConstraint(name = "uk_payroll_tax_bracket_year_order", columnNames = {"tax_year", "bracket_order"})
}, indexes = {
        @Index(name = "idx_payroll_tax_bracket_year", columnList = "tax_year,lower_bound")
})
@Getter
@Setter
@NoArgsConstructor
public class PayrollTaxBracket extends BaseEntity {

    @Column(name = "tax_year", nullable = false)
    private Integer taxYear;

    @Column(name = "bracket_order", nullable = false)
    private Integer bracketOrder;

    @Column(name = "lower_bound", nullable = false, precision = 14, scale = 2)
    private BigDecimal lowerBound;

    @Column(name = "upper_bound", precision = 14, scale = 2)
    private BigDecimal upperBound;

    @Column(nullable = false, precision = 7, scale = 4)
    private BigDecimal rate;

    @Column(name = "base_tax", nullable = false, precision = 14, scale = 2)
    private BigDecimal baseTax;
}
