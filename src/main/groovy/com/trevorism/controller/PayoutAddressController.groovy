package com.trevorism.controller

import com.trevorism.model.PayoutAddress
import com.trevorism.model.PayoutRegistration
import com.trevorism.secure.Permissions
import com.trevorism.secure.Roles
import com.trevorism.secure.Secure
import com.trevorism.service.PayoutAddressService
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Post
import io.micronaut.http.annotation.QueryValue
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/payout-address")
class PayoutAddressController {

    private final PayoutAddressService payoutAddressService

    PayoutAddressController(PayoutAddressService payoutAddressService) {
        this.payoutAddressService = payoutAddressService
    }

    @Tag(name = "Vendor Operations")
    @Operation(summary = "Resolve the one address a registered vendor is paid at on a provider")
    @Secure(Roles.USER)
    @Get(produces = MediaType.APPLICATION_JSON)
    PayoutAddress resolve(@QueryValue String externalId, @QueryValue String provider) {
        return payoutAddressService.resolve(externalId, provider)
    }

    @Tag(name = "Vendor Operations")
    @Operation(summary = "Register where a contributor is paid, creating the vendor record if it is new")
    @Secure(value = Roles.USER, permissions = Permissions.CREATE)
    @Post(produces = MediaType.APPLICATION_JSON, consumes = MediaType.APPLICATION_JSON)
    PayoutAddress register(@Body PayoutRegistration registration) {
        return payoutAddressService.register(registration)
    }
}
