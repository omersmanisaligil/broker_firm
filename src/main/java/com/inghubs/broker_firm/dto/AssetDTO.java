package com.inghubs.broker_firm.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public class AssetDTO {

    private UUID id;

    @NotNull
    @Size(max = 16, message = "An asset's name cannot be longer than 16 characters")
    private String name;

    @Min(value = 0, message = "Cannot carry out the operation if size is lower than 0")
    private Double size;

    @Min(value = 0, message = "Cannot carry out the operation if usable size is lower than 0")
    private Double usableSize;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Double getSize() {
        return size;
    }

    public void setSize(Double size) {
        this.size = size;
    }

    public Double getUsableSize() {
        return usableSize;
    }

    public void setUsableSize(Double usableSize) {
        this.usableSize = usableSize;
    }
}
