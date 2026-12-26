package com.trevorism.gcloud

this.metaClass.mixin(io.cucumber.groovy.Hooks)
this.metaClass.mixin(io.cucumber.groovy.EN)

String payoutBaseUrl = System.getenv("ACCEPTANCE_BASE_URL") ?: "https://billing.trade.trevorism.com"

def payoutStatus

def statusOf = { String url ->
    HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection()
    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 15000
        connection.readTimeout = 15000
        return connection.responseCode
    } finally {
        connection.disconnect()
    }
}

When(~/^I ask who a contributor is paid at without credentials$/) { ->
    payoutStatus = statusOf("${payoutBaseUrl}/api/payout-address?externalId=github%3Anobody&provider=cardano")
}

Then(~/^the payout address is withheld$/) { ->
    assert payoutStatus == 401
}
