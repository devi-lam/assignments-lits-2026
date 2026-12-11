
package org.acme.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

@Entity
@Table(name = "holdings")
public class Holding extends PanacheEntity {

    @NotBlank
    @Column(name = "portfolio_name", nullable = false, length = 100)
    public String portfolioName;

    @NotBlank
    @Column(nullable = false, length = 20)
    public String symbol;

    @NotBlank
    @Column(name = "company_name", nullable = false, length = 100)
    public String companyName;

    @NotNull
    @Min(1)
    @Column(nullable = false)
    public Integer quantity;

    @NotNull
    @DecimalMin("0.0")
    @Column(name = "average_price", nullable = false, precision = 15, scale = 2)
    public BigDecimal averagePrice;

    public static List<Holding> findByPortfolio(String portfolio) {
        return find("portfolioName", portfolio).list();
    }

    public BigDecimal costBasis() {
        return averagePrice.multiply(BigDecimal.valueOf(quantity));
    }
}
