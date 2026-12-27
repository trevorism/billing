package com.trevorism.controller

import com.trevorism.data.Repository
import com.trevorism.data.model.filtering.SimpleFilter
import com.trevorism.model.PaymentMethod
import com.trevorism.model.PaymentRequest
import com.trevorism.model.PaymentResult
import com.trevorism.model.Vendor
import com.trevorism.payment.PaymentProvider
import com.trevorism.payment.PaymentProviderRegistry
import com.trevorism.service.PayoutAddressService
import org.junit.jupiter.api.Test

import static org.junit.jupiter.api.Assertions.assertEquals

class PayoutAddressControllerTest {

    private static final String CARDANO = "cardano-preprod"

    @Test
    void testResolveDelegatesToTheService() {
        Repository<Vendor> vendors = [filter: { SimpleFilter f -> [new Vendor(id: "v1", externalId: "github:trevorism")] }] as Repository
        Repository<PaymentMethod> methods = [filter: { SimpleFilter f -> [new PaymentMethod(ownerId: "v1", provider: CARDANO, address: "addr_test1payee")] }] as Repository
        PaymentProviderRegistry registry = new PaymentProviderRegistry([new PaymentProvider() {
            @Override String getName() { return CARDANO }
            @Override PaymentResult receiveMoney(PaymentRequest request, PaymentMethod method) { return null }
        }])
        PayoutAddressController controller =
                new PayoutAddressController(new PayoutAddressService(vendors, methods, registry))

        assertEquals("addr_test1payee", controller.resolve("github:trevorism", CARDANO).address)
    }
}
