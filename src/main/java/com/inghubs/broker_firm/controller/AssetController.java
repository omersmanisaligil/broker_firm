package com.inghubs.broker_firm.controller;

import com.inghubs.broker_firm.dto.AssetDTO;
import com.inghubs.broker_firm.service.AssetService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/assets")
@Validated
public class AssetController {

    private final AssetService assetService;

    public AssetController(AssetService assetService){
        this.assetService = assetService;
    }

    @GetMapping
    public ResponseEntity<List<AssetDTO>> getAllAssets() {
        List<AssetDTO> assets = assetService.getAllAssets();
        return ResponseEntity.ok(assets);
    }

    @GetMapping("/{userId}/{id}")
    public ResponseEntity<AssetDTO> getAssetById(@PathVariable UUID id) {
        AssetDTO asset = assetService.getOneById(id);
        return ResponseEntity.ok(asset);
    }

    @GetMapping("/searchByCustomer/{userId}")
    public ResponseEntity<List<AssetDTO>> getAssetsByUserId(@PathVariable UUID userId) {
        List<AssetDTO> assets = assetService.getByUserId(userId);
        return ResponseEntity.ok(assets);
    }

    @GetMapping("/filter")
    public ResponseEntity<List<AssetDTO>> filterAssets(
        @RequestParam(required = false) UUID userId,
        @RequestParam(required = false) String name,
        @RequestParam(required = false) Double lowerSizeLimit,
        @RequestParam(required = false) Double upperSizeLimit,
        @RequestParam(required = false) Double lowerUsableLimit,
        @RequestParam(required = false) Double upperUsableLimit
    ) {
        List<AssetDTO> assetsFiltered = assetService.filterAssets(
            userId,
            name,
            lowerSizeLimit,
            upperSizeLimit,
            lowerUsableLimit,
            upperUsableLimit
        );
        return ResponseEntity.ok(assetsFiltered);
    }

    @PostMapping("/{userId}/create")
    public ResponseEntity<AssetDTO> createAsset(@PathVariable("userId") UUID userId,
                                                @Valid @RequestBody AssetDTO assetDTO) {
        AssetDTO createdAsset = assetService.createAsset(userId, assetDTO);
        return new ResponseEntity<>(createdAsset, HttpStatus.CREATED);
    }

    @PutMapping("/{userId}/update/{id}")
    public ResponseEntity<AssetDTO> updateAsset(@PathVariable("id") UUID id,
                                                @PathVariable("userId") UUID userId,
                                                @Valid @RequestBody AssetDTO assetDTO) {
        assetDTO.setId(id);
        AssetDTO updatedAsset = assetService.updateAsset(id,userId, assetDTO);
        return ResponseEntity.ok(updatedAsset);
    }

    @DeleteMapping("/{userId}/delete/{id}")
    public ResponseEntity<Void> deleteAsset(@PathVariable UUID id) {
        assetService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
