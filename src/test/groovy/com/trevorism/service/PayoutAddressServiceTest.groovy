package com.trevorism.service

import com.trevorism.data.Repository
import com.trevorism.data.model.filtering.SimpleFilter
import com.trevorism.model.PayoutAddress
import com.trevorism.model.PaymentMethod
import com.trevorism.model.Vendor
import org.junit.jupiter.api.Test

import static org.junit.jupiter.api.Assertions.assertEquals
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.junit.jupiter.api.Assertions.assertTrue

class PayoutAddressServiceTest {

    private static final String ADDRESS = "addr_test1qz2fxv2umyhttkxyxp8x0dlpdt3k6cwng5pxj3jhsydzer"

    private static Repository<Vendor> vendors(List<Vendor> matches) {
        return [filter: { SimpleFilter filter -> matches }] as Repository
    }

    private static Repository<PaymentMethod> methods(List<PaymentMethod> owned) {
        return [filter: { SimpleFilter filter -> owned }] as Repository
    }

    private static PayoutAddressService serviceOf(List<Vendor> matches, List<PaymentMethod> owned) {
        return new PayoutAddressService(vendors(matches), methods(owned))
    }

    @Test
    void testResolvesTheRegisteredCardanoAddress() {
        PayoutAddressService service = serviceOf(
                [new Vendor(id: "v1", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: "cardano", address: ADDRESS)])

        PayoutAddress resolved = service.resolve("github:trevorism", "cardano")

        assertEquals("v1", resolved.vendorId)
        assertEquals("github:trevorism", resolved.externalId)
        assertEquals("cardano", resolved.provider)
        assertEquals(ADDRESS, resolved.address)
    }

    @Test
    void testIgnoresMethodsBelongingToAnotherProvider() {
        PayoutAddressService service = serviceOf(
                [new Vendor(id: "v1", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: "xrp", address: "rXrpAddress"),
                 new PaymentMethod(ownerId: "v1", provider: "cardano", address: ADDRESS)])

        assertEquals(ADDRESS, service.resolve("github:trevorism", "cardano").address)
    }

    @Test
    void testRefusesAnUnregisteredContributor() {
        PayoutAddressService service = serviceOf([], [])

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException) {
            service.resolve("github:stranger", "cardano")
        }
        assertTrue(thrown.message.contains("No vendor is registered as github:stranger"))
    }

    @Test
    void testRefusesAVendorWithNoAddressOnThatProvider() {
        PayoutAddressService service = serviceOf(
                [new Vendor(id: "v1", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: "xrp", address: "rXrpAddress")])

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException) {
            service.resolve("github:trevorism", "cardano")
        }
        assertTrue(thrown.message.contains("no cardano address registered"))
    }

    @Test
    void testRefusesToGuessBetweenTwoAddressesOnTheSameProvider() {
        PayoutAddressService service = serviceOf(
                [new Vendor(id: "v1", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: "cardano", address: ADDRESS),
                 new PaymentMethod(ownerId: "v1", provider: "cardano", address: "addr_test1other")])

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException) {
            service.resolve("github:trevorism", "cardano")
        }
        assertTrue(thrown.message.contains("2 cardano addresses"))
    }

    @Test
    void testRefusesToGuessBetweenTwoVendorsSharingAnExternalId() {
        PayoutAddressService service = serviceOf(
                [new Vendor(id: "v1", externalId: "github:trevorism"),
                 new Vendor(id: "v2", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: "cardano", address: ADDRESS)])

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException) {
            service.resolve("github:trevorism", "cardano")
        }
        assertTrue(thrown.message.contains("must be unique"))
    }

    @Test
    void testTreatsABlankAddressAsNotRegistered() {
        PayoutAddressService service = serviceOf(
                [new Vendor(id: "v1", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: "cardano", address: "   ")])

        assertThrows(IllegalArgumentException) { service.resolve("github:trevorism", "cardano") }
    }

    @Test
    void testRequiresBothArguments() {
        PayoutAddressService service = serviceOf([], [])

        assertThrows(IllegalArgumentException) { service.resolve(null, "cardano") }
        assertThrows(IllegalArgumentException) { service.resolve("  ", "cardano") }
        assertThrows(IllegalArgumentException) { service.resolve("github:trevorism", null) }
    }
}
