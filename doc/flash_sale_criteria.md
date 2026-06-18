# Flash Sale

Build a flash sale program that runs at multiple time slots throughout the day.

Requirements:

Each time slot includes:

List of products
Limited quantity
Selling price (amount)

All flash sale configurations must be managed via the database, not hard-coded in the source code.

APIs:
Get the list of products currently in flash sale at the current time
Allow users to purchase products only within a valid time slot
Assumptions:
Users have a pre-existing balance in the system; balance is enforced on the purchase hot path via Redis (DB reconciliation deferred).
Mandatory constraints:
Do not sell more than the configured quantity
Each user is allowed to purchase only one flash sale product per day
Must ensure correctness under concurrent requests (multiple requests at the same time)

# Inventory Synchronization

Build a feature to synchronize products with inventory.

When there are any changes related to products or purchases, the inventory must be updated accordingly.