package com.trevorism.model

import io.micronaut.core.annotation.Introspected
import io.swagger.v3.oas.annotations.media.Schema

@Introspected
@Schema(description = "A request to register where a contributor is paid on one provider")
class PayoutRegistration {

    @Schema(description = "Stable identity this contributor is known by outside the platform, namespaced by source",
            example = "github:trevorism")
    String externalId
    @Schema(description = "Display name for the vendor record, if one is being created", example = "Trevor Brooks")
    String name
    @Schema(description = "Provider that owns this address; crypto rails are network qualified",
            example = "cardano-preprod",
            allowableValues = ["stripe", "xrp-testnet", "xrp-mainnet", "cardano-preprod", "cardano-mainnet"])
    String provider
    @Schema(description = "The address to pay, which must belong to the provider's chain and network")
    String address
}
