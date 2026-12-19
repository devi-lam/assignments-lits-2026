package org.acme.graphql;

import java.math.BigDecimal;

import org.eclipse.microprofile.graphql.Description;
import org.eclipse.microprofile.graphql.Input;
import org.eclipse.microprofile.graphql.NonNull;

@Input("HoldingInput")
@Description("Data untuk membuka holding baru")
public class HoldingInput {
    @NonNull public String portfolioName;
    @NonNull public String symbol;
    public long quantity;
    public BigDecimal purchasePrice;
    public BigDecimal averagePrice;
}