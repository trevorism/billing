package com.trevorism.controller

import com.trevorism.data.Repository
import com.trevorism.data.model.filtering.SimpleFilter
import com.trevorism.model.PaymentMethod
import com.trevorism.model.Vendor
import com.trevorism.service.PayoutAddressService
import org.junit.jupiter.api.Test

import static org.junit.jupiter.api.Assertions.assertEquals

class PayoutAddressControllerTest {

    @Test
    void testResolveDelegatesToTheService() {
        Repository<Vendor> vendors = [filter: { SimpleFilter f -> [new Vendor(id: "v1", externalId: "github:trevorism")] }] as Repository
        Repository<PaymentMethod> methods = [filter: { SimpleFilter f -> [new PaymentMethod(ownerId: "v1", provider: "cardano", address: "addr_test1payee")] }] as Repository
        PayoutAddressController controller = new PayoutAddressController(new PayoutAddressService(vendors, methods))

        assertEquals("addr_test1payee", controller.resolve("github:trevorism", "cardano").address)
    }
}
