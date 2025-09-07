package com.inghubs.broker_firm.request;

import com.inghubs.broker_firm.enums.TransactionType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class AssetTransactionRequest {

    @NotNull
    @Positive(message = "The amount to deposit/withdraw must be greater than 0")
    private Double amount;

    @NotNull
    @Size(max = 16, message = "An asset's name cannot be longer than 16 characters")
    private String assetName;

    @NotNull
    private TransactionType transactionType;

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    public String getAssetName() {
        return assetName;
    }

    public void setAssetName(String assetName) {
        this.assetName = assetName;
    }

    public TransactionType getTransactionType(){
        return transactionType;
    }

    public void setTransactionType(TransactionType transactionType){
        this.transactionType = transactionType;
    }
}
