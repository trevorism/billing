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

def registrationStatus

When(~/^I try to register a payout address without credentials$/) { ->
    HttpURLConnection connection =
            (HttpURLConnection) new URL("${payoutBaseUrl}/api/payout-address").openConnection()
    try {
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.connectTimeout = 15000
        connection.readTimeout = 15000
        connection.setRequestProperty("Content-Type", "application/json")
        connection.outputStream.withWriter { writer ->
            writer.write('{"externalId":"github:nobody","provider":"cardano-preprod","address":"addr_test1nobody"}')
        }
        registrationStatus = connection.responseCode
    } finally {
        connection.disconnect()
    }
}

Then(~/^the registration is refused$/) { ->
    assert registrationStatus == 401
}
