package com.trevorism.service

import com.trevorism.data.Repository
import com.trevorism.data.model.filtering.FilterConstants
import com.trevorism.data.model.filtering.SimpleFilter
import com.trevorism.model.PayoutAddress
import com.trevorism.model.PaymentMethod
import com.trevorism.model.PayoutRegistration
import com.trevorism.model.Vendor
import com.trevorism.payment.NetworkAwareProvider
import com.trevorism.payment.PaymentProvider
import com.trevorism.payment.PaymentProviderRegistry
import jakarta.inject.Singleton

@Singleton
class PayoutAddressService {

    private final Repository<Vendor> vendorRepository
    private final Repository<PaymentMethod> paymentMethodRepository
    private final PaymentProviderRegistry providerRegistry

    PayoutAddressService(Repository<Vendor> vendorRepository, Repository<PaymentMethod> paymentMethodRepository,
                         PaymentProviderRegistry providerRegistry) {
        this.vendorRepository = vendorRepository
        this.paymentMethodRepository = paymentMethodRepository
        this.providerRegistry = providerRegistry
    }

    PayoutAddress resolve(String externalId, String provider) {
        if (!externalId?.trim()) {
            throw new IllegalArgumentException("externalId is required")
        }
        if (!provider?.trim()) {
            throw new IllegalArgumentException("provider is required")
        }
        String known = providerRegistry.get(provider.trim()).name
        Vendor vendor = onlyVendor(externalId.trim())
        PaymentMethod method = onlyMethod(vendor, known)
        return new PayoutAddress(externalId: externalId.trim(), vendorId: vendor.id,
                provider: known, address: method.address)
    }

    PayoutAddress register(PayoutRegistration registration) {
        if (!registration?.externalId?.trim()) {
            throw new IllegalArgumentException("externalId is required")
        }
        if (!registration.address?.trim()) {
            throw new IllegalArgumentException("address is required")
        }
        String externalId = registration.externalId.trim()
        String address = registration.address.trim()
        PaymentProvider provider = providerRegistry.get(registration.provider?.trim())
        requirePayableOn(provider, address)

        Vendor vendor = vendorFor(externalId, registration.name)
        requireNoAddressYet(vendor, provider.name)
        PaymentMethod created = paymentMethodRepository.create(new PaymentMethod(
                ownerId: vendor.id, provider: provider.name, address: address, dateCreated: new Date()))
        return new PayoutAddress(externalId: externalId, vendorId: vendor.id,
                provider: provider.name, address: created.address)
    }

    private static void requirePayableOn(PaymentProvider provider, String address) {
        if (!(provider instanceof NetworkAwareProvider)) {
            return
        }
        ((NetworkAwareProvider) provider).requirePayableAddress(address)
    }

    private Vendor vendorFor(String externalId, String name) {
        List<Vendor> matches = vendorRepository.filter(
                new SimpleFilter("externalId", FilterConstants.OPERATOR_EQUAL, externalId)) ?: []
        if (matches.size() > 1) {
            throw new IllegalArgumentException("${matches.size()} vendors are registered as ${externalId}; " +
                    "external identities must be unique before one can be paid")
        }
        return matches ? matches.first()
                : vendorRepository.create(new Vendor(name: name?.trim() ?: externalId, externalId: externalId))
    }

    private void requireNoAddressYet(Vendor vendor, String provider) {
        List<PaymentMethod> owned = paymentMethodRepository.filter(
                new SimpleFilter("ownerId", FilterConstants.OPERATOR_EQUAL, vendor.id)) ?: []
        PaymentMethod existing = owned.find { it.provider == provider && it.address?.trim() }
        if (existing) {
            throw new IllegalArgumentException("Vendor ${vendor.id} is already paid at ${existing.address} on " +
                    "${provider}; exactly one address per provider is allowed, so change that one instead")
        }
    }

    private Vendor onlyVendor(String externalId) {
        List<Vendor> matches = vendorRepository.filter(
                new SimpleFilter("externalId", FilterConstants.OPERATOR_EQUAL, externalId)) ?: []
        if (matches.isEmpty()) {
            throw new IllegalArgumentException("No vendor is registered as ${externalId}")
        }
        if (matches.size() > 1) {
            throw new IllegalArgumentException("${matches.size()} vendors are registered as ${externalId}; " +
                    "external identities must be unique before one can be paid")
        }
        return matches.first()
    }

    private PaymentMethod onlyMethod(Vendor vendor, String provider) {
        List<PaymentMethod> owned = paymentMethodRepository.filter(
                new SimpleFilter("ownerId", FilterConstants.OPERATOR_EQUAL, vendor.id)) ?: []
        List<PaymentMethod> matches = owned.findAll { it.provider == provider && it.address?.trim() }
        if (matches.isEmpty()) {
            throw new IllegalArgumentException("Vendor ${vendor.id} has no ${provider} address registered")
        }
        if (matches.size() > 1) {
            throw new IllegalArgumentException("Vendor ${vendor.id} has ${matches.size()} ${provider} addresses " +
                    "registered; exactly one is needed to know where to pay")
        }
        return matches.first()
    }
}
