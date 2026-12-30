package com.shopsphere.order;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class CheckoutFingerprintTest {
    @Test void canonicalDigestIgnoresItemOrderButDetectsChanges() {
        var a = new OrderController.Item(UUID.randomUUID(), 1);
        var b = new OrderController.Item(UUID.randomUUID(), 2);
        var original = new OrderController.Checkout(List.of(a,b),"Home","SANDBOX_SUCCESS");
        var reordered = new OrderController.Checkout(List.of(b,a),"Home","SANDBOX_SUCCESS");
        var changed = new OrderController.Checkout(List.of(b,a),"Office","SANDBOX_SUCCESS");
        assertEquals(CheckoutFingerprint.of(original), CheckoutFingerprint.of(reordered));
        assertNotEquals(CheckoutFingerprint.of(original), CheckoutFingerprint.of(changed));
    }
    @Test void replayRejectsMismatchedFingerprint() {
        var id = UUID.randomUUID();
        var data = Map.<String,Object>of("id",id,"status","PENDING","total",10,"request_fingerprint","valid");
        assertEquals(id,OrderWriter.replay(data,"valid").get("id"));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->OrderWriter.replay(data,"different")).getStatusCode().value());
        assertFalse(OrderWriter.replay(data,"valid").containsKey("request_fingerprint"));
    }
}
