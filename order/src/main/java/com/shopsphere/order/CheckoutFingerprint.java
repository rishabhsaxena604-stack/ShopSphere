package com.shopsphere.order;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;

/** Canonical request digest; a retry may reorder items but must not change its meaning. */
final class CheckoutFingerprint {
    private CheckoutFingerprint() {}
    static String of(OrderController.Checkout checkout) {
        try {
            var bytes = new ByteArrayOutputStream();
            try (var out = new DataOutputStream(bytes)) {
                out.writeUTF(checkout.address());
                out.writeUTF(checkout.paymentMode());
                var items = checkout.items().stream()
                        .sorted(Comparator.comparing(OrderController.Item::productId)).toList();
                out.writeInt(items.size());
                for (var item : items) {
                    out.writeLong(item.productId().getMostSignificantBits());
                    out.writeLong(item.productId().getLeastSignificantBits());
                    out.writeInt(item.quantity());
                }
            }
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes.toByteArray()));
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new IllegalStateException("Cannot fingerprint checkout", e);
        }
    }
}
