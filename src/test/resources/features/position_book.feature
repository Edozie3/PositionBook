Feature: Position book
  Trade events update the real-time position for each account and security. Each position keeps
  every event that contributed to it, in the order received (its drilldown).

  Scenario: Buying securities
    When the following trade events are received:
      | id | action | account | security | quantity |
      | 1  | BUY    | ACC1    | SEC1     | 100      |
      | 2  | BUY    | ACC1    | SEC1     | 50       |
    Then the positions are:
      | account | security | quantity |
      | ACC1    | SEC1     | 150      |
    And the drilldown for ACC1 SEC1 is:
      | id | action | account | security | quantity |
      | 1  | BUY    | ACC1    | SEC1     | 100      |
      | 2  | BUY    | ACC1    | SEC1     | 50       |

  Scenario: Buying different securities
    When the following trade events are received:
      | id | action | account | security | quantity |
      | 3  | BUY    | ACC1    | SEC1     | 12       |
      | 4  | BUY    | ACC1    | SECXYZ   | 50       |
      | 5  | BUY    | ACC2    | SECXYZ   | 33       |
      | 6  | BUY    | ACC1    | SEC1     | 20       |
    Then the positions are:
      | account | security | quantity |
      | ACC1    | SEC1     | 32       |
      | ACC1    | SECXYZ   | 50       |
      | ACC2    | SECXYZ   | 33       |
    And the drilldown for ACC1 SEC1 is:
      | id | action | account | security | quantity |
      | 3  | BUY    | ACC1    | SEC1     | 12       |
      | 6  | BUY    | ACC1    | SEC1     | 20       |
    And the drilldown for ACC1 SECXYZ is:
      | id | action | account | security | quantity |
      | 4  | BUY    | ACC1    | SECXYZ   | 50       |
    And the drilldown for ACC2 SECXYZ is:
      | id | action | account | security | quantity |
      | 5  | BUY    | ACC2    | SECXYZ   | 33       |

  Scenario: Buying and selling securities
    When the following trade events are received:
      | id | action | account | security | quantity |
      | 10 | BUY    | ACC1    | SEC1     | 100      |
      | 11 | SELL   | ACC1    | SEC1     | 50       |
    Then the positions are:
      | account | security | quantity |
      | ACC1    | SEC1     | 50       |
    And the drilldown for ACC1 SEC1 is:
      | id | action | account | security | quantity |
      | 10 | BUY    | ACC1    | SEC1     | 100      |
      | 11 | SELL   | ACC1    | SEC1     | 50       |

  Scenario: Cancelling events
    When the following trade events are received:
      | id | action | account | security | quantity |
      | 21 | BUY    | ACC1    | SEC1     | 100      |
      | 21 | CANCEL | ACC1    | SEC1     | 0        |
      | 22 | BUY    | ACC1    | SEC1     | 5        |
    Then the positions are:
      | account | security | quantity |
      | ACC1    | SEC1     | 5        |
    And the drilldown for ACC1 SEC1 is:
      | id | action | account | security | quantity |
      | 21 | BUY    | ACC1    | SEC1     | 100      |
      | 21 | CANCEL | ACC1    | SEC1     | 0        |
      | 22 | BUY    | ACC1    | SEC1     | 5        |

  Scenario: Cancelling an unknown event is rejected
    Given the following trade events are received:
      | id | action | account | security | quantity |
      | 1  | BUY    | ACC1    | SEC1     | 100      |
    When the trade event "99 CANCEL ACC1 SEC1 0" is received
    Then the event is rejected with status 422 and detail "No buy or sell event with id 99 to cancel"
    And the positions are:
      | account | security | quantity |
      | ACC1    | SEC1     | 100      |
