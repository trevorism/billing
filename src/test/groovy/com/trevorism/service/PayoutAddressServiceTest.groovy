package com.trevorism.service

import com.trevorism.data.Repository
import com.trevorism.data.model.filtering.SimpleFilter
import com.trevorism.model.PayoutAddress
import com.trevorism.model.PaymentMethod
import com.trevorism.model.PaymentRequest
import com.trevorism.model.PaymentResult
import com.trevorism.model.Vendor
import com.trevorism.payment.PaymentProvider
import com.trevorism.payment.PaymentProviderRegistry
import org.junit.jupiter.api.Test

import static org.junit.jupiter.api.Assertions.assertEquals
import static org.junit.jupiter.api.Assertions.assertThrows
import static org.junit.jupiter.api.Assertions.assertTrue

class PayoutAddressServiceTest {

    private static final String CARDANO = "cardano-preprod"
    private static final String XRP = "xrp-testnet"
    private static final String ADDRESS = "addr_test1qz2fxv2umyhttkxyxp8x0dlpdt3k6cwng5pxj3jhsydzer"

    private static Repository<Vendor> vendors(List<Vendor> matches) {
        return [filter: { SimpleFilter filter -> matches }] as Repository
    }

    private static Repository<PaymentMethod> methods(List<PaymentMethod> owned) {
        return [filter: { SimpleFilter filter -> owned }] as Repository
    }

    private static PaymentProvider providerNamed(String name) {
        return new PaymentProvider() {
            @Override String getName() { return name }
            @Override PaymentResult receiveMoney(PaymentRequest request, PaymentMethod method) { return null }
        }
    }

    private static PayoutAddressService serviceOf(List<Vendor> matches, List<PaymentMethod> owned) {
        return new PayoutAddressService(vendors(matches), methods(owned),
                new PaymentProviderRegistry([providerNamed(CARDANO), providerNamed(XRP)]))
    }

    @Test
    void testResolvesTheRegisteredCardanoAddress() {
        PayoutAddressService service = serviceOf(
                [new Vendor(id: "v1", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: CARDANO, address: ADDRESS)])

        PayoutAddress resolved = service.resolve("github:trevorism", CARDANO)

        assertEquals("v1", resolved.vendorId)
        assertEquals("github:trevorism", resolved.externalId)
        assertEquals(CARDANO, resolved.provider)
        assertEquals(ADDRESS, resolved.address)
    }

    @Test
    void testIgnoresMethodsBelongingToAnotherProvider() {
        PayoutAddressService service = serviceOf(
                [new Vendor(id: "v1", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: XRP, address: "rXrpAddress"),
                 new PaymentMethod(ownerId: "v1", provider: CARDANO, address: ADDRESS)])

        assertEquals(ADDRESS, service.resolve("github:trevorism", CARDANO).address)
    }

    @Test
    void testAnUnqualifiedRailNamesTheProvidersThatDoExist() {
        PayoutAddressService service = serviceOf(
                [new Vendor(id: "v1", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: CARDANO, address: ADDRESS)])

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException) {
            service.resolve("github:trevorism", "cardano")
        }
        assertTrue(thrown.message.contains("Unknown payment provider: cardano"), thrown.message)
        assertTrue(thrown.message.contains(CARDANO), thrown.message)
    }

    @Test
    void testResolvesAProviderNamedInAnyCase() {
        PayoutAddressService service = serviceOf(
                [new Vendor(id: "v1", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: CARDANO, address: ADDRESS)])

        assertEquals(CARDANO, service.resolve("github:trevorism", "Cardano-Preprod").provider)
    }

    @Test
    void testRefusesAnUnregisteredContributor() {
        PayoutAddressService service = serviceOf([], [])

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException) {
            service.resolve("github:stranger", CARDANO)
        }
        assertTrue(thrown.message.contains("No vendor is registered as github:stranger"))
    }

    @Test
    void testRefusesAVendorWithNoAddressOnThatProvider() {
        PayoutAddressService service = serviceOf(
                [new Vendor(id: "v1", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: XRP, address: "rXrpAddress")])

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException) {
            service.resolve("github:trevorism", CARDANO)
        }
        assertTrue(thrown.message.contains("no ${CARDANO} address registered"))
    }

    @Test
    void testRefusesToGuessBetweenTwoAddressesOnTheSameProvider() {
        PayoutAddressService service = serviceOf(
                [new Vendor(id: "v1", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: CARDANO, address: ADDRESS),
                 new PaymentMethod(ownerId: "v1", provider: CARDANO, address: "addr_test1other")])

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException) {
            service.resolve("github:trevorism", CARDANO)
        }
        assertTrue(thrown.message.contains("2 ${CARDANO} addresses"))
    }

    @Test
    void testRefusesToGuessBetweenTwoVendorsSharingAnExternalId() {
        PayoutAddressService service = serviceOf(
                [new Vendor(id: "v1", externalId: "github:trevorism"),
                 new Vendor(id: "v2", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: CARDANO, address: ADDRESS)])

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException) {
            service.resolve("github:trevorism", CARDANO)
        }
        assertTrue(thrown.message.contains("must be unique"))
    }

    @Test
    void testTreatsABlankAddressAsNotRegistered() {
        PayoutAddressService service = serviceOf(
                [new Vendor(id: "v1", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: CARDANO, address: "   ")])

        assertThrows(IllegalArgumentException) { service.resolve("github:trevorism", CARDANO) }
    }

    @Test
    void testRequiresBothArguments() {
        PayoutAddressService service = serviceOf([], [])

        assertThrows(IllegalArgumentException) { service.resolve(null, CARDANO) }
        assertThrows(IllegalArgumentException) { service.resolve("  ", CARDANO) }
        assertThrows(IllegalArgumentException) { service.resolve("github:trevorism", null) }
    }
}
