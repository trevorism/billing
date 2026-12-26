package com.trevorism.model

import io.micronaut.core.annotation.Introspected
import io.swagger.v3.oas.annotations.media.Schema

@Introspected
@Schema(description = "The one address a vendor is paid at on a given provider")
class PayoutAddress {

    @Schema(description = "External identity the vendor was looked up by", example = "github:trevorism")
    String externalId
    @Schema(description = "Id of the vendor that owns the address")
    String vendorId
    @Schema(description = "Provider the address belongs to", example = "cardano")
    String provider
    @Schema(description = "On-chain address money is sent to")
    String address
}
