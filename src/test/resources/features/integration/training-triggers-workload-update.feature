Feature: Training lifecycle in the main service triggers workload updates in the reports microservice

  Background:
    Given a trainee "alice.walker" exists in the main service
    And a trainer "bob.smith" with specialization "yoga" exists in the main service

  Scenario: Creating a training session updates trainer's monthly workload
    When a training is created for trainee "alice.walker" with trainer "bob.smith" on "2024-05-10" for 60 minutes
    Then eventually the workload service should show 60 minutes for trainer "bob.smith" in year 2024 month 5

  Scenario: Multiple trainings in the same month accumulate trainer's workload
    When a training is created for trainee "alice.walker" with trainer "bob.smith" on "2024-07-01" for 30 minutes
    And a training is created for trainee "alice.walker" with trainer "bob.smith" on "2024-07-15" for 45 minutes
    Then eventually the workload service should show 75 minutes for trainer "bob.smith" in year 2024 month 7

  Scenario: Trainings in different months are tracked separately
    When a training is created for trainee "alice.walker" with trainer "bob.smith" on "2024-08-10" for 40 minutes
    And a training is created for trainee "alice.walker" with trainer "bob.smith" on "2024-09-10" for 50 minutes
    Then eventually the workload service should show 40 minutes for trainer "bob.smith" in year 2024 month 8
    And eventually the workload service should show 50 minutes for trainer "bob.smith" in year 2024 month 9

  Scenario: Trainings of different trainers are isolated in the workload service
    Given a trainer "mia.blue" with specialization "fitness" exists in the main service
    When a training is created for trainee "alice.walker" with trainer "bob.smith" on "2024-11-01" for 30 minutes
    And a training is created for trainee "alice.walker" with trainer "mia.blue" on "2024-11-01" for 90 minutes
    Then eventually the workload service should show 30 minutes for trainer "bob.smith" in year 2024 month 11
    And eventually the workload service should show 90 minutes for trainer "mia.blue" in year 2024 month 11

  Scenario: Deleting a trainee cascades workload removal for their trainings
    When a training is created for trainee "alice.walker" with trainer "bob.smith" on "2024-06-01" for 45 minutes
    And eventually the workload service should show 45 minutes for trainer "bob.smith" in year 2024 month 6
    And the trainee "alice.walker" is deleted from the main service
    Then eventually the workload service should have no workload for trainer "bob.smith" in year 2024 month 6

  Scenario: Creating a training without authentication is rejected
    When a training is created without authentication for trainee "alice.walker" with trainer "bob.smith" on "2024-12-05" for 60 minutes
    Then the last request should fail with status 401