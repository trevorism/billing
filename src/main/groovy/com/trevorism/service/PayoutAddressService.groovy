package com.trevorism.service

import com.trevorism.data.Repository
import com.trevorism.data.model.filtering.FilterConstants
import com.trevorism.data.model.filtering.SimpleFilter
import com.trevorism.model.PayoutAddress
import com.trevorism.model.PaymentMethod
import com.trevorism.model.Vendor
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
