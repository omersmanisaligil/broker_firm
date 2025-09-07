package com.inghubs.broker_firm.dto;

import com.inghubs.broker_firm.enums.SIDE;
import com.inghubs.broker_firm.enums.STATUS;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public class OrderDTO {

    private UUID id;

    @Size(max = 16, message = "An asset's name cannot be longer than 16 characters")
    private String assetName;

    private SIDE orderSide;

    @Positive(message = "Size cannot be lower than 0")
    private Double size;

    @Positive(message = "Price cannot be lower than 0")
    private Double price;

    private STATUS status;

    private Long createdAt;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getAssetName() {
        return assetName;
    }

    public void setAssetName(String assetName) {
        this.assetName = assetName;
    }

    public SIDE getOrderSide() {
        return orderSide;
    }

    public void setOrderSide(SIDE orderSide) {
        this.orderSide = orderSide;
    }

    public STATUS getStatus() {
        return status;
    }

    public void setStatus(STATUS status) {
        this.status = status;
    }

    public Long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Long createdAt) {
        this.createdAt = createdAt;
    }

    public Double getSize() {
        return size;
    }

    public void setSize(Double size) {
        this.size = size;
    }

    public Double getPrice() {
        return price;
    }

    public void setPrice(Double price) {
        this.price = price;
    }
}
