package pl.empik.catalog.service.bulk;

import pl.empik.catalog.entity.Product;
import pl.empik.catalog.entity.ProductAttribute;

import java.util.ArrayList;
import java.util.List;

public final class ChunkBatch {

    public final List<Product> productsToSave = new ArrayList<>();
    public final List<Long> idsToReplaceAttributes = new ArrayList<>();
    public final List<ProductAttribute> newAttributes = new ArrayList<>();
    public final List<String> errors = new ArrayList<>();
    public final int maxErrorSlots;
    public int updated = 0;
    public int skipped = 0;

    public ChunkBatch(int maxErrorSlots) {
        this.maxErrorSlots = maxErrorSlots;
    }

    public void recordUpdated(Product product) {
        productsToSave.add(product);
        updated++;
    }

    public void recordSkipped(String ean, String reason) {
        skipped++;
        if (errors.size() < maxErrorSlots) {
            errors.add(ean + ": " + reason);
        }
    }
}