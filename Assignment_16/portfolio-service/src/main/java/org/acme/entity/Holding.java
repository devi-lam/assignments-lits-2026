package org.acme.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;
import org.acme.trading.Portfolio;

@Entity
public class Holding extends PanacheEntity {
    public String symbol;
    @Positive
    public long quantity;
    public BigDecimal purchasePrice;
    public String portfolioName;
    public BigDecimal averagePrice;

    @ManyToOne
    public Portfolio portfolio;

    public static List<Holding> findByPortfolio(String portfolioName) {
        return list("portfolioName", portfolioName);    }

    public BigDecimal costBasis() {
        BigDecimal price = purchasePrice != null ? purchasePrice : averagePrice;
        return price == null ? BigDecimal.ZERO : price.multiply(BigDecimal.valueOf(quantity));
    }
}
