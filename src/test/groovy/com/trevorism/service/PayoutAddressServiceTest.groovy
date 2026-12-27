package com.trevorism.service

import com.trevorism.data.Repository
import com.trevorism.data.model.filtering.SimpleFilter
import com.trevorism.model.PayoutAddress
import com.trevorism.model.PaymentMethod
import com.trevorism.model.PaymentRequest
import com.trevorism.model.PaymentResult
import com.trevorism.model.PayoutRegistration
import com.trevorism.model.Vendor
import com.trevorism.payment.NetworkAwareProvider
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

    private static PaymentProvider cardanoPreprod() {
        return new TestNetworkProvider(CARDANO, "cardano", "testnet")
    }

    static class TestNetworkProvider implements PaymentProvider, NetworkAwareProvider {
        private final String name
        private final String chain
        private final String walletNetwork

        TestNetworkProvider(String name, String chain, String walletNetwork) {
            this.name = name
            this.chain = chain
            this.walletNetwork = walletNetwork
        }

        @Override String getName() { return name }
        @Override PaymentResult receiveMoney(PaymentRequest request, PaymentMethod method) { return null }
        @Override String getChain() { return chain }
        @Override String getWalletNetwork() { return walletNetwork }
        @Override String getLabel() { return name }

        @Override
        void requirePayableAddress(String address) {
            if (walletNetwork == "testnet" && !address?.startsWith("addr_test")) {
                throw new IllegalArgumentException("Expected a preprod testnet Cardano address (addr_test...) but got: ${address}")
            }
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

    static List<Vendor> createdVendors = []
    static List<PaymentMethod> createdMethods = []

    private static PayoutAddressService registrarFor(List<Vendor> existingVendors, List<PaymentMethod> ownedMethods) {
        createdVendors = []
        createdMethods = []
        Repository<Vendor> vendors = [
                filter: { SimpleFilter filter -> existingVendors },
                create: { Vendor vendor -> createdVendors << vendor; vendor.id = vendor.id ?: "v-new"; vendor }
        ] as Repository
        Repository<PaymentMethod> methods = [
                filter: { SimpleFilter filter -> ownedMethods },
                create: { PaymentMethod method -> createdMethods << method; method }
        ] as Repository
        return new PayoutAddressService(vendors, methods,
                new PaymentProviderRegistry([cardanoPreprod(), providerNamed(XRP)]))
    }

    private static PayoutRegistration registration(String address = ADDRESS) {
        return new PayoutRegistration(externalId: "github:trevorism", name: "Trevor Brooks",
                provider: CARDANO, address: address)
    }

    @Test
    void testRegisteringAnIdentityThatIsNewCreatesTheVendorAndTheMethodTogether() {
        PayoutAddressService service = registrarFor([], [])

        PayoutAddress registered = service.register(registration())

        assertEquals(1, createdVendors.size())
        assertEquals("github:trevorism", createdVendors.first().externalId)
        assertEquals("Trevor Brooks", createdVendors.first().name)
        assertEquals(1, createdMethods.size())
        assertEquals(CARDANO, createdMethods.first().provider)
        assertEquals(ADDRESS, createdMethods.first().address)
        assertEquals("v-new", createdMethods.first().ownerId)
        assertEquals(ADDRESS, registered.address)
        assertEquals(CARDANO, registered.provider)
    }

    @Test
    void testRegisteringAgainstAnExistingVendorDoesNotCreateASecondVendor() {
        PayoutAddressService service = registrarFor([new Vendor(id: "v1", externalId: "github:trevorism")], [])

        assertEquals("v1", service.register(registration()).vendorId)
        assertTrue(createdVendors.isEmpty())
        assertEquals("v1", createdMethods.first().ownerId)
    }

    @Test
    void testAWrongNetworkAddressIsRefusedAtRegistrationRatherThanAtPayout() {
        PayoutAddressService service = registrarFor([], [])

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException) {
            service.register(registration("addr1qxmainnetaddress"))
        }
        assertTrue(thrown.message.contains("preprod testnet Cardano address"), thrown.message)
        assertTrue(createdMethods.isEmpty())
        assertTrue(createdVendors.isEmpty(), "a refused registration must not leave a vendor behind")
    }

    @Test
    void testAnUnknownProviderIsRefusedBeforeAnythingIsCreated() {
        PayoutAddressService service = registrarFor([], [])
        PayoutRegistration unqualified = registration()
        unqualified.provider = "cardano"

        assertThrows(IllegalArgumentException) { service.register(unqualified) }
        assertTrue(createdVendors.isEmpty())
        assertTrue(createdMethods.isEmpty())
    }

    @Test
    void testASecondAddressOnTheSameProviderIsRefused() {
        PayoutAddressService service = registrarFor(
                [new Vendor(id: "v1", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: CARDANO, address: ADDRESS)])

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException) { service.register(registration()) }

        assertTrue(thrown.message.contains("already paid at"), thrown.message)
        assertTrue(createdMethods.isEmpty())
    }

    @Test
    void testAnAddressOnAnotherProviderDoesNotBlockThisOne() {
        PayoutAddressService service = registrarFor(
                [new Vendor(id: "v1", externalId: "github:trevorism")],
                [new PaymentMethod(ownerId: "v1", provider: XRP, address: "rXrpAddress")])

        assertEquals(ADDRESS, service.register(registration()).address)
    }

    @Test
    void testRefusesToRegisterAgainstADuplicatedIdentity() {
        PayoutAddressService service = registrarFor(
                [new Vendor(id: "v1", externalId: "github:trevorism"),
                 new Vendor(id: "v2", externalId: "github:trevorism")], [])

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException) { service.register(registration()) }

        assertTrue(thrown.message.contains("must be unique"), thrown.message)
        assertTrue(createdMethods.isEmpty())
    }

    @Test
    void testFallsBackToTheIdentityWhenNoNameIsGiven() {
        PayoutAddressService service = registrarFor([], [])
        PayoutRegistration nameless = registration()
        nameless.name = "  "

        service.register(nameless)

        assertEquals("github:trevorism", createdVendors.first().name)
    }

    @Test
    void testRegistrationRequiresAnIdentityAndAnAddress() {
        PayoutAddressService service = registrarFor([], [])

        assertThrows(IllegalArgumentException) { service.register(new PayoutRegistration(provider: CARDANO, address: ADDRESS)) }
        assertThrows(IllegalArgumentException) { service.register(new PayoutRegistration(externalId: "github:x", provider: CARDANO)) }
    }
}
