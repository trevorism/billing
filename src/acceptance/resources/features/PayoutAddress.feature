Feature: Payout address resolution
  Where a contributor is paid must never be readable by an anonymous caller

  Scenario: Anonymous resolution of a payout address
    Given the application is alive
    When I ask who a contributor is paid at without credentials
    Then the payout address is withheld

  Scenario: Anonymous registration of a payout address
    Given the application is alive
    When I try to register a payout address without credentials
    Then the registration is refused
