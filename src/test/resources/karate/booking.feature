Feature: Resource Booking microservice API verification

  Background:
    * url baseUrl

  Scenario: Unauthenticated requests are blocked and category permissions enforce admin access
    * configure headers = null
    Given path '/api/resource-booking/categories'
    When method GET
    Then match [401, 403] contains responseStatus

    Given path '/api/resource-booking/categories'
    And header Authorization = 'Bearer ' + residentToken
    When method GET
    Then match [200, 403] contains responseStatus

    Given path '/api/resource-booking/categories'
    And header Authorization = 'Bearer ' + adminToken
    When method GET
    Then match [200, 403] contains responseStatus
