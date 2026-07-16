Feature: Creating a training triggers workload update in the reports microservice

  Scenario: Creating a training session updates trainer's monthly workload
    Given a trainee "alice.walker" exists in the main service
    And a trainer "bob.smith" with specialization "yoga" exists in the main service
    When a training is created for trainee "alice.walker" with trainer "bob.smith" on "2026-05-10" for 60 minutes
    Then eventually the workload service should show 60 minutes for trainer "bob.smith" in year 2026 month 5

  Scenario: Deleting a trainee cascades workload removal for their trainings
    Given a trainee "carol.jones" exists in the main service
    And a trainer "dave.brown" with specialization "fitness" exists in the main service
    And a training is created for trainee "carol.jones" with trainer "dave.brown" on "2026-06-01" for 45 minutes
    And eventually the workload service should show 45 minutes for trainer "dave.brown" in year 2026 month 6
    When the trainee "carol.jones" is deleted from the main service
    Then eventually the workload service should show no workload entry for trainer "dave.brown" in year 2026 month 6